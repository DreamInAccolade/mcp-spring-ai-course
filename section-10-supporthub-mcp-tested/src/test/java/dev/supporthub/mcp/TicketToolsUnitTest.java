package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.TicketNotFoundException;
import dev.supporthub.mcp.ticket.TicketService;
import dev.supporthub.mcp.tools.TicketTools;
import java.util.List;
import org.junit.jupiter.api.Test;

/** No Spring, no MCP, no database: a tool is just a method. */
class TicketToolsUnitTest {

    TicketService service = mock(TicketService.class);
    TicketTools tools = new TicketTools(service);

    @Test
    void searchUsesTenAsDefaultLimit() {
        when(service.search(Status.OPEN, null, null, 10))
                .thenReturn(List.of());

        assertThat(tools.searchTickets(Status.OPEN, null, null, null))
                .isEmpty();

        verify(service).search(Status.OPEN, null, null, 10);
    }

    @Test
    void searchPassesFiltersThrough() {
        tools.searchTickets(Status.OPEN, Priority.HIGH, "login", 5);

        verify(service).search(Status.OPEN, Priority.HIGH, "login", 5);
    }

    @Test
    void unknownTicketErrorReachesTheCaller() {
        when(service.get(9999))
                .thenThrow(new TicketNotFoundException(9999));

        assertThatThrownBy(() -> tools.getTicket(9999))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining("9999");
    }
}
