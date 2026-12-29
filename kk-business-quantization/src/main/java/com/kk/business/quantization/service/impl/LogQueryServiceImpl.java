package com.kk.business.quantization.service.impl;

import com.kk.business.quantization.model.vobase.req.LogDetailReqVo;
import com.kk.business.quantization.model.vobase.req.LogQueryReqVo;
import com.kk.business.quantization.model.vobase.res.LogOptionsResVo;
import com.kk.business.quantization.model.vobase.res.LogResVo;
import com.kk.business.quantization.service.ILogQueryService;
import com.kk.common.base.model.PageResult;
import com.kk.common.es.EsClientFactory;
import com.kk.common.exception.BusinessException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.RangeQueryBuilder;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * <p>
 * 工具-日志查询 服务实现类（Elasticsearch 日志集群）
 * </p>
 *
 * @author kk
 * @since 2026-12-29
 */
@Service
public class LogQueryServiceImpl implements ILogQueryService {

    private static final Logger LOGGER = LogManager.getLogger(LogQueryServiceImpl.class);

    /** business-es.nodes 中日志集群的节点名 */
    private static final String LOGS_ES = "logs";
    /** 日志索引别名/索引名前缀 */
    private static final String INDEX_PREFIX = "kk-logs-";
    /** 支持的环境 */
    private static final List<String> SUPPORT_ENVS = Arrays.asList("dev", "test");
    private static final String TIME_FIELD = "@timestamp";
    private static final String TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    private static final String TIME_ZONE = "Asia/Shanghai";
    /** ES 默认 result window 限制 */
    private static final int MAX_RESULT_WINDOW = 10000;

    private RestHighLevelClient client() {
        return EsClientFactory.getClient(LOGS_ES);
    }

    /**
     * 环境转索引目标。
     * 同时带上别名与索引名通配：kk-logs-dev-202605 目前只挂在 kk-logs 别名上，
     * 纯别名查询会漏月，索引通配可覆盖全部月份（ES 对别名与索引重叠会自动去重）。
     */
    private String resolveTarget(String env) {
        if (StringUtils.isBlank(env) || !SUPPORT_ENVS.contains(env.trim().toLowerCase())) {
            throw new BusinessException("环境仅支持 " + String.join("/", SUPPORT_ENVS));
        }
        String name = env.trim().toLowerCase();
        return INDEX_PREFIX + name + "," + INDEX_PREFIX + name + "-*";
    }

    /**
     * 分页获取日志结果集
     *
     * @param vo 请求参数
     * @return 结果集
     */
    @Override
    public PageResult<LogResVo> selectLogPageList(LogQueryReqVo vo) {
        String target = resolveTarget(vo.getEnv());
        int pageSize = vo.getPageSize();
        int from = (vo.getPageIndex() - 1) * pageSize;
        if (from + pageSize > MAX_RESULT_WINDOW) {
            from = Math.max(0, MAX_RESULT_WINDOW - pageSize);
        }

        SearchSourceBuilder source = new SearchSourceBuilder();
        source.query(buildQuery(vo));
        source.from(from).size(pageSize);
        source.sort(TIME_FIELD, "asc".equalsIgnoreCase(vo.getSort()) ? SortOrder.ASC : SortOrder.DESC);
        // 不开启会导致 totalCount 被截断为 10000
        source.trackTotalHits(true);
        // 列表不返回异常堆栈，详情单独获取
        source.fetchSource(null, new String[]{"exception"});

        PageResult<LogResVo> pageResult = new PageResult<>();
        pageResult.setPageIndex(vo.getPageIndex());
        pageResult.setPageSize(pageSize);
        pageResult.setResult(Collections.emptyList());
        pageResult.setTotalCount(0);

        try {
            SearchResponse response = client().search(new SearchRequest(target).source(source), RequestOptions.DEFAULT);
            SearchHit[] hits = response.getHits().getHits();
            List<LogResVo> list = new ArrayList<>(hits.length);
            for (SearchHit hit : hits) {
                list.add(convert(hit.getSourceAsMap(), hit.getIndex(), hit.getId()));
            }
            pageResult.setResult(list);
            pageResult.setTotalCount(response.getHits().getTotalHits() == null
                    ? list.size() : response.getHits().getTotalHits().value);
        } catch (Exception e) {
            LOGGER.error("ES 日志查询失败 [{}]", target, e);
        }
        return pageResult;
    }

    /**
     * 单条获取日志详情（含异常堆栈）
     *
     * @param vo 请求参数
     * @return 结果集
     */
    @Override
    public LogResVo selectLogDetail(LogDetailReqVo vo) {
        try {
            GetResponse response = client().get(new GetRequest(vo.getIndex(), vo.getId()), RequestOptions.DEFAULT);
            if (!response.isExists()) {
                return null;
            }
            return convert(response.getSourceAsMap(), response.getIndex(), response.getId());
        } catch (Exception e) {
            LOGGER.error("ES 日志详情查询失败 [{},{}]", vo.getIndex(), vo.getId(), e);
            return null;
        }
    }

    /**
     * 获取指定环境下的日志筛选项（系统、日志等级）
     *
     * @param env 环境（dev/test）
     * @return 结果集
     */
    @Override
    public LogOptionsResVo selectLogFilterOptions(String env) {
        String target = resolveTarget(env);
        SearchSourceBuilder source = new SearchSourceBuilder();
        source.size(0);
        source.query(QueryBuilders.matchAllQuery());
        source.aggregation(AggregationBuilders.terms("store_names").field("storeName.keyword").size(100));
        source.aggregation(AggregationBuilders.terms("levels").field("level.keyword").size(20));

        LogOptionsResVo options = new LogOptionsResVo();
        options.setStoreNames(Collections.emptyList());
        options.setLevels(Collections.emptyList());
        try {
            SearchResponse response = client().search(new SearchRequest(target).source(source), RequestOptions.DEFAULT);
            options.setStoreNames(bucketKeys(response, "store_names"));
            options.setLevels(bucketKeys(response, "levels"));
        } catch (Exception e) {
            LOGGER.error("ES 日志筛选项查询失败 [{}]", target, e);
        }
        return options;
    }

    private List<String> bucketKeys(SearchResponse response, String aggName) {
        if (response.getAggregations() == null) {
            return Collections.emptyList();
        }
        Terms terms = response.getAggregations().get(aggName);
        if (terms == null) {
            return Collections.emptyList();
        }
        List<String> keys = new ArrayList<>();
        for (Terms.Bucket bucket : terms.getBuckets()) {
            keys.add(bucket.getKeyAsString());
        }
        return keys;
    }

    /**
     * 组装 ES 查询条件
     */
    private BoolQueryBuilder buildQuery(LogQueryReqVo vo) {
        BoolQueryBuilder bool = QueryBuilders.boolQuery();

        // 关键字：按 ; 切分后逐个全词（短语）匹配，多个关键字之间为 AND
        if (vo.getLogKeys() != null && !vo.getLogKeys().isEmpty()) {
            vo.getLogKeys().stream()
                    .filter(StringUtils::isNotBlank)
                    .flatMap(s -> Arrays.stream(s.split(";")))
                    .map(String::trim)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .forEach(kw -> bool.must(QueryBuilders.matchPhraseQuery("logKey", kw)));
        }

        // 系统：全词（精确）匹配
        if (vo.getStoreNames() != null && !vo.getStoreNames().isEmpty()) {
            bool.filter(QueryBuilders.termsQuery("storeName.keyword", vo.getStoreNames()));
        }

        // 日志等级：精确匹配（ES 中存储为大写）
        if (vo.getLevels() != null && !vo.getLevels().isEmpty()) {
            List<String> levels = new ArrayList<>();
            vo.getLevels().stream().filter(StringUtils::isNotBlank)
                    .forEach(it -> levels.add(it.trim().toUpperCase()));
            if (!levels.isEmpty()) {
                bool.filter(QueryBuilders.termsQuery("level.keyword", levels));
            }
        }

        // 日志内容：模糊查询（分词内子串 + 整串子串 取并集）
        if (StringUtils.isNotBlank(vo.getMessage())) {
            String esc = escapeWildcard(vo.getMessage().trim());
            String pattern = "*" + esc + "*";
            BoolQueryBuilder msg = QueryBuilders.boolQuery().minimumShouldMatch(1)
                    .should(QueryBuilders.wildcardQuery("message", pattern).caseInsensitive(true))
                    .should(QueryBuilders.wildcardQuery("message.keyword", pattern).caseInsensitive(true));
            bool.filter(msg);
        }

        // 精确过滤项
        termFilter(bool, "ip.keyword", vo.getIp());
        termFilter(bool, "hostName.keyword", vo.getHostName());
        termFilter(bool, "className.keyword", vo.getClassName());
        termFilter(bool, "methodName.keyword", vo.getMethodName());
        termFilter(bool, "thread.keyword", vo.getThread());

        // 时间范围：显式指定时区，避免按 UTC 解析导致的 8 小时偏移
        SimpleDateFormat sdf = new SimpleDateFormat(TIME_FORMAT);
        sdf.setTimeZone(TimeZone.getTimeZone(TIME_ZONE));
        Date end = parseTime(sdf, vo.getEndTime());
        if (end == null) {
            end = new Date();
        }
        Date start = parseTime(sdf, vo.getStartTime());
        if (start == null) {
            start = new Date(end.getTime() - 24L * 60 * 60 * 1000);
        }
        RangeQueryBuilder range = QueryBuilders.rangeQuery(TIME_FIELD)
                .gte(sdf.format(start)).lte(sdf.format(end))
                .format(TIME_FORMAT).timeZone(TIME_ZONE);
        bool.filter(range);

        return bool;
    }

    private void termFilter(BoolQueryBuilder bool, String field, String value) {
        if (StringUtils.isNotBlank(value)) {
            bool.filter(QueryBuilders.termQuery(field, value.trim()));
        }
    }

    private Date parseTime(SimpleDateFormat sdf, String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return sdf.parse(value.trim());
        } catch (Exception e) {
            throw new BusinessException("时间格式错误，应为 " + TIME_FORMAT);
        }
    }

    /**
     * 转义 wildcard 查询中的通配符
     */
    private String escapeWildcard(String value) {
        return value.replace("\\", "\\\\").replace("*", "\\*").replace("?", "\\?");
    }

    private LogResVo convert(Map<String, Object> src, String index, String id) {
        LogResVo vo = new LogResVo();
        if (src == null) {
            return vo;
        }
        vo.setIndex(index);
        vo.setId(id);
        vo.setTimestamp(str(src.get(TIME_FIELD)));
        vo.setLevel(str(src.get("level")));
        vo.setStoreEnv(str(src.get("storeEnv")));
        vo.setStoreName(str(src.get("storeName")));
        vo.setLogKey(str(src.get("logKey")));
        vo.setMessage(str(src.get("message")));
        vo.setHostName(str(src.get("hostName")));
        vo.setIp(str(src.get("ip")));
        vo.setThread(str(src.get("thread")));
        vo.setClassName(str(src.get("className")));
        vo.setMethodName(str(src.get("methodName")));
        vo.setFileName(str(src.get("fileName")));
        vo.setLogger(str(src.get("logger")));
        vo.setExceptionClass(str(src.get("exceptionClass")));
        vo.setExceptionMessage(str(src.get("exceptionMessage")));
        vo.setException(str(src.get("exception")));
        Object lineNumber = src.get("lineNumber");
        if (lineNumber instanceof Number) {
            vo.setLineNumber(((Number) lineNumber).intValue());
        }
        Object elapsed = src.get("elapsed");
        if (elapsed instanceof Number) {
            vo.setElapsed(((Number) elapsed).longValue());
        }
        return vo;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
