package dev.shipping.mcp;

import java.time.LocalDate;

/** What the model sees: a short, flat view of a shipment. */
public record Shipment(String trackingNumber, String customer,
        String status, String lastLocation, LocalDate expectedDelivery) {
}
