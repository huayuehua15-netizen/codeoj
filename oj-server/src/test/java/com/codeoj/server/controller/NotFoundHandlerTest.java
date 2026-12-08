package com.codeoj.server.controller;

import com.codeoj.common.result.R;
import com.codeoj.common.result.ResultCode;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 未匹配的接口路径必须返回 40400，不能退化成 50000（review 2026-12-08）。
 *
 * <p>背景：Spring Boot 3.2 起，没有命中任何 @RequestMapping 的请求会落到静态资源处理器并抛
 * {@link NoResourceFoundException}。它原先被兜底成 50000「系统繁忙」，导致用旧路径做健康检查时
 * 满屏"服务故障"，实际只是路径写错——把客户端错误伪装成服务端故障，排查成本很高。
 */
class NotFoundHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void missingResourceReturns40400() {
        R<Void> r = handler.handleNoResource(
                new NoResourceFoundException(org.springframework.http.HttpMethod.GET, "api/problem/list"));
        assertEquals(ResultCode.NOT_FOUND.getCode(), r.getCode());
    }

    @Test
    void missingHandlerReturns40400() {
        R<Void> r = handler.handleNoHandler(
                new NoHandlerFoundException("GET", "/api/leaderboard/ac", null));
        assertEquals(ResultCode.NOT_FOUND.getCode(), r.getCode());
    }

    /** 兜底处理器仍须保留 50000，避免真实故障被误判成 404 */
    @Test
    void genuineFailureStillReportsSystemError() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/api/problems");
        R<Void> r = handler.handleOther(new IllegalStateException("boom"), request);
        assertEquals(ResultCode.SYSTEM_ERROR.getCode(), r.getCode());
    }
}
