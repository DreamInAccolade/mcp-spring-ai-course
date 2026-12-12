package dev.shipping.mcp;

import java.time.LocalDate;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * Three tools for three user goals. Not one tool per endpoint:
 * the REST API has many more, and most are of no use to an agent.
 */
@Component
public class ShippingTools {

    private final ShippingApi api;

    public ShippingTools(ShippingApi api) {
        this.api = api;
    }

    @McpTool(name = "track_shipment",
            description = """
                    Where is a shipment now, and when will it arrive? \
                    Use when the user gives a tracking number.""",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public Shipment trackShipment(
            @McpToolParam(description = "Tracking number, e.g. SH-1001")
            String trackingNumber) {
        return api.find(trackingNumber);
    }

    @McpTool(name = "find_shipments",
            description = """
                    List a customer's shipments, newest first. \
                    Use when the user has no tracking number.""",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<Shipment> findShipments(
            @McpToolParam(description = "Customer name")
            String customer,
            @McpToolParam(required = false, description = """
                    IN_TRANSIT, DELIVERED or DELAYED. \
                    Leave out for all""")
            String status,
            @McpToolParam(required = false,
                    description = "Maximum results, default 5, at most 20")
            Integer limit) {
        return api.search(customer, status,
                Math.clamp(limit == null ? 5 : limit, 1, 20));
    }

    @McpTool(name = "reschedule_delivery",
            description = """
                    Move the delivery of a shipment to another day. \
                    Only for shipments that are not delivered yet.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public Shipment rescheduleDelivery(
            @McpToolParam(description = "Tracking number, e.g. SH-1001")
            String trackingNumber,
            @McpToolParam(description = "New date, ISO format: 2027-01-15")
            LocalDate newDate) {
        if (!newDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "The new date must be in the future.");
        }
        return api.reschedule(trackingNumber, newDate);
    }
}
