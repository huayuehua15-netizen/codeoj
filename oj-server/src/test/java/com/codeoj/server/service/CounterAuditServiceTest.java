package com.codeoj.server.service;

import com.codeoj.server.mapper.SubmissionMapper;
import com.codeoj.server.vo.CounterAuditVO;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 题目冗余计数对账（{@link CounterAuditService}）。
 *
 * <p>关键行为：
 * <ul>
 *   <li>只读模式下绝不能写库——管理员点"检查"不该产生副作用；</li>
 *   <li>修正必须逐题按 submission 重算，而不是"把存值减掉偏差"（后者在并发写入下会算错）；</li>
 *   <li>无漂移时不做任何 UPDATE，避免无谓的行锁与写放大。</li>
 * </ul>
 */
class CounterAuditServiceTest {

    private final SubmissionMapper mapper = mock(SubmissionMapper.class);
    private final CounterAuditService service = new CounterAuditService(mapper);

    /** MySQL 聚合结果的列类型在驱动里可能是 Long/Integer/BigInteger，统一取 longValue */
    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    void checkOnlyNeverWritesToDatabase() {
        when(mapper.findCounterDrift()).thenReturn(List.of(
                row("problemId", 1L, "title", "A+B Problem",
                        "storedSubmit", 32L, "storedAccepted", 28L,
                        "actualSubmit", 31L, "actualAccepted", 27L)));
        when(mapper.countAllProblems()).thenReturn(52);

        CounterAuditVO vo = service.audit(false);

        assertEquals(1, vo.getDriftCount());
        assertEquals(52, vo.getTotalProblems());
        assertFalse(vo.isApplied());
        verify(mapper, never()).resyncProblemCounters(anyLong());
    }

    @Test
    void repairResyncsEachDriftedProblemExactlyOnce() {
        when(mapper.findCounterDrift()).thenReturn(List.of(
                row("problemId", 1L, "title", "A+B Problem",
                        "storedSubmit", 32L, "storedAccepted", 28L,
                        "actualSubmit", 31L, "actualAccepted", 27L),
                row("problemId", 7L, "title", "Two Sum",
                        "storedSubmit", 5L, "storedAccepted", 5L,
                        "actualSubmit", 3L, "actualAccepted", 2L)));
        when(mapper.resyncProblemCounters(anyLong())).thenReturn(1);
        when(mapper.countAllProblems()).thenReturn(52);

        CounterAuditVO vo = service.audit(true);

        assertTrue(vo.isApplied());
        assertEquals(2, vo.getDriftCount());
        verify(mapper, times(1)).resyncProblemCounters(1L);
        verify(mapper, times(1)).resyncProblemCounters(7L);
    }

    @Test
    void cleanDatabaseSkipsUpdateEntirely() {
        when(mapper.findCounterDrift()).thenReturn(List.of());
        when(mapper.countAllProblems()).thenReturn(52);

        CounterAuditVO vo = service.audit(true);

        assertEquals(0, vo.getDriftCount());
        assertTrue(vo.getRows().isEmpty());
        verify(mapper, never()).resyncProblemCounters(anyLong());
    }

    @Test
    void deltasAreStoredMinusActualAndCanBeNegative() {
        when(mapper.findCounterDrift()).thenReturn(List.of(
                row("problemId", 3L, "title", "Legacy",
                        "storedSubmit", 10L, "storedAccepted", 1L,
                        "actualSubmit", 12L, "actualAccepted", 4L)));
        when(mapper.countAllProblems()).thenReturn(52);

        CounterAuditVO.DriftRow item = service.audit(false).getRows().get(0);

        // 存值偏小同样属于漂移（手工改库/迁移漏算），偏差可以是负数
        assertEquals(-2L, item.getSubmitDelta());
        assertEquals(-3L, item.getAcceptedDelta());
    }

    @Test
    void numericColumnsMappedAsIntegerAreStillRead() {
        // MySQL COUNT 走 Integer、SUM 走 BigDecimal 都出现过，不能只认 Long
        when(mapper.findCounterDrift()).thenReturn(List.of(
                row("problemId", 9, "title", "T",
                        "storedSubmit", 4, "storedAccepted", 2,
                        "actualSubmit", 6, "actualAccepted", 3)));
        when(mapper.countAllProblems()).thenReturn(52);

        CounterAuditVO.DriftRow item = service.audit(false).getRows().get(0);

        assertEquals(9L, item.getProblemId());
        assertEquals(4L, item.getStoredSubmit());
        assertEquals(6L, item.getActualSubmit());
        assertEquals(-2L, item.getSubmitDelta());
    }
}
