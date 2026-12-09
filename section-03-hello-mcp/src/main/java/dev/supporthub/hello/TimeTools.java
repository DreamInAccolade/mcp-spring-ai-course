package dev.supporthub.hello;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TimeTools {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern(
                    "EEEE d MMMM yyyy, HH:mm", Locale.ENGLISH);

    @McpTool(name = "time_in_city",
             description = """
                 Current local date and time for an IANA time zone,
                 for example Europe/Paris or America/New_York""",
             annotations = @McpTool.McpAnnotations(
                     readOnlyHint = true, destructiveHint = false))
    public String timeInCity(
            @McpToolParam(description = "IANA time zone id")
            String zone) {
        // ZoneId.of throws for an unknown zone: the model sees an error
        return ZonedDateTime.now(ZoneId.of(zone)).format(FORMAT);
    }
}
