package dev.supporthub.mcp.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Writes one line per tool call: who, which tool, outcome, time. */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class ToolAuditAspect {

    private static final Logger audit =
            LoggerFactory.getLogger("AUDIT");

    @Around("@annotation("
            + "org.springframework.ai.mcp.annotation.McpTool)")
    Object record(ProceedingJoinPoint call) throws Throwable {
        var method = ((MethodSignature) call.getSignature())
                .getMethod();
        String tool = method.getAnnotation(McpTool.class).name();
        long start = System.nanoTime();
        String outcome = "ok";
        try {
            return call.proceed();
        }
        catch (AccessDeniedException e) {
            outcome = "denied";
            throw e;
        }
        catch (Throwable e) {
            outcome = "error:" + e.getClass().getSimpleName();
            throw e;
        }
        finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            audit.info("tool={} caller={} outcome={} ms={}",
                    tool, caller(), outcome, ms);
        }
    }

    private static String caller() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "anonymous" : auth.getName();
    }
}
