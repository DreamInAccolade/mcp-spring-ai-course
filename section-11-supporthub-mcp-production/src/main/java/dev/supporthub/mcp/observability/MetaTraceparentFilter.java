package dev.supporthub.mcp.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * MCP carries the W3C trace context inside the message, in
 * params._meta.traceparent. Spring's tracing reads the HTTP header
 * of the same name. This filter copies one to the other, so the
 * server's spans join the caller's trace.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class MetaTraceparentFilter extends OncePerRequestFilter {

    static final String TRACEPARENT = "traceparent";

    private final JsonMapper json;

    private final int maxBody;

    MetaTraceparentFilter(JsonMapper json,
            @Value("${spring.ai.mcp.server.modern.max-request-size:16MB}")
            DataSize maxBody) {
        this.json = json;
        this.maxBody = Math.toIntExact(maxBody.toBytes());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod())
                || !"/mcp".equals(request.getRequestURI())
                || request.getHeader(TRACEPARENT) != null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // This filter runs before authentication: never buffer more
        // than the transport would accept anyway. It bounds memory,
        // not time: slow senders are the job of the proxy in front.
        if (request.getContentLengthLong() > maxBody) {
            response.setStatus(413);
            return;
        }
        byte[] body = request.getInputStream().readNBytes(maxBody + 1);
        if (body.length > maxBody) {
            response.setStatus(413);
            return;
        }
        chain.doFilter(new Replay(request, body, traceparentIn(body)),
                response);
    }

    private String traceparentIn(byte[] body) {
        try {
            JsonNode value = json.readTree(body)
                    .path("params").path("_meta").path(TRACEPARENT);
            return value.isString() ? value.stringValue() : null;
        }
        catch (RuntimeException e) {
            return null; // not JSON: the MCP transport will say so
        }
    }

    /** The same request, readable again, with one more header. */
    static class Replay extends HttpServletRequestWrapper {

        private final byte[] body;
        private final String traceparent;

        Replay(HttpServletRequest request, byte[] body,
                String traceparent) {
            super(request);
            this.body = body;
            this.traceparent = traceparent;
        }

        @Override
        public String getHeader(String name) {
            return isTraceparent(name) ? traceparent
                    : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return isTraceparent(name)
                    ? Collections.enumeration(List.of(traceparent))
                    : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(
                    Collections.list(super.getHeaderNames()));
            if (traceparent != null) {
                names.add(TRACEPARENT);
            }
            return Collections.enumeration(names);
        }

        private boolean isTraceparent(String name) {
            return traceparent != null
                    && TRACEPARENT.equalsIgnoreCase(name);
        }

        @Override
        public ServletInputStream getInputStream() {
            var in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(
                    getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
