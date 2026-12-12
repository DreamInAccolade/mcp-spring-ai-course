package dev.supporthub.mcp.incident;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@ConditionalOnProperty(name = "spring.ai.mcp.server.protocol",
        havingValue = "MODERN")
@RestController
@RequestMapping("/admin/incident")
public class IncidentController {

    private final IncidentMode incident;

    public IncidentController(IncidentMode incident) {
        this.incident = incident;
    }

    @PostMapping
    public ResponseEntity<Void> start() {
        incident.start();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> stop() {
        incident.stop();
        return ResponseEntity.noContent().build();
    }
}
