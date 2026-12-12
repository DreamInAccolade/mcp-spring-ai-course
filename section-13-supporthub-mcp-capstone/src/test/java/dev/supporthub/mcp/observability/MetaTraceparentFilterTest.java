package dev.supporthub.mcp.observability;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.unit.DataSize;
import tools.jackson.databind.json.JsonMapper;

/** Lecture 11.3: _meta.traceparent becomes the traceparent header. */
class MetaTraceparentFilterTest {

    static final String TP =
            "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01";

    MetaTraceparentFilter filter =
            new MetaTraceparentFilter(JsonMapper.builder().build(),
                    DataSize.ofKilobytes(1));

    HttpServletRequest pass(MockHttpServletRequest request)
            throws Exception {
        var chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return (HttpServletRequest) chain.getRequest();
    }

    MockHttpServletRequest post(String body) {
        var request = new MockHttpServletRequest("POST", "/mcp");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }

    @Test
    void metaTraceparentIsCopiedAndBodyStaysReadable() throws Exception {
        String body = """
                {"jsonrpc":"2.0","id":1,"method":"tools/call",
                 "params":{"name":"get_ticket",
                 "_meta":{"traceparent":"%s"}}}""".formatted(TP);
        var seen = pass(post(body));
        assertThat(seen.getHeader("traceparent")).isEqualTo(TP);
        assertThat(new String(seen.getInputStream().readAllBytes(),
                StandardCharsets.UTF_8)).isEqualTo(body);
    }

    @Test
    void anExistingHeaderWins() throws Exception {
        var request = post("{\"params\":{\"_meta\":{\"traceparent\":\"x\"}}}");
        request.addHeader("traceparent", TP);
        assertThat(pass(request).getHeader("traceparent")).isEqualTo(TP);
    }

    @Test
    void noMetaMeansNoHeader() throws Exception {
        var seen = pass(post("{\"jsonrpc\":\"2.0\",\"params\":{}}"));
        assertThat(seen.getHeader("traceparent")).isNull();
    }

    @Test
    void brokenJsonIsLeftToTheTransport() throws Exception {
        var seen = pass(post("not json"));
        assertThat(seen.getHeader("traceparent")).isNull();
    }

    @Test
    void oversizedBodyIsRejectedBeforeItIsBuffered() throws Exception {
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(post("x".repeat(2000)), response, chain);
        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(chain.getRequest()).isNull();
    }
}
