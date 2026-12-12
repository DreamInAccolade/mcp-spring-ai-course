package dev.supporthub.mcp.sla;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SlaPolicyRepository
        extends JpaRepository<SlaPolicy, Long> {
}
