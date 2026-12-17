package com.codeoj.server.controller;

import com.codeoj.common.result.R;
import com.codeoj.server.service.CounterAuditService;
import com.codeoj.server.service.QueueMonitorService;
import com.codeoj.server.vo.CounterAuditVO;
import com.codeoj.server.vo.QueueStatusVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运维监控接口（论文表 4-7：GET /api/admin/queue 判题队列状态，管理员）。
 *
 * <p>全部路径走 {@code /api/admin/**}，由 SecurityConfig 统一加 ADMIN 角色守卫。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final QueueMonitorService queueMonitorService;
    private final CounterAuditService counterAuditService;

    public AdminController(QueueMonitorService queueMonitorService,
                           CounterAuditService counterAuditService) {
        this.queueMonitorService = queueMonitorService;
        this.counterAuditService = counterAuditService;
    }

    @GetMapping("/queue")
    public R<QueueStatusVO> queue() {
        return R.ok(queueMonitorService.status());
    }

    /**
     * 题目冗余计数对账（GET = 只检查，POST = 检查并修正）。
     *
     * <p>用两个方法而不是一个带参的 POST：检查是纯读、可被反复调用，
     * 修正会写库。分成不同动词后，前端/运维脚本按 HTTP 语义就能区分副作用，
     * 也不会出现"以为只是查一下，结果改了库"。
     */
    @GetMapping("/counter-audit")
    public R<CounterAuditVO> checkCounters() {
        return R.ok(counterAuditService.audit(false));
    }

    @PostMapping("/counter-audit")
    public R<CounterAuditVO> repairCounters(
            @RequestParam(name = "apply", defaultValue = "true") boolean apply) {
        return R.ok(counterAuditService.audit(apply));
    }
}
