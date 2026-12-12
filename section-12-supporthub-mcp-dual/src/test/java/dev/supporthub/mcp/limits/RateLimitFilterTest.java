package dev.supporthub.mcp.limits;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Lecture 11.8: the sixth call in the same minute gets a 429. */
class RateLimitFilterTest {

    RateLimitFilter filter = new RateLimitFilter(5);

    MockHttpServletResponse call(String uri, String ip) throws Exception {
        var request = new MockHttpServletRequest("POST", uri);
        request.setRemoteAddr(ip);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void overTheLimitIsRejectedWithRetryAfter() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(call("/mcp", "10.0.0.1").getStatus()).isEqualTo(200);
        }
        var rejected = call("/mcp", "10.0.0.1");
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(rejected.getHeader("Retry-After")))
                .isBetween(1, 60);
    }

    @Test
    void eachCallerHasItsOwnCounter() throws Exception {
        for (int i = 0; i < 6; i++) {
            call("/mcp", "10.0.0.2");
        }
        assertThat(call("/mcp", "10.0.0.3").getStatus()).isEqualTo(200);
    }

    @Test
    void otherPathsAreNotCounted() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertThat(call("/admin/incident", "10.0.0.4").getStatus())
                    .isEqualTo(200);
        }
    }
}
