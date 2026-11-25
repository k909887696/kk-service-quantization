package com.kk.executor.quantization.service.schedule;

import com.kk.business.quantization.constant.DagProcessStatusConstant;
import com.kk.business.quantization.constant.DagStatusConstant;
import com.kk.business.quantization.constant.DingdingSettingEnum;
import com.kk.business.quantization.model.vobase.req.SyDagMainListReqVo;
import com.kk.business.quantization.model.vobase.req.SyDagMainStatusReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagMainListResVo;
import com.kk.business.quantization.serviceapi.SyDagMainServiceApi;
import com.kk.business.quantization.model.vobase.req.SyDagProcessMainListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessMainListResVo;
import com.kk.business.quantization.model.vobase.req.SyDagProcessFlowListReqVo;
import com.kk.business.quantization.model.vobase.res.SyDagProcessFlowListResVo;
import com.kk.business.quantization.serviceapi.DagProcessServiceApi;
import com.kk.business.quantization.serviceapi.DingdingSettingServiceApi;
import com.kk.business.quantization.serviceapi.SyDagProcessFlowServiceApi;
import com.kk.business.quantization.serviceapi.SyDagProcessMainServiceApi;
import com.kk.common.base.model.PageResult;
import com.kk.common.utils.DateUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 验证调度器直接执行API，并在catch中更新错误信息。
 */
class DagExecutorScheduleTest {

    private DagExecutorSchedule schedule;
    private DagProcessServiceApi processApi;
    private SyDagProcessMainServiceApi mainApi;
    private SyDagMainServiceApi dagMainApi;
    private DingdingSettingServiceApi dingdingApi;
    private SyDagProcessFlowServiceApi flowApi;

    @BeforeEach
    void setUp() {
        schedule = new DagExecutorSchedule();
        processApi = mock(DagProcessServiceApi.class);
        mainApi = mock(SyDagProcessMainServiceApi.class);
        ReflectionTestUtils.setField(schedule, "dagProcessServiceApi", processApi);
        ReflectionTestUtils.setField(schedule, "syDagProcessMainServiceApi", mainApi);
        dagMainApi = mock(SyDagMainServiceApi.class);
        ReflectionTestUtils.setField(schedule, "syDagMainServiceApi", dagMainApi);
        dingdingApi = mock(DingdingSettingServiceApi.class);
        ReflectionTestUtils.setField(schedule, "dingdingSettingServiceApi", dingdingApi);
        flowApi = mock(SyDagProcessFlowServiceApi.class);
        ReflectionTestUtils.setField(schedule, "syDagProcessFlowServiceApi", flowApi);
    }

    @Test
    void queriesAndExecutesPendingAndRunningInstances() {
        List<SyDagProcessMainListResVo> processes = setPendingProcesses("pending-process", "running-process");
        processes.get(0).setStatus(DagProcessStatusConstant.STATUS_PENDING);
        processes.get(1).setStatus(DagProcessStatusConstant.STATUS_RUNNING);
        Date before = new Date();

        schedule.scheduleDagProcessMain();

        Date after = new Date();
        ArgumentCaptor<SyDagProcessMainListReqVo> captor = ArgumentCaptor.forClass(SyDagProcessMainListReqVo.class);
        verify(mainApi).selectSyDagProcessMainPageList(captor.capture());
        SyDagProcessMainListReqVo request = captor.getValue();
        assertEquals(List.of(DagProcessStatusConstant.STATUS_PENDING, DagProcessStatusConstant.STATUS_RUNNING),
                request.getStatusList());
        assertNull(request.getStatus());
        assertEquals(1, request.getPageIndex());
        assertEquals(100, request.getPageSize());
        assertTrue(!request.getPreRunTimeEnd().before(before));
        assertTrue(!request.getPreRunTimeEnd().after(after));
        verify(processApi).executeProcessMain("pending-process");
        verify(processApi).executeProcessMain("running-process");
    }

    @Test
    void successfulExecutionDoesNotUpdateFailure() {
        setPendingProcesses("process-1");

        schedule.scheduleDagProcessMain();

        verify(processApi).executeProcessMain("process-1");
        verifyNoMoreInteractions(processApi);
        verify(mainApi, never()).updateExMsgAndPreRunTime(anyString(), nullable(String.class), any(Date.class), anyInt());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "NULL, 1, 10", "0, 1, 10", "1, 2, 20", "2, 3, 30", "3, 4, 40",
            "4, 5, 50", "5, 6, 50", "6, 7, 100", "7, 8, 100", "8, 9, 200",
            "9, 10, 200", "10, 11, 600", "11, 12, 600", "12, 13, 600",
            "13, 14, 1200"
    }, nullValues = "NULL")
    void catchUpdatesFailureBeforeExecutingNextProcess(Integer previousCount, int expectedCount, int expectedSeconds) {
        setPendingProcesses("process-1", "process-2").get(0).setRunCount(previousCount);
        RuntimeException failure = new RuntimeException("节点[node-1]执行失败: 节点执行失败",
                new IllegalStateException("节点执行失败"));
        doThrow(failure).when(processApi).executeProcessMain("process-1");
        Date earliestRetryTime = DateUtil.addDate(new Date(), Calendar.SECOND, expectedSeconds);

        schedule.scheduleDagProcessMain();

        Date latestRetryTime = DateUtil.addDate(new Date(), Calendar.SECOND, expectedSeconds);
        ArgumentCaptor<Date> retryTime = ArgumentCaptor.forClass(Date.class);
        InOrder order = inOrder(processApi, mainApi);
        order.verify(processApi).executeProcessMain("process-1");
        order.verify(mainApi).updateExMsgAndPreRunTime(eq("process-1"), eq("【N/A】【N/A】" + failure.getMessage()), retryTime.capture(), eq(expectedCount));
        order.verify(processApi).executeProcessMain("process-2");
        assertTrue(!retryTime.getValue().before(earliestRetryTime));
        assertTrue(!retryTime.getValue().after(latestRetryTime));
        verifyNoMoreInteractions(processApi);
        verify(mainApi, never()).updateExMsgAndPreRunTime(eq("process-2"), nullable(String.class), any(Date.class), anyInt());
    }

    @ParameterizedTest
    @CsvSource(value = {"19, 20", "20, 21"})
    void processMainFailureAtLimitSuspendsAndNotifies(int previousCount, int expectedCount) {
        setPendingProcesses("process-1").get(0).setRunCount(previousCount);
        doThrow(new IllegalStateException("执行失败")).when(processApi).executeProcessMain("process-1");

        schedule.scheduleDagProcessMain();

        // 达到上限：一次update同时置已挂起+累加次数，随后发钉钉通知
        ArgumentCaptor<Date> retryTime = ArgumentCaptor.forClass(Date.class);
        verify(mainApi, times(1)).updateExMsgAndPreRunTime(eq("process-1"), eq("【N/A】【N/A】执行失败"), retryTime.capture(), eq(expectedCount),
                eq(DagProcessStatusConstant.STATUS_SUSPENDED));
        verify(mainApi, never()).updateExMsgAndPreRunTime(eq("process-1"), anyString(), any(Date.class), anyInt());
        verify(dingdingApi).sendDingdingText(eq(DingdingSettingEnum.DAG_EXCUTOR.getSettingId()),
                eq("【scheduleDagProcessMain】:【process-1】【process-1】【N/A】执行失败"), isNull(), isNull(), eq(false));
        Date earliest = DateUtil.addDate(new Date(), Calendar.SECOND, 1200);
        Date latest = DateUtil.addDate(new Date(), Calendar.SECOND, 1200);
        assertTrue(!retryTime.getValue().before(earliest));
        assertTrue(!retryTime.getValue().after(latest));
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, 1", "0, 1", "18, 19"}, nullValues = "NULL")
    void processMainFailureBelowLimitDoesNotSuspendOrNotify(Integer previousCount, int expectedCount) {
        setPendingProcesses("process-1").get(0).setRunCount(previousCount);
        doThrow(new IllegalStateException("执行失败")).when(processApi).executeProcessMain("process-1");

        schedule.scheduleDagProcessMain();

        verify(mainApi).updateExMsgAndPreRunTime(eq("process-1"), eq("【N/A】【N/A】执行失败"), any(Date.class), eq(expectedCount));
        verify(mainApi, never()).updateExMsgAndPreRunTime(anyString(), anyString(), any(Date.class), anyInt(), anyString());
        verifyNoInteractions(dingdingApi);
    }

    @Test
    void failureUpdateExceptionStopsCurrentBatch() {
        setPendingProcesses("process-1", "process-2");
        RuntimeException executionError = new IllegalStateException("执行失败");
        doThrow(executionError).when(processApi).executeProcessMain("process-1");
        when(mainApi.updateExMsgAndPreRunTime(eq("process-1"), eq("【N/A】【N/A】" + executionError.getMessage()), any(Date.class), eq(1)))
                .thenThrow(new IllegalStateException("错误信息更新失败"));

        schedule.scheduleDagProcessMain();

        verify(mainApi).updateExMsgAndPreRunTime(eq("process-1"), eq("【N/A】【N/A】" + executionError.getMessage()), any(Date.class), eq(1));
        verify(processApi, never()).executeProcessMain("process-2");
    }

    @Test
    void emptyPageDoesNotExecuteOrUpdateFailure() {
        setPendingProcesses();

        schedule.scheduleDagProcessMain();

        verifyNoInteractions(processApi);
        verify(mainApi, never()).updateExMsgAndPreRunTime(anyString(), nullable(String.class), any(Date.class), anyInt());
    }

    @Test
    void dagMainQueryLimitsRunCountToTwenty() {
        setPendingDags("dag-1");
        String before = DateUtil.date2String(new Date(), DateUtil.PATTERN_STANDARD19H);

        schedule.scheduleDagMain();

        String after = DateUtil.date2String(new Date(), DateUtil.PATTERN_STANDARD19H);
        ArgumentCaptor<SyDagMainListReqVo> captor = ArgumentCaptor.forClass(SyDagMainListReqVo.class);
        verify(dagMainApi).selectSyDagMainPageList(captor.capture());
        SyDagMainListReqVo request = captor.getValue();
        assertEquals(Integer.valueOf(20), request.getRunCountMax());
        assertEquals(DagStatusConstant.ENABLED, request.getStatus());
        assertEquals(1, request.getPageIndex());
        assertEquals(100, request.getPageSize());
        assertTrue(request.getPreRunTimeEnd().compareTo(before) >= 0);
        assertTrue(request.getPreRunTimeEnd().compareTo(after) <= 0);
        verify(processApi).executeDagMain("dag-1");
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, 1", "0, 1", "20, 21"}, nullValues = "NULL")
    void dagMainFailureIncrementsCountAfterExecution(Integer previousCount, int expectedCount) {
        setPendingDags("dag-1", "dag-2").get(0).setRunCount(previousCount);
        // 无异常消息也必须累加次数，不能根据exMessage是否为空判断执行结果
        doThrow(new IllegalStateException()).when(processApi).executeDagMain("dag-1");
        Date earliest = DateUtil.addDate(new Date(), Calendar.SECOND, 10);

        schedule.scheduleDagMain();

        Date latest = DateUtil.addDate(new Date(), Calendar.SECOND, 10);
        ArgumentCaptor<Date> retryTime = ArgumentCaptor.forClass(Date.class);
        InOrder order = inOrder(processApi, dagMainApi);
        order.verify(processApi).executeDagMain("dag-1");
        order.verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), isNull(), retryTime.capture(), eq(expectedCount));
        order.verify(processApi).executeDagMain("dag-2");
        assertTrue(!retryTime.getValue().before(earliest));
        assertTrue(!retryTime.getValue().after(latest));
    }

    @Test
    void dagMainSuccessResetsRunCountToZero() {
        SyDagMainListResVo dag = setPendingDags("dag-1").get(0);
        dag.setRunCount(20);
        dag.setRunCron("0 0 0 * * ?");

        schedule.scheduleDagMain();

        verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), isNull(), any(Date.class), eq(0));
        verify(dagMainApi, never()).updateExMsgAndPreRunTime(anyString(), nullable(String.class), any(Date.class));
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL", "''", "'  '"}, nullValues = "NULL")
    void dagMainSuccessWithoutCronUsesDefaultRetryInterval(String runCron) {
        SyDagMainListResVo dag = setPendingDags("dag-1").get(0);
        dag.setRunCount(5);
        dag.setRunCron(runCron);
        Date earliest = DateUtil.addDate(new Date(), Calendar.SECOND, 10);

        schedule.scheduleDagMain();

        Date latest = DateUtil.addDate(new Date(), Calendar.SECOND, 10);
        ArgumentCaptor<Date> nextRunTime = ArgumentCaptor.forClass(Date.class);
        verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), isNull(), nextRunTime.capture(), eq(0));
        assertTrue(!nextRunTime.getValue().before(earliest));
        assertTrue(!nextRunTime.getValue().after(latest));
    }

    @Test
    void dagMainFailureWriteErrorStopsCurrentBatch() {
        setPendingDags("dag-1", "dag-2");
        doThrow(new IllegalStateException("执行失败")).when(processApi).executeDagMain("dag-1");
        when(dagMainApi.updateExMsgAndPreRunTime(eq("dag-1"), eq("执行失败"), any(Date.class), eq(1)))
                .thenThrow(new IllegalStateException("错误更新失败"));

        schedule.scheduleDagMain();

        verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), eq("执行失败"), any(Date.class), eq(1));
        verify(processApi, never()).executeDagMain("dag-2");
    }

    @ParameterizedTest
    @CsvSource(value = {"19, 20", "20, 21"})
    void dagMainFailureAtLimitSuspendsAndNotifies(int previousCount, int expectedCount) {
        setPendingDags("dag-1").get(0).setRunCount(previousCount);
        doThrow(new IllegalStateException("执行失败")).when(processApi).executeDagMain("dag-1");

        schedule.scheduleDagMain();

        // 先累加次数，再挂起（状态置禁用），最后发钉钉通知
        InOrder order = inOrder(dagMainApi, dingdingApi);
        order.verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), eq("执行失败"), any(Date.class), eq(expectedCount));
        ArgumentCaptor<SyDagMainStatusReqVo> statusCaptor = ArgumentCaptor.forClass(SyDagMainStatusReqVo.class);
        order.verify(dagMainApi).updateSyDagMainStatus(statusCaptor.capture());
        order.verify(dingdingApi).sendDingdingText(eq(DingdingSettingEnum.DAG_EXCUTOR.getSettingId()),
                eq("【scheduleDagMain】:【dag-1】执行失败"), isNull(), isNull(), eq(false));
        assertEquals("dag-1", statusCaptor.getValue().getDagId());
        assertEquals(DagStatusConstant.DISABLED, statusCaptor.getValue().getStatus());
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, 1", "0, 1", "18, 19"}, nullValues = "NULL")
    void dagMainFailureBelowLimitDoesNotSuspendOrNotify(Integer previousCount, int expectedCount) {
        setPendingDags("dag-1").get(0).setRunCount(previousCount);
        doThrow(new IllegalStateException("执行失败")).when(processApi).executeDagMain("dag-1");

        schedule.scheduleDagMain();

        verify(dagMainApi).updateExMsgAndPreRunTime(eq("dag-1"), eq("执行失败"), any(Date.class), eq(expectedCount));
        verify(dagMainApi, never()).updateSyDagMainStatus(any(SyDagMainStatusReqVo.class));
        verifyNoInteractions(dingdingApi);
    }

    private List<SyDagMainListResVo> setPendingDags(String... dagIds) {
        PageResult<SyDagMainListResVo> page = new PageResult<>();
        page.setResult(Arrays.stream(dagIds).map(dagId -> {
            SyDagMainListResVo dag = new SyDagMainListResVo();
            dag.setDagId(dagId);
            dag.setDagName(dagId);
            return dag;
        }).toList());
        when(dagMainApi.selectSyDagMainPageList(any(SyDagMainListReqVo.class))).thenReturn(page);
        return page.getResult();
    }

    private List<SyDagProcessMainListResVo> setPendingProcesses(String... processIds) {
        PageResult<SyDagProcessMainListResVo> page = new PageResult<>();
        page.setResult(Arrays.stream(processIds).map(processId -> {
            SyDagProcessMainListResVo process = new SyDagProcessMainListResVo();
            process.setProcessId(processId);
            process.setProcessName(processId);
            return process;
        }).toList());
        when(mainApi.selectSyDagProcessMainPageList(any(SyDagProcessMainListReqVo.class))).thenReturn(page);
        return page.getResult();
    }
}
