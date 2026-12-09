package dev.supporthub.mcp.resources;

import dev.supporthub.mcp.ticket.TicketService;
import dev.supporthub.mcp.ticket.TicketSummary;
import io.modelcontextprotocol.spec.McpSchema.BlobResourceContents;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceResult;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

@Component
public class ReportResources {

    private final TicketService tickets;

    public ReportResources(TicketService tickets) {
        this.tickets = tickets;
    }

    @McpResource(uri = "reports://weekly.csv", name = "weekly-report",
            description = "Tickets created in the last 7 days, as CSV",
            mimeType = "text/csv")
    public String weeklyCsv() {
        Instant since = Instant.now().minus(Duration.ofDays(7));
        List<TicketSummary> rows = tickets.createdSince(since);
        StringBuilder csv = new StringBuilder(
                "id,customer,subject,status,priority,assignee\n");
        for (TicketSummary t : rows) {
            csv.append(t.id()).append(',')
               .append(quote(t.customer())).append(',')
               .append(quote(t.subject())).append(',')
               .append(t.status()).append(',')
               .append(t.priority()).append(',')
               .append(t.assignee() == null ? "" : t.assignee())
               .append('\n');
        }
        return csv.toString();
    }

    @McpResource(uri = "reports://weekly.csv.gz",
            name = "weekly-report-gzip",
            description = "The weekly CSV, gzip-compressed (binary)",
            mimeType = "application/gzip")
    public ReadResourceResult weeklyCsvGzip() {
        byte[] gz = gzip(weeklyCsv().getBytes(StandardCharsets.UTF_8));
        String base64 = Base64.getEncoder().encodeToString(gz);
        return new ReadResourceResult(List.of(new BlobResourceContents(
                "reports://weekly.csv.gz", "application/gzip", base64)));
    }

    private static String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static byte[] gzip(byte[] data) {
        var out = new ByteArrayOutputStream();
        try (var gz = new GZIPOutputStream(out)) {
            gz.write(data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
