package dev.supporthub.mcp.sla;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlaExtensionRepository
        extends JpaRepository<SlaExtension, Long> {

    List<SlaExtension> findByTicketIdIn(List<Long> ticketIds);
}
