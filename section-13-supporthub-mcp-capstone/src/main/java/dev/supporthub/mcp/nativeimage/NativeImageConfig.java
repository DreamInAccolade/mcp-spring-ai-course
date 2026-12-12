package dev.supporthub.mcp.nativeimage;

import dev.supporthub.mcp.customer.CustomerView;
import dev.supporthub.mcp.sla.SlaStatus;
import dev.supporthub.mcp.ticket.NewTicket;
import dev.supporthub.mcp.ticket.TicketDetails;
import dev.supporthub.mcp.ticket.TicketSummary;
import dev.supporthub.mcp.tools.BulkTools;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Configuration;

/**
 * Only needed for the GraalVM native image (lecture 11.5).
 * Tools return these records and Jackson turns them into JSON by
 * reflection. A native image keeps reflection data only for the
 * types we list here.
 */
@Configuration(proxyBeanMethods = false)
@RegisterReflectionForBinding(
        classes = {
                TicketDetails.class, TicketDetails.Comment.class,
                TicketSummary.class, NewTicket.class,
                CustomerView.class, BulkTools.BulkResult.class,
                SlaStatus.class },
        // The signed requestState of close_ticket: found by testing
        // the native image, with MCP Java SDK 2.2.0.
        classNames = "io.modelcontextprotocol.modern.server"
                + ".HmacRequestStateCodec$Payload")
class NativeImageConfig {
}
