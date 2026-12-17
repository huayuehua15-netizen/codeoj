package com.codeoj.server.controller;

import com.codeoj.common.result.R;
import com.codeoj.server.mapper.SubmissionMapper;
import com.codeoj.server.security.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人聚合数据接口（API.md v1.9）：趋势（统计页图表/主页热力图）与语言分布。
 * 与 SubmissionController 的区别：这里只做本人维度的小聚合，直读 Mapper、不过 Service 事务层。
 */
@RestController
@RequestMapping("/api/submissions")
public class SubmissionTrendController {

    /**
     * days 上限：366 天（API.md v1.9 由 30 放宽）。个人主页热力图要展示近 26 周（182 天），
     * 30 天的上限正是"个人页只有统计、没有活动历史"的原因；366 覆盖整年，
     * 且是本人数据 + 登录态限定，不存在越权或刷量面。
     */
    static final int MAX_DAYS = 366;

    private final SubmissionMapper submissionMapper;

    public SubmissionTrendController(SubmissionMapper submissionMapper) {
        this.submissionMapper = submissionMapper;
    }

    /**
     * 近 days 天提交趋势（个人维度，默认 7 天，上限 366）。
     *
     * <p>SQL 只会有提交的日子，直接返回会让前端折线图把 7 天压成 2 个点、
     * 柱状图丢掉空档（"近 7 天"看起来像"近 2 天"）。这里按天补零成等长序列，
     * 保证 X 轴刻度与 days 严格对应，前端不需要再猜缺哪天。
     */
    @GetMapping("/trend")
    public R<List<Map<String, Object>>> trend(@RequestParam(name = "days", defaultValue = "7") int days,
                                              @AuthenticationPrincipal LoginUser user) {
        int span = Math.max(1, Math.min(days, MAX_DAYS));
        List<Map<String, Object>> rows = submissionMapper.trendByUser(user.userId(), span);

        // 稀疏结果按 yyyy-MM-dd 建索引（DATE 列可能映射成 Date / LocalDate / String，统一走 toString）
        Map<String, Map<String, Object>> byDate = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object date = row.get("date");
            if (date == null) {
                continue;
            }
            byDate.put(date.toString(), row);
        }

        List<Map<String, Object>> series = new ArrayList<>(span);
        LocalDate today = LocalDate.now();
        for (int i = span - 1; i >= 0; i--) {
            String key = today.minusDays(i).toString();
            Map<String, Object> hit = byDate.get(key);
            if (hit != null) {
                series.add(hit);
            } else {
                Map<String, Object> zero = new LinkedHashMap<>(4);
                zero.put("date", key);
                zero.put("total", 0);
                zero.put("accepted", 0);
                series.add(zero);
            }
        }
        return R.ok(series);
    }

    /** 语言分布（个人主页，API.md v1.9 §4.4b）：按提交数降序 */
    @GetMapping("/languages")
    public R<List<Map<String, Object>>> languages(@AuthenticationPrincipal LoginUser user) {
        return R.ok(submissionMapper.languageDistByUser(user.userId()));
    }

    /** 错题本（API.md v1.10 §4.4c）：尝试过且未 AC 的题目，按最近提交倒序 */
    @GetMapping("/wrongbook")
    public R<List<Map<String, Object>>> wrongBook(@AuthenticationPrincipal LoginUser user) {
        return R.ok(submissionMapper.wrongBookByUser(user.userId()));
    }

    /**
     * 题库行内"我的状态"（API.md v1.11 §4.4d）：本人 AC 过 / 尝试过的题目 ID 集合。
     * attemptedProblemIds = 有提交但从未 AC（与错题本同口径），acProblemIds = AC 过。
     * 题库页据此渲染 ✓ / · / 无标记。
     */
    @GetMapping("/me/status-map")
    public R<Map<String, List<Long>>> myStatusMap(@AuthenticationPrincipal LoginUser user) {
        List<Map<String, Object>> rows = submissionMapper.myProblemStatusByUser(user.userId());
        List<Long> ac = new ArrayList<>();
        List<Long> attempted = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (!(row.get("problemId") instanceof Number pid)) continue;
            Object acFlag = row.get("ac");
            boolean isAc = acFlag instanceof Number n && n.intValue() == 1;
            (isAc ? ac : attempted).add(pid.longValue());
        }
        return R.ok(Map.of("acProblemIds", ac, "attemptedProblemIds", attempted));
    }
}
