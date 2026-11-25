-- DAG主表新增执行次数（异常时外层累加，成功时清零，调度仅扫描<=20）。已有数据库在应用升级前执行一次。
-- 字段允许为null，查询和累加处已用COALESCE按0处理；默认值0兼容旧版本未传该字段的插入。
ALTER TABLE `sy_dag_main`
    ADD COLUMN `run_count` int DEFAULT 0 COMMENT '执行次数（异常时累计，成功时清零）' AFTER `pre_run_time`;
