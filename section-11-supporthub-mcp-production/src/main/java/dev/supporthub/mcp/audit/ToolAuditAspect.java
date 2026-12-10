package dev.supporthub.mcp.audit;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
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

/**
 * One place that sees every tool call. It writes the audit line
 * (section 9) and records an observation: a timer and a trace span
 * named mcp.tool.call, tagged with the tool and the outcome.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class ToolAuditAspect {

    private static final Logger audit =
            LoggerFactory.getLogger("AUDIT");

    private final ObservationRegistry observations;

    ToolAuditAspect(ObservationRegistry observations) {
        this.observations = observations;
    }

    @Around("@annotation("
            + "org.springframework.ai.mcp.annotation.McpTool)")
    Object record(ProceedingJoinPoint call) throws Throwable {
        var method = ((MethodSignature) call.getSignature())
                .getMethod();
        String tool = method.getAnnotation(McpTool.class).name();
        Observation observation = Observation
                .createNotStarted("mcp.tool.call", observations)
                .lowCardinalityKeyValue("tool", tool)
                .start();
        long start = System.nanoTime();
        String outcome = "ok";
        try (Observation.Scope scope = observation.openScope()) {
            return call.proceed();
        }
        catch (AccessDeniedException e) {
            outcome = "denied";
            throw e;
        }
        catch (Throwable e) {
            outcome = "error";
            observation.error(e);
            throw e;
        }
        finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            Throwable error = observation.getContext().getError();
            audit.info("tool={} caller={} outcome={} ms={}",
                    tool, caller(), error == null ? outcome
                            : outcome + ":" + error.getClass().getSimpleName(),
                    ms);
            observation.lowCardinalityKeyValue("outcome", outcome);
            observation.stop();
        }
    }

    private static String caller() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "anonymous" : auth.getName();
    }
}
