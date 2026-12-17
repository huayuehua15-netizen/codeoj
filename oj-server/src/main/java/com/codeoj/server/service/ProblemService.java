package com.codeoj.server.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codeoj.common.entity.Problem;
import com.codeoj.server.dto.ProblemFormDTO;
import com.codeoj.server.vo.ProblemListItemVO;
import com.codeoj.server.vo.ProblemOverviewVO;

/**
 * 题目服务（论文表 3-3 题目管理：增删改查、上下架、限制配置）。
 */
public interface ProblemService {

    ProblemOverviewVO overview();

    /**
     * 分页列表（关键词/难度/标签/我的进度筛选，仅上架题目对普通用户可见；不含题面大字段）
     *
     * @param progress ac / attempted / todo（见 API.md v1.12）；null 或空表示不按进度筛选
     * @param userId   当前登录用户；匿名或 progress 为空时不生效
     */
    Page<ProblemListItemVO> page(String keyword, Integer difficulty, String tag, String progress,
                                 Long userId, long page, long size, boolean isAdmin);

    /** 题面、样例与限制 */
    Problem getById(Long id);

    /** 题目不存在/未上架则抛 40002（论文 5.3） */
    Problem getEnabled(Long id);

    Long create(ProblemFormDTO form);

    void update(Long id, ProblemFormDTO form);

    void delete(Long id);
}
