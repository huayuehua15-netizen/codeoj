package com.codeoj.server.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import com.codeoj.common.entity.Problem;
import com.codeoj.common.exception.BizException;
import com.codeoj.common.result.R;
import com.codeoj.common.result.ResultCode;
import com.codeoj.server.dto.ProblemFormDTO;
import com.codeoj.server.security.LoginUser;
import com.codeoj.server.service.ProblemService;
import com.codeoj.server.vo.ProblemListItemVO;
import com.codeoj.server.vo.ProblemOverviewVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 题目接口（论文表 4-7）：列表/详情公开；增删改需管理员。
 */
@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    private final ProblemService problemService;

    public ProblemController(ProblemService problemService) {
        this.problemService = problemService;
    }

    @GetMapping("/overview")
    public R<ProblemOverviewVO> overview() {
        return R.ok(problemService.overview());
    }

    /**
     * 分页列表（关键词/难度/标签/我的进度筛选；不返回题面大字段，见 API.md §2.1）。
     *
     * @param progress 我的进度筛选（API.md v1.12）：ac / attempted / todo，仅登录后生效；
     *                 未登录或传空视为不筛选。ac=通过过，attempted=做过但没通过，todo=完全没碰过。
     */
    @GetMapping
    public R<Page<ProblemListItemVO>> page(@RequestParam(name = "keyword", required = false) String keyword,
                                           @RequestParam(name = "difficulty", required = false) Integer difficulty,
                                           @RequestParam(name = "tag", required = false) String tag,
                                           @RequestParam(name = "progress", required = false) String progress,
                                           @RequestParam(name = "page", defaultValue = "1") long page,
                                           @RequestParam(name = "size", defaultValue = "10") long size,
                                           @AuthenticationPrincipal LoginUser user) {
        boolean admin = user != null && user.isAdmin();
        Long userId = user == null ? null : user.userId();
        return R.ok(problemService.page(keyword, difficulty, tag, progress, userId, page, size, admin));
    }

    /** 题面、样例与限制；已下架题目仅管理员可见（与列表过滤行为一致） */
    @GetMapping("/{id}")
    public R<Problem> detail(@PathVariable(name = "id") Long id,
                             @AuthenticationPrincipal LoginUser user) {
        Problem problem = problemService.getById(id);
        if (!Boolean.TRUE.equals(problem.getEnabled())
                && (user == null || !user.isAdmin())) {
            throw new BizException(ResultCode.PROBLEM_UNAVAILABLE);
        }
        // 判题测试用例绝不外泄（API.md §2.2 安全约定）：实体只含题面 samples，不含 test_case
        return R.ok(problem);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<Long> create(@Valid @RequestBody ProblemFormDTO form) {
        return R.ok(problemService.create(form));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> update(@PathVariable("id") Long id, @Valid @RequestBody ProblemFormDTO form) {
        problemService.update(id, form);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> delete(@PathVariable("id") Long id) {
        problemService.delete(id);
        return R.ok();
    }
}
