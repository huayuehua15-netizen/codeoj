package com.codeoj.server.service;

import com.codeoj.server.mapper.LeaderboardStatsMapper;
import com.codeoj.server.mapper.UserMapper;
import com.codeoj.server.service.impl.LeaderboardServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 首页全站活跃度热力图的数据整形（{@link LeaderboardService#activity(int)}）。
 *
 * <p>服务层只做两件事：把「有提交的日期」补成等长日序列、把越界窗口夹回合法范围。
 * 这两件事都是前端热力图布局的隐含前提——格子数不等于天数时整张图会错位，
 * 所以在这里用单测钉住，而不是靠人眼看首页。
 */
class LeaderboardActivityTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final UserMapper users = mock(UserMapper.class);
    private final LeaderboardStatsMapper stats = mock(LeaderboardStatsMapper.class);
    private final LeaderboardServiceImpl service = new LeaderboardServiceImpl(redis, users, stats);

    /** ActivityRow 只有 getter（其余 Row 同风格），用 mock 构造，避免为测试加 setter。 */
    private static LeaderboardStatsMapper.ActivityRow row(String date, long total, long accepted) {
        LeaderboardStatsMapper.ActivityRow r = mock(LeaderboardStatsMapper.ActivityRow.class);
        when(r.getDate()).thenReturn(Date.valueOf(date));
        when(r.getTotal()).thenReturn(total);
        when(r.getAccepted()).thenReturn(accepted);
        return r;
    }

    @Test
    void missingDaysAreZeroFilledAndOrderedOldestFirst() {
        LocalDate today = LocalDate.now();
        // 只给「今天」和「今天往前两天」两天有数据，中间那天必须补 0。
        // 注意：先在 thenReturn 之外把 stub 打完，否则 row() 里的 when() 会把外层 stub 打断。
        LeaderboardStatsMapper.ActivityRow older = row(today.minusDays(2).toString(), 7L, 3L);
        LeaderboardStatsMapper.ActivityRow latest = row(today.toString(), 4L, 1L);
        when(stats.activityByDay(anyInt())).thenReturn(List.of(older, latest));

        List<Map<String, Object>> series = service.activity(3);

        assertEquals(3, series.size(), "序列长度必须等于回溯天数");
        assertEquals(today.minusDays(2).toString(), series.get(0).get("date"), "最旧的一天在前");
        assertEquals(7L, series.get(0).get("total"));
        assertEquals(3L, series.get(0).get("accepted"));
        assertEquals(0L, series.get(1).get("total"), "无提交的日期补 0 而非缺项");
        assertEquals(0L, series.get(1).get("accepted"));
        assertEquals(today.toString(), series.get(2).get("date"));
        assertEquals(4L, series.get(2).get("total"));
    }

    @Test
    void emptyResultStillReturnsFullZeroSeries() {
        when(stats.activityByDay(anyInt())).thenReturn(List.of());

        List<Map<String, Object>> series = service.activity(26);

        assertEquals(26, series.size(), "平台冷启动也要返回完整网格，否则前端列数不足");
        assertTrue(series.stream().allMatch(p -> Long.valueOf(0L).equals(p.get("total"))));
    }

    @Test
    void windowIsClampedToSaneRange() {
        when(stats.activityByDay(anyInt())).thenReturn(List.of());

        assertEquals(1, service.activity(0).size(), "days=0 退化为只看今天");
        assertEquals(1, service.activity(-30).size(), "负数不得穿透成空序列");
        assertEquals(366, service.activity(100_000).size(), "超上限夹到 366，避免一次拉爆全表");
        verify(stats).activityByDay(366);
    }

    @Test
    void nullAggregateColumnsDoNotLeakNullToFrontend() {
        LocalDate today = LocalDate.now();
        LeaderboardStatsMapper.ActivityRow half = mock(LeaderboardStatsMapper.ActivityRow.class);
        when(half.getDate()).thenReturn(Date.valueOf(today.toString()));
        when(half.getTotal()).thenReturn(null);
        when(half.getAccepted()).thenReturn(null);
        when(stats.activityByDay(anyInt())).thenReturn(List.of(half));

        Map<String, Object> point = service.activity(1).get(0);

        assertNotNull(point.get("total"), "SUM() 在空分组下可能为 NULL，前端按数字渲染不能收到 null");
        assertEquals(0L, point.get("total"));
        assertEquals(0L, point.get("accepted"));
    }
}
