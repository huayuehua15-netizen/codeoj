package com.codeoj.server.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 题目冗余计数对账结果（管理端运维：论文 4.4 冗余统计的一致性保障）。
 *
 * <p>{@code problem.submit_count} / {@code accepted_count} 是判题侧写回的冗余字段，
 * 用于列表页免去每次 COUNT 聚合。冗余的代价是一致性：判题消息重投或重判会让
 * 自增多加一次，且只增不减，不会自愈。本 VO 同时给出「漂移明细」与「修正结果」，
 * 让管理员先看再改，而不是一键盲修。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CounterAuditVO {

    /** 逐题漂移明细（仅含存值与实际聚合不一致的题目） */
    private List<DriftRow> rows;
    /** 存在漂移的题目数 */
    private int driftCount;
    /** 参与本次核对的题目总数（含未上架，便于判断核对范围） */
    private int totalProblems;
    /**
     * 本次是否真的写库（false = 只核对）。
     *
     * <p>前端据此区分"检查"与"修复"两次调用的语义，避免把只读结果
     * 误显示成"已修正 N 行"。
     */
    private boolean applied;

    /**
     * 单题漂移明细。
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DriftRow {
        private Long problemId;
        private String title;
        /** 冗余字段当前存值 */
        private long storedSubmit;
        private long storedAccepted;
        /** 从 submission 实际聚合出的值 */
        private long actualSubmit;
        private long actualAccepted;

        /** 提交数偏差（存值 - 实际），正数表示多算 */
        public long getSubmitDelta() {
            return storedSubmit - actualSubmit;
        }

        /** 通过数偏差（存值 - 实际），正数表示多算 */
        public long getAcceptedDelta() {
            return storedAccepted - actualAccepted;
        }
    }
}
