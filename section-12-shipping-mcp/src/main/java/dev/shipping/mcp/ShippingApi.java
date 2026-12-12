package dev.shipping.mcp;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * The only class that knows the REST API: paths, JSON field names,
 * status codes. Everything it throws carries a message written
 * for the model.
 */
public class ShippingApi {

    /** The REST API's own JSON: more fields than a model needs. */
    record ApiShipment(String id, String customerName, String state,
            String lastScanLocation, LocalDate eta, String carrierCode,
            String internalRouteId, Double weightKg) {

        Shipment toShipment() {
            return new Shipment(id, customerName, state,
                    lastScanLocation, eta);
        }
    }

    private final RestClient http;

    public ShippingApi(RestClient.Builder builder, String baseUrl,
            String key) {
        if (!key.isBlank()) {
            builder = builder.defaultHeader("X-Api-Key", key);
        }
        this.http = builder.baseUrl(baseUrl).build();
    }

    public Shipment find(String trackingNumber) {
        return call(trackingNumber, () -> http.get()
                .uri("/api/v1/shipments/{id}", trackingNumber)
                .retrieve().body(ApiShipment.class)).toShipment();
    }

    public List<Shipment> search(String customer, String status,
            int limit) {
        List<ApiShipment> found = call(null, () -> http.get()
                .uri(uri -> uri.path("/api/v1/shipments")
                        .queryParam("customer", customer)
                        .queryParamIfPresent("state",
                                java.util.Optional.ofNullable(status))
                        .queryParam("size", limit).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() { }));
        return found.stream().map(ApiShipment::toShipment).toList();
    }

    public Shipment reschedule(String trackingNumber, LocalDate date) {
        return call(trackingNumber, () -> http.post()
                .uri("/api/v1/shipments/{id}/reschedule", trackingNumber)
                .body(Map.of("newDate", date.toString()))
                .retrieve().body(ApiShipment.class)).toShipment();
    }

    private <T> T call(String trackingNumber,
            java.util.function.Supplier<T> request) {
        try {
            return request.get();
        }
        catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ShippingException("No shipment with tracking"
                        + " number " + trackingNumber + ".");
            }
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ShippingException("This shipment can't be"
                        + " rescheduled: it is already delivered.");
            }
            throw new ShippingException("The shipping system returned"
                    + " an error. Try again later.");
        }
        catch (ResourceAccessException e) {
            throw new ShippingException("The shipping system is not"
                    + " answering. Try again in a minute.");
        }
    }

    public static class ShippingException extends RuntimeException {
        public ShippingException(String message) {
            super(message);
        }
    }
}
