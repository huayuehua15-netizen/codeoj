package com.codeoj.server.service;

import com.codeoj.server.vo.LeaderboardVO;

/**
 * 排行榜服务（论文 5.6：Redis ZSet oj:leaderboard:ac 为唯一数据源，分页倒序取前 N 名）。
 */
public interface LeaderboardService {

    /** 排行榜分页 */
    LeaderboardVO page(long page, long size);

    /** AC 时更新排行（oj-judge 调用同名逻辑，此处供对账任务使用） */
    void incr(Long userId);

    /**
     * 全站近 days 天提交活跃度（首页活跃度热力图）。
     *
     * <p>返回等长日序列（无提交的日期补 0），形状与个人趋势接口
     * {@code GET /api/submissions/trend} 一致，前端可直接复用
     * {@code buildHeatmapGrid}。走 {@code /api/leaderboard/**} 的匿名白名单，
     * 因此只做全站聚合、不回传任何用户维度信息。
     */
    java.util.List<java.util.Map<String, Object>> activity(int days);
}
