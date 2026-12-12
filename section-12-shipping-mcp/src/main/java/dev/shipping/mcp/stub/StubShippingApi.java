package dev.shipping.mcp.stub;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * A stand-in for "the REST API your company already has", so the
 * lecture runs on one machine. Profile "stub" only. In real life
 * this is another system, and you don't touch its code.
 */
@Profile("stub")
@RestController
@RequestMapping("/api/v1/shipments")
class StubShippingApi {

    private final Map<String, Map<String, Object>> shipments =
            new LinkedHashMap<>();

    StubShippingApi() {
        add("SH-1001", "Acme Robotics", "IN_TRANSIT", "Lyon hub", 3);
        add("SH-1002", "Acme Robotics", "DELIVERED", "Customer", -2);
        add("SH-1003", "Pixel Garden", "DELAYED", "Rotterdam port", 6);
    }

    private void add(String id, String customer, String state,
            String location, int etaInDays) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("id", id);
        s.put("customerName", customer);
        s.put("state", state);
        s.put("lastScanLocation", location);
        s.put("eta", LocalDate.now().plusDays(etaInDays).toString());
        s.put("carrierCode", "DHL-EU");
        s.put("internalRouteId", "R-" + id.hashCode());
        s.put("weightKg", 12.5);
        shipments.put(id, s);
    }

    @GetMapping("/{id}")
    ResponseEntity<Map<String, Object>> one(@PathVariable String id) {
        return ResponseEntity.ofNullable(shipments.get(id));
    }

    @GetMapping
    List<Map<String, Object>> search(@RequestParam String customer,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "50") int size) {
        return shipments.values().stream()
                .filter(s -> s.get("customerName").equals(customer))
                .filter(s -> state == null || s.get("state").equals(state))
                .limit(size).toList();
    }

    @PostMapping("/{id}/reschedule")
    ResponseEntity<Map<String, Object>> reschedule(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        Map<String, Object> s = shipments.get(id);
        if (s == null) {
            return ResponseEntity.notFound().build();
        }
        if ("DELIVERED".equals(s.get("state"))) {
            return ResponseEntity.status(409).build();
        }
        s.put("eta", body.get("newDate"));
        return ResponseEntity.ok(s);
    }
}
