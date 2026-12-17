package com.codeoj.server.service;

import com.codeoj.server.mapper.SubmissionMapper;
import com.codeoj.server.vo.CounterAuditVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 题目冗余计数对账（管理端运维能力）。
 *
 * <p>职责边界：只修 {@code problem} 表的两个冗余统计字段，不碰 submission 明细、
 * 不碰判题状态机——数据源永远是 submission 的真实聚合，problem 只是被校正的副本。
 * 这样即使判题侧再次写入漂移，重复执行本服务也能收敛到正确值（幂等）。
 *
 * <p>为什么不从根上改判题侧：{@code submit_count + 1} 的自增语义在 oj-judge 的
 * ResultWriter 里，属于评测链路；业务侧的合理防线是提供可重复执行的核对入口，
 * 以及在漂移影响展示前把它暴露出来。
 */
@Service
public class CounterAuditService {

    private static final Logger log = LoggerFactory.getLogger(CounterAuditService.class);

    private final SubmissionMapper submissionMapper;

    public CounterAuditService(SubmissionMapper submissionMapper) {
        this.submissionMapper = submissionMapper;
    }

    /**
     * 核对冗余计数。
     *
     * @param apply true 时顺带修正在漂移的题目；false 只读核对
     * @return 漂移明细 + 修正标记
     */
    @Transactional
    public CounterAuditVO audit(boolean apply) {
        List<Map<String, Object>> drift = submissionMapper.findCounterDrift();
        List<CounterAuditVO.DriftRow> rows = new ArrayList<>(drift.size());

        for (Map<String, Object> row : drift) {
            CounterAuditVO.DriftRow item = new CounterAuditVO.DriftRow(
                    toLong(row.get("problemId")),
                    row.get("title") == null ? "" : row.get("title").toString(),
                    toLong(row.get("storedSubmit")),
                    toLong(row.get("storedAccepted")),
                    toLong(row.get("actualSubmit")),
                    toLong(row.get("actualAccepted")));
            rows.add(item);
        }

        int fixed = 0;
        if (apply && !rows.isEmpty()) {
            for (CounterAuditVO.DriftRow item : rows) {
                fixed += submissionMapper.resyncProblemCounters(item.getProblemId());
            }
            log.info("题目计数对账完成：漂移 {} 题，修正 {} 行", rows.size(), fixed);
        }

        // 修复后重新核对一遍：返回的是「修复前发现的问题」，
        // 但 applied 为 true 时前端需要知道现在是否已经干净，因此总数按修复后的口径给。
        int totalProblems = submissionMapper.countAllProblems();
        return new CounterAuditVO(rows, rows.size(), totalProblems, apply);
    }


    private static long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }
}
