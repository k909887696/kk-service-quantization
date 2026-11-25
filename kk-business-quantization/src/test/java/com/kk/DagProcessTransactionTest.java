package com.kk;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.DagStatusConstant;
import com.kk.business.quantization.dao.entity.SyDagMain;
import com.kk.business.quantization.dao.mapper.SyDagMainMapper;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.service.impl.SyDagMainServiceImpl;
import com.kk.business.quantization.dao.entity.SyDagNode;
import com.kk.business.quantization.dao.entity.SyDagProcessFlow;
import com.kk.business.quantization.dao.entity.SyDagProcessMain;
import com.kk.business.quantization.dao.mapper.SyDagProcessMainMapper;
import com.kk.business.quantization.model.dto.DagRunParams;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.service.IDagProcessService;
import com.kk.business.quantization.service.ISyDagNodeService;
import com.kk.business.quantization.service.ISyDagProcessFlowService;
import com.kk.business.quantization.service.ISyDagProcessMainService;
import com.kk.business.quantization.service.executor.ITaskExecutor;
import com.kk.business.quantization.service.impl.DagProcessServiceImpl;
import com.kk.business.quantization.service.impl.SyDagProcessMainServiceImpl;
import com.kk.business.quantization.serviceapi.DagProcessServiceApi;
import com.kk.business.quantization.serviceapi.SyDagProcessMainServiceApi;
import com.kk.business.quantization.serviceview.DagProcessServiceView;
import com.kk.common.dao.BaseTransactionAspect;
import com.kk.common.exception.BusinessException;
import com.kk.common.utils.JsonUtil;
import com.kk.common.utils.DateUtil;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 不连接数据库，验证实际事务切面的调用顺序及失败处理的数据更新。
 */
public class DagProcessTransactionTest {

    private DagProcessServiceImpl service;
    private ISyDagProcessMainService mainService;
    private ISyDagProcessFlowService flowService;
    private ITaskExecutor executor;
    private SyDagProcessMain processMain;
    private SyDagProcessFlow processFlow;

    @Before
    public void setUp() {
        mainService = mock(ISyDagProcessMainService.class);
        flowService = mock(ISyDagProcessFlowService.class);
        ISyDagNodeService nodeService = mock(ISyDagNodeService.class);
        ApplicationContext context = mock(ApplicationContext.class);
        executor = mock(ITaskExecutor.class);
        service = new DagProcessServiceImpl();
        ReflectionTestUtils.setField(service, "syDagProcessMainService", mainService);
        ReflectionTestUtils.setField(service, "syDagProcessFlowService", flowService);
        ReflectionTestUtils.setField(service, "syDagNodeService", nodeService);
        ReflectionTestUtils.setField(service, "applicationContext", context);

        processMain = new SyDagProcessMain();
        processMain.setProcessId("process-1");
        processMain.setStatus(DagProcessStatusConstant.STATUS_PENDING);
        processMain.setRunCount(0);
        processFlow = new SyDagProcessFlow();
        processFlow.setProcessId("process-1");
        processFlow.setProcessFlowId("flow-1");
        processFlow.setNodeCode("node-1");
        processFlow.setStatus(DagProcessStatusConstant.STATUS_PENDING);
        processFlow.setRunParam("{}");
        SyDagNode node = new SyDagNode();
        node.setBeanId("testExecutor");

        when(mainService.getById("process-1")).thenReturn(processMain);
        when(flowService.selectFirstExecutableByProcessId("process-1")).thenReturn(processFlow);
        when(flowService.getById("flow-1")).thenReturn(processFlow);
        when(nodeService.selectDagNodeByNodeCode("node-1")).thenReturn(node);
        when(context.getBean("testExecutor")).thenReturn(executor);
        when(executor.buildRunParams(any(DagRunParams.class))).thenAnswer(call -> call.getArgument(0));
    }

    /**
     * 执行异常抛出时message必须带执行节点编码（保留原始cause），
     * 使调度器直接取e.getMessage()写入实例异常信息时能看到执行的nodeCode
     */
    @Test
    public void executionFailureCarriesNodeCodeInMessage() {
        IllegalStateException original = new IllegalStateException("节点执行失败");
        doThrow(original).when(executor).executeTask(anyString());

        try {
            service.executeProcessMain("process-1");
            fail("执行失败应抛出异常以触发事务回滚");
        } catch (RuntimeException e) {
            assertEquals("节点[node-1]执行失败: 节点执行失败", e.getMessage());
            assertSame(original, e.getCause());
        }

        verify(flowService, never()).updateById(any(SyDagProcessFlow.class));
        verify(flowService, never()).getById(anyString());
    }

    @Test
    public void failureHandlerUpdatesExactFlowAndRetryInformation() {
        IllegalStateException original = new IllegalStateException("节点执行失败");
        long before = System.currentTimeMillis();

        service.handleProcessFailureWithoutTransaction("process-1", original);

        assertEquals(DagProcessStatusConstant.STATUS_FAILED, processFlow.getStatus());
        assertEquals("IllegalStateException: 节点执行失败", processFlow.getExMessage());
        assertNull(processFlow.getFinishTime());
        assertEquals(DagProcessStatusConstant.STATUS_PENDING, processMain.getStatus());
        assertEquals(Integer.valueOf(1), processMain.getRunCount());
        assertTrue(processMain.getPreRunTime().getTime() > before);
        // 实例异常信息带上本次执行的节点编码，流程异常信息保持原样（流程表已有node_code字段）
        assertEquals("节点[node-1]执行失败: IllegalStateException: 节点执行失败", processMain.getExMessage());
        verify(flowService).selectFirstExecutableByProcessId("process-1");
        verify(flowService).getById("flow-1");
        verify(flowService).updateById(processFlow);
        verify(mainService).updateById(processMain);
    }

    /**
     * 执行层抛出的带节点前缀包装异常，失败处理时取原始异常记录，不重复拼节点信息
     */
    @Test
    public void failureHandlerUnwrapsNodePrefixedException() {
        IllegalStateException original = new IllegalStateException("节点执行失败");

        service.handleProcessFailureWithoutTransaction("process-1",
                new RuntimeException("节点[node-1]执行失败: 节点执行失败", original));

        assertEquals("节点[node-1]执行失败: IllegalStateException: 节点执行失败", processMain.getExMessage());
        assertEquals("IllegalStateException: 节点执行失败", processFlow.getExMessage());
    }

    @Test
    public void viewRecordsFailureOnlyAfterExecutionRollback() {
        IDagProcessService delegate = mock(IDagProcessService.class);
        when(delegate.getProcessMainById("process-1")).thenReturn(processMain);
        RuntimeException failure = new RuntimeException("节点[node-1]执行失败: 节点执行失败",
                new IllegalStateException("节点执行失败"));
        doThrow(failure).when(delegate).executeProcessMain("process-1");

        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        TransactionStatus executionStatus = mock(TransactionStatus.class);
        TransactionStatus failureStatus = mock(TransactionStatus.class);
        when(manager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(executionStatus, failureStatus);
        DagProcessServiceView view = createView(delegate, manager);

        view.executeProcessMain("process-1");

        InOrder order = inOrder(manager, delegate);
        order.verify(manager).getTransaction(any(TransactionDefinition.class));
        order.verify(delegate).executeProcessMain("process-1");
        order.verify(manager).rollback(executionStatus);
        order.verify(manager).getTransaction(any(TransactionDefinition.class));
        order.verify(delegate).handleProcessFailureWithoutTransaction("process-1", failure);
        order.verify(manager).commit(failureStatus);
        verify(manager, never()).commit(executionStatus);
        ArgumentCaptor<TransactionDefinition> definitions = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(manager, times(2)).getTransaction(definitions.capture());
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW,
                definitions.getAllValues().get(1).getPropagationBehavior());
    }

    @Test
    public void failureWriteExceptionRollsBackFailureTransaction() {
        IDagProcessService delegate = mock(IDagProcessService.class);
        when(delegate.getProcessMainById("process-1")).thenReturn(processMain);
        RuntimeException executionError = new IllegalStateException("执行失败");
        RuntimeException writeError = new IllegalStateException("失败记录写入失败");
        doThrow(executionError).when(delegate).executeProcessMain("process-1");
        doThrow(writeError).when(delegate).handleProcessFailureWithoutTransaction("process-1", executionError);
        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        TransactionStatus executionStatus = mock(TransactionStatus.class);
        TransactionStatus failureStatus = mock(TransactionStatus.class);
        when(manager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(executionStatus, failureStatus);

        try {
            createView(delegate, manager).executeProcessMain("process-1");
            fail("失败记录写入异常不能被吞掉");
        } catch (RuntimeException e) {
            assertSame(writeError, e);
        }
        verify(manager).rollback(executionStatus);
        verify(manager).rollback(failureStatus);
        verify(manager, never()).commit(any(TransactionStatus.class));
    }

    @Test
    public void serviceDoesNotSwallowFailureWriteException() {
        RuntimeException writeError = new IllegalStateException("流程失败记录写入失败");
        doThrow(writeError).when(flowService).updateById(any(SyDagProcessFlow.class));
        try {
            service.handleProcessFailureWithoutTransaction("process-1",
                    new IllegalStateException("执行失败"));
            fail("写入异常应抛给API层回滚失败处理事务");
        } catch (RuntimeException e) {
            assertSame(writeError, e);
        }
        verify(mainService, never()).updateById(any(SyDagProcessMain.class));
    }

    @Test
    public void failedFlowRetriesFromItsStoredPage() {
        processFlow.setStatus(DagProcessStatusConstant.STATUS_FAILED);
        processFlow.setRunParam("{\"totalPages\":3,\"pageIndex\":1}");

        service.executeProcessMain("process-1");

        assertEquals(DagProcessStatusConstant.STATUS_RUNNING, processFlow.getStatus());
        assertNotNull(processFlow.getRunTime());
        DagRunParams saved = (DagRunParams) JsonUtil.parseObject(processFlow.getRunParam(), DagRunParams.class);
        assertEquals(Integer.valueOf(2), saved.getPageIndex());
        verify(executor).executeTask(anyString());
        verify(flowService).updateById(processFlow);
    }

    @Test
    public void missingTotalPagesRunsAsSinglePage() {
        service.executeProcessMain("process-1");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(executor).executeTask(captor.capture());
        DagRunParams sent = (DagRunParams) JsonUtil.parseObject(captor.getValue(), DagRunParams.class);
        assertEquals(Integer.valueOf(1), sent.getTotalPages());
        assertEquals(Integer.valueOf(0), sent.getPageIndex());
        assertNull(sent.getIds());
        assertNull(sent.getTradeDate());
        assertNull(sent.getStartDate());
        assertNull(sent.getEndDate());
        assertEquals(DagProcessStatusConstant.STATUS_SUCCESS, processFlow.getStatus());
        assertEquals("{}", processFlow.getRunParam());
        verify(flowService).updateById(processFlow);
    }

    @Test
    public void formattedParamsDoNotMutateStoredRunParam() {
        processFlow.setRunParam("{\"totalPages\":3,\"pageIndex\":1,\"startDate\":\"2026-11-01\"}");
        when(executor.buildRunParams(any(DagRunParams.class))).thenAnswer(call -> {
            DagRunParams executeParams = call.getArgument(0);
            executeParams.setStartDate("20261101");
            return executeParams;
        });

        service.executeProcessMain("process-1");

        DagRunParams saved = (DagRunParams) JsonUtil.parseObject(processFlow.getRunParam(), DagRunParams.class);
        assertEquals("2026-11-01", saved.getStartDate());
        assertEquals(Integer.valueOf(2), saved.getPageIndex());
        assertEquals(Integer.valueOf(3), saved.getTotalPages());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(executor).executeTask(captor.capture());
        DagRunParams sent = (DagRunParams) JsonUtil.parseObject(captor.getValue(), DagRunParams.class);
        assertEquals("20261101", sent.getStartDate());
        assertEquals(Integer.valueOf(1), sent.getPageIndex());
    }

    @Test
    public void executeParamsSlicesIdsByPageSizeAndIndex() {
        DagRunParams params = new DagRunParams();
        params.setIds(Arrays.asList("1", "2", "3", "4", "5"));
        params.setPageSize(2);
        params.setPageIndex(1);
        params.setTotalPages(3);
        processFlow.setRunParam(JsonUtil.getJSONString(params));

        service.executeProcessMain("process-1");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(executor).executeTask(captor.capture());
        DagRunParams sent = (DagRunParams) JsonUtil.parseObject(captor.getValue(), DagRunParams.class);
        assertEquals(Arrays.asList("3", "4"), sent.getIds());
        assertEquals(Integer.valueOf(1), sent.getPageIndex());
        DagRunParams saved = (DagRunParams) JsonUtil.parseObject(processFlow.getRunParam(), DagRunParams.class);
        assertEquals(Arrays.asList("1", "2", "3", "4", "5"), saved.getIds());
        assertEquals(Integer.valueOf(2), saved.getPageIndex());
    }

    @Test
    public void executeParamsAssignsOneDatePerPageWhenNoIdsOrTradeDate() {
        DagRunParams params = new DagRunParams();
        params.setIds(Collections.emptyList());
        params.setStartDate("2026-11-01");
        params.setEndDate("2026-11-03");
        params.setPageSize(100);
        params.setPageIndex(1);
        params.setTotalPages(3);
        processFlow.setRunParam(JsonUtil.getJSONString(params));

        service.executeProcessMain("process-1");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(executor).executeTask(captor.capture());
        DagRunParams sent = (DagRunParams) JsonUtil.parseObject(captor.getValue(), DagRunParams.class);
        assertEquals("2026-11-02", sent.getTradeDate());
        assertEquals(Integer.valueOf(1), sent.getPageIndex());
        DagRunParams saved = (DagRunParams) JsonUtil.parseObject(processFlow.getRunParam(), DagRunParams.class);
        assertNull(saved.getTradeDate());
        assertEquals(Integer.valueOf(2), saved.getPageIndex());
    }

    @Test
    public void assignExecuteParamsAdvancesPageIndexNormally() {
        DagRunParams params = new DagRunParams();
        params.setPageIndex(0);

        ReflectionTestUtils.invokeMethod(service, "assignExecuteParams", params, new DagRunParams(), 3, 0);

        assertEquals(Integer.valueOf(1), params.getPageIndex());
    }

    @Test
    public void assignExecuteParamsKeepsLastPageIndex() {
        DagRunParams params = new DagRunParams();
        params.setPageIndex(2);

        ReflectionTestUtils.invokeMethod(service, "assignExecuteParams", params, new DagRunParams(), 3, 2);

        assertEquals(Integer.valueOf(2), params.getPageIndex());
    }

    @Test
    public void assignExecuteParamsKeepsLastPageWhenDateRangeReversed() {
        DagRunParams params = new DagRunParams();
        params.setIds(Collections.emptyList());
        params.setStartDate("2026-11-03");
        params.setEndDate("2026-11-01");
        params.setPageIndex(0);

        ReflectionTestUtils.invokeMethod(service, "assignExecuteParams", params, new DagRunParams(), 3, 0);

        assertEquals(Integer.valueOf(2), params.getPageIndex());
    }

    @Test
    public void mainPageQueryIncludesPendingAndRunningBeforeDueTime() throws IOException {
        SyDagProcessMainListReqVo request = new SyDagProcessMainListReqVo();
        request.setStatusList(List.of(DagProcessStatusConstant.STATUS_PENDING, DagProcessStatusConstant.STATUS_RUNNING));
        request.setPreRunTimeEnd(new Date());

        BoundSql boundSql = buildProcessMainPageQuery(request);
        String sql = boundSql.getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("status in"));
        assertTrue(sql.contains("pre_run_time <= ?"));
        assertFalse(sql.contains("status = ?"));
        assertEquals(3, boundSql.getParameterMappings().size());
        assertEquals("0", boundSql.getAdditionalParameter("__frch_status_0"));
        assertEquals("1", boundSql.getAdditionalParameter("__frch_status_1"));
    }

    @Test
    public void mainPageQueryPreservesSingleStatusForMissingOrEmptyStatusList() throws IOException {
        for (List<String> statusList : Arrays.<List<String>>asList(null, Collections.emptyList())) {
            SyDagProcessMainListReqVo request = new SyDagProcessMainListReqVo();
            request.setStatus(DagProcessStatusConstant.STATUS_RUNNING);
            request.setStatusList(statusList);

            BoundSql boundSql = buildProcessMainPageQuery(request);
            String sql = boundSql.getSql().replaceAll("\\s+", " ");
            assertTrue(sql.contains("status = ?"));
            assertFalse(sql.contains("status in"));
            assertEquals(1, boundSql.getParameterMappings().size());
        }
    }

    private BoundSql buildProcessMainPageQuery(SyDagProcessMainListReqVo request) throws IOException {
        String resource = "mapper/SyDagProcessMainMapper.xml";
        Configuration configuration = new Configuration();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull("实例主表Mapper资源必须存在", input);
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
        return configuration.getMappedStatement(
                "com.kk.business.quantization.dao.mapper.SyDagProcessMainMapper.selectSyDagProcessMainPageList")
                .getBoundSql(Collections.singletonMap("syDagProcessMainListReqVo", request));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void mainFailureUpdatePersistsCountWithErrorAndRetryTime() {
        SyDagProcessMainMapper mapper = mock(SyDagProcessMainMapper.class);
        SyDagProcessMainServiceImpl mainServiceImpl = new SyDagProcessMainServiceImpl();
        ReflectionTestUtils.setField(mainServiceImpl, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        Date retryTime = new Date();

        assertEquals(1, mainServiceImpl.updateExMsgAndPreRunTime("process-1", "执行失败", retryTime, 7));

        ArgumentCaptor<UpdateWrapper<SyDagProcessMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper).update(isNull(), captor.capture());
        UpdateWrapper<SyDagProcessMain> wrapper = captor.getValue();
        assertEquals(3, wrapper.getSqlSet().split(",").length);
        assertTrue(wrapper.getSqlSet().contains("ex_message="));
        assertTrue(wrapper.getSqlSet().contains("pre_run_time="));
        assertTrue(wrapper.getSqlSet().contains("run_count="));
        assertTrue(wrapper.getSqlSegment().contains("process_id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("process-1"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("执行失败"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(retryTime));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(7));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void mainFailureUpdateAtLimitSetsStatusInOneUpdate() {
        SyDagProcessMainMapper mapper = mock(SyDagProcessMainMapper.class);
        SyDagProcessMainServiceImpl mainServiceImpl = new SyDagProcessMainServiceImpl();
        ReflectionTestUtils.setField(mainServiceImpl, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        Date retryTime = new Date();

        mainServiceImpl.updateExMsgAndPreRunTime("process-1", "执行失败", retryTime, 20, DagProcessStatusConstant.STATUS_SUSPENDED);

        // 达到上限挂起：状态+次数+异常信息+预执行时间一次update完成
        ArgumentCaptor<UpdateWrapper<SyDagProcessMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper, times(1)).update(isNull(), captor.capture());
        UpdateWrapper<SyDagProcessMain> wrapper = captor.getValue();
        assertTrue(wrapper.getSqlSet().contains("status="));
        assertTrue(wrapper.getSqlSet().contains("ex_message="));
        assertTrue(wrapper.getSqlSet().contains("pre_run_time="));
        assertTrue(wrapper.getSqlSet().contains("run_count="));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(DagProcessStatusConstant.STATUS_SUSPENDED));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("process-1"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(20));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void mainRestartUpdateSetsPendingStatusAndResetsCountInOneUpdate() {
        SyDagProcessMainMapper mapper = mock(SyDagProcessMainMapper.class);
        SyDagProcessMainServiceImpl mainServiceImpl = new SyDagProcessMainServiceImpl();
        ReflectionTestUtils.setField(mainServiceImpl, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        mainServiceImpl.updateExMsgAndPreRunTime("process-1", null, new Date(), 0, DagProcessStatusConstant.STATUS_PENDING);

        // 重新执行：状态、执行次数、异常信息、预执行时间一次update完成
        ArgumentCaptor<UpdateWrapper<SyDagProcessMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper, times(1)).update(isNull(), captor.capture());
        UpdateWrapper<SyDagProcessMain> wrapper = captor.getValue();
        assertEquals(4, wrapper.getSqlSet().split(",").length);
        assertTrue(wrapper.getSqlSet().contains("status="));
        assertTrue(wrapper.getSqlSet().contains("run_count="));
        assertTrue(wrapper.getSqlSet().contains("ex_message="));
        assertTrue(wrapper.getSqlSet().contains("pre_run_time="));
        assertTrue(wrapper.getSqlSegment().contains("process_id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(DagProcessStatusConstant.STATUS_PENDING));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(0));
    }

    @Test
    public void mainRestartApiUsesFiveParamUpdateOnly() {
        ISyDagProcessMainService mainServiceMock = mock(ISyDagProcessMainService.class);
        SyDagProcessMainServiceApi api = new SyDagProcessMainServiceApi();
        api.syDagProcessMainService = mainServiceMock;
        when(mainServiceMock.updateExMsgAndPreRunTime(anyString(), isNull(), any(Date.class), anyInt(), anyString())).thenReturn(1);

        assertEquals(1, api.restartSyDagProcessMain("process-1"));

        ArgumentCaptor<Date> preRunTimeCaptor = ArgumentCaptor.forClass(Date.class);
        verify(mainServiceMock, times(1)).updateExMsgAndPreRunTime(eq("process-1"), isNull(), preRunTimeCaptor.capture(),
                eq(0), eq(DagProcessStatusConstant.STATUS_PENDING));
        assertNotNull(preRunTimeCaptor.getValue());
        // 不会走旧的四参数签名（避免两次update）
        verify(mainServiceMock, never()).updateExMsgAndPreRunTime(anyString(), any(), any(Date.class), anyInt());
    }

    @Test
    public void batchRestartApiUpdatesEachSelectedProcessOnce() {
        ISyDagProcessMainService mainServiceMock = mock(ISyDagProcessMainService.class);
        SyDagProcessMainServiceApi api = new SyDagProcessMainServiceApi();
        api.syDagProcessMainService = mainServiceMock;
        when(mainServiceMock.updateExMsgAndPreRunTime(anyString(), isNull(), any(Date.class), anyInt(), anyString())).thenReturn(1);

        // 空白id被跳过，有效id每个一次update
        assertEquals(2, api.batchRestartSyDagProcessMain(Arrays.asList("process-1", "process-2", "  ")));

        verify(mainServiceMock, times(2)).updateExMsgAndPreRunTime(anyString(), isNull(), any(Date.class), eq(0),
                eq(DagProcessStatusConstant.STATUS_PENDING));
    }

    @Test(expected = BusinessException.class)
    public void batchRestartApiRejectsEmptySelection() {
        ISyDagProcessMainService mainServiceMock = mock(ISyDagProcessMainService.class);
        SyDagProcessMainServiceApi api = new SyDagProcessMainServiceApi();
        api.syDagProcessMainService = mainServiceMock;

        api.batchRestartSyDagProcessMain(Collections.emptyList());
    }

    @Test(expected = BusinessException.class)
    public void batchRestartApiRollsBackWhenAnyProcessMissing() {
        ISyDagProcessMainService mainServiceMock = mock(ISyDagProcessMainService.class);
        SyDagProcessMainServiceApi api = new SyDagProcessMainServiceApi();
        api.syDagProcessMainService = mainServiceMock;
        when(mainServiceMock.updateExMsgAndPreRunTime(anyString(), isNull(), any(Date.class), anyInt(), anyString()))
                .thenReturn(1)
                .thenThrow(new BusinessException("DAG执行实例异常信息、预执行时间和执行次数更新失败!"));

        api.batchRestartSyDagProcessMain(Arrays.asList("process-1", "process-missing"));
    }

    @Test(expected = BusinessException.class)
    public void mainFailureUpdateThrowsWhenNoRowIsUpdated() {
        SyDagProcessMainMapper mapper = mock(SyDagProcessMainMapper.class);
        SyDagProcessMainServiceImpl mainServiceImpl = new SyDagProcessMainServiceImpl();
        ReflectionTestUtils.setField(mainServiceImpl, "baseMapper", mapper);

        mainServiceImpl.updateExMsgAndPreRunTime("missing-process", "执行失败", new Date(), 1);
    }

    @Test
    public void dagMainPageQueryLimitsCountAndPreservesDueTime() throws IOException {
        for (int limit : new int[]{0, 20}) {
            SyDagMainListReqVo request = new SyDagMainListReqVo();
            request.setRunCountMax(limit);
            request.setStatus(DagStatusConstant.ENABLED);
            request.setPreRunTimeEnd(DateUtil.date2String(new Date(), DateUtil.PATTERN_STANDARD19H));

            BoundSql boundSql = buildDagMainPageQuery(request);
            String sql = boundSql.getSql().replaceAll("\\s+", " ");
            assertTrue(sql.contains("COALESCE(a.run_count, 0) <= ?"));
            assertTrue(sql.contains("a.pre_run_time <= ?"));
            assertTrue(sql.contains("a.status = ?"));
            assertTrue(sql.contains("a.run_count as 'runCount'"));
            assertEquals(3, boundSql.getParameterMappings().size());
            assertTrue(boundSql.getParameterMappings().stream()
                    .anyMatch(parameter -> "syDagMainListReqVo.runCountMax".equals(parameter.getProperty())));
        }
    }

    @Test
    public void dagMainPageQueryDoesNotRestrictCountForOldCallers() throws IOException {
        SyDagMainListReqVo request = new SyDagMainListReqVo();
        assertNull(request.getRunCountMax());
        BoundSql boundSql = buildDagMainPageQuery(request);
        assertFalse(boundSql.getSql().contains("COALESCE(a.run_count, 0)"));
        assertEquals(0, boundSql.getParameterMappings().size());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void dagMainFailurePersistsCountWithErrorAndRetryTime() {
        SyDagMainMapper mapper = mock(SyDagMainMapper.class);
        SyDagMainServiceImpl dagService = new SyDagMainServiceImpl();
        ReflectionTestUtils.setField(dagService, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        Date retryTime = new Date();

        assertEquals(1, dagService.updateExMsgAndPreRunTime("dag-1", null, retryTime, 7));

        ArgumentCaptor<UpdateWrapper<SyDagMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper).update(isNull(), captor.capture());
        UpdateWrapper<SyDagMain> wrapper = captor.getValue();
        assertEquals(3, wrapper.getSqlSet().split(",").length);
        assertTrue(wrapper.getSqlSet().contains("ex_message="));
        assertTrue(wrapper.getSqlSet().contains("pre_run_time="));
        assertTrue(wrapper.getSqlSet().contains("run_count="));
        assertTrue(wrapper.getSqlSegment().contains("dag_id"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("dag-1"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(retryTime));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(7));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void dagMainSuccessUpdateResetsCountToZero() {
        SyDagMainMapper mapper = mock(SyDagMainMapper.class);
        SyDagMainServiceImpl dagService = new SyDagMainServiceImpl();
        ReflectionTestUtils.setField(dagService, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        dagService.updateExMsgAndPreRunTime("dag-1", null, new Date(), 0);

        ArgumentCaptor<UpdateWrapper<SyDagMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper).update(isNull(), captor.capture());
        assertTrue(captor.getValue().getSqlSet().contains("run_count="));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(0));
        // 未传status时不更新状态字段
        assertTrue(!captor.getValue().getSqlSet().contains("status="));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void dagMainUpdateWithStatusSetsAllFieldsInOneUpdate() {
        SyDagMainMapper mapper = mock(SyDagMainMapper.class);
        SyDagMainServiceImpl dagService = new SyDagMainServiceImpl();
        ReflectionTestUtils.setField(dagService, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        dagService.updateExMsgAndPreRunTime("dag-1", null, new Date(), 0, "1");

        // 重新执行场景：状态+次数+异常信息+预执行时间一次update完成
        ArgumentCaptor<UpdateWrapper<SyDagMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper, times(1)).update(isNull(), captor.capture());
        String sqlSet = captor.getValue().getSqlSet();
        assertTrue(sqlSet.contains("status="));
        assertTrue(sqlSet.contains("run_count="));
        assertTrue(sqlSet.contains("ex_message="));
        assertTrue(sqlSet.contains("pre_run_time="));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue("1"));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(0));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void dagMainOriginalUpdateDoesNotTouchCount() {
        SyDagMainMapper mapper = mock(SyDagMainMapper.class);
        SyDagMainServiceImpl dagService = new SyDagMainServiceImpl();
        ReflectionTestUtils.setField(dagService, "baseMapper", mapper);
        when(mapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        dagService.updateExMsgAndPreRunTime("dag-1", null, new Date());

        ArgumentCaptor<UpdateWrapper<SyDagMain>> captor = ArgumentCaptor.forClass(UpdateWrapper.class);
        verify(mapper).update(isNull(), captor.capture());
        assertFalse(captor.getValue().getSqlSet().contains("run_count"));
        // 默认值只在新增时设置，避免编辑或启禁用时把计数覆盖为0
        assertNull(new SyDagMain().getRunCount());
    }

    @Test(expected = BusinessException.class)
    public void dagMainFailureUpdateRejectsMissingRow() {
        SyDagMainMapper mapper = mock(SyDagMainMapper.class);
        SyDagMainServiceImpl dagService = new SyDagMainServiceImpl();
        ReflectionTestUtils.setField(dagService, "baseMapper", mapper);
        dagService.updateExMsgAndPreRunTime("missing-dag", "执行失败", new Date(), 1);
    }

    private BoundSql buildDagMainPageQuery(SyDagMainListReqVo request) throws IOException {
        String resource = "mapper/SyDagMainMapper.xml";
        Configuration configuration = new Configuration();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull("DAG主表Mapper资源必须存在", input);
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
        return configuration.getMappedStatement(
                "com.kk.business.quantization.dao.mapper.SyDagMainMapper.selectSyDagMainPageList")
                .getBoundSql(Collections.singletonMap("syDagMainListReqVo", request));
    }

    private DagProcessServiceView createView(IDagProcessService delegate, PlatformTransactionManager manager) {
        DagProcessServiceApi target = new DagProcessServiceApi();
        ReflectionTestUtils.setField(target, "dagProcessService", delegate);
        BaseTransactionAspect aspect = new BaseTransactionAspect();
        ReflectionTestUtils.setField(aspect, "transactionManager", manager);
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        DagProcessServiceApi proxy = factory.getProxy();
        DagProcessServiceView view = new DagProcessServiceView();
        ReflectionTestUtils.setField(view, "dagProcessService", delegate);
        ReflectionTestUtils.setField(view, "dagProcessServiceApi", proxy);
        return view;
    }
}
