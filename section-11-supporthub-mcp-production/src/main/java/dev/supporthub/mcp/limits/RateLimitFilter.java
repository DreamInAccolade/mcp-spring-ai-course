package dev.supporthub.mcp.limits;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * At most N MCP requests per caller per minute. One counter per
 * caller, in memory: fine for one instance. With several instances,
 * put the limit in the gateway in front, or in a shared store.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10) // after Spring Security
class RateLimitFilter extends OncePerRequestFilter {

    private record Window(long minute, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;
    private final Clock clock = Clock.systemUTC();

    RateLimitFilter(
            @Value("${supporthub.rate-limit.per-minute:120}") int limit) {
        this.limit = limit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/mcp".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = clock.millis();
        long minute = now / 60_000;
        Window window = windows.merge(caller(request),
                new Window(minute, 1),
                (old, fresh) -> old.minute() == minute
                        ? new Window(minute, old.count() + 1) : fresh);

        if (window.count() > limit) {
            long retryAfter = 60 - (now / 1000) % 60;
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType("text/plain");
            response.getWriter().write("Rate limit exceeded");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String caller(HttpServletRequest request) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        boolean known = auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getName());
        return known ? auth.getName() : "ip:" + request.getRemoteAddr();
    }
}
