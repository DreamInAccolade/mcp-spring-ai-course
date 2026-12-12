package dev.shipping.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.shipping.mcp.ShippingApi.ShippingException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** The REST API is mocked: we test our mapping and our messages. */
class ShippingApiTest {

    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer rest = MockRestServiceServer.bindTo(builder).build();
    ShippingApi api = new ShippingApi(builder, "http://shipping.test", "");

    @Test
    void mapsTheApiJsonToAShortView() {
        rest.expect(requestTo("http://shipping.test/api/v1/shipments/SH-1"))
                .andRespond(withSuccess("""
                        {"id":"SH-1","customerName":"Acme","state":"DELAYED",
                         "lastScanLocation":"Lyon hub","eta":"2027-01-15",
                         "carrierCode":"DHL-EU","internalRouteId":"R-9",
                         "weightKg":12.5}""", MediaType.APPLICATION_JSON));

        assertThat(api.find("SH-1")).isEqualTo(new Shipment("SH-1", "Acme",
                "DELAYED", "Lyon hub", java.time.LocalDate.of(2027, 1, 15)));
    }

    @Test
    void notFoundBecomesAMessageForTheModel() {
        rest.expect(requestTo("http://shipping.test/api/v1/shipments/NOPE"))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> api.find("NOPE"))
                .isInstanceOf(ShippingException.class)
                .hasMessage("No shipment with tracking number NOPE.");
    }

    @Test
    void serverErrorsDoNotLeakDetails() {
        rest.expect(requestTo("http://shipping.test/api/v1/shipments/SH-1"))
                .andRespond(withServerError().body("NullPointerException at"
                        + " com.acme.internal.RoutePlanner"));

        assertThatThrownBy(() -> api.find("SH-1"))
                .isInstanceOf(ShippingException.class)
                .hasMessage("The shipping system returned an error."
                        + " Try again later.");
    }
}
