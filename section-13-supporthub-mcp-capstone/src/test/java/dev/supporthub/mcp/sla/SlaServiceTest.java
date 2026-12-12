package dev.supporthub.mcp.sla;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import dev.supporthub.mcp.TestcontainersConfig;
import dev.supporthub.mcp.ticket.NewTicket;
import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.TicketService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Real database, but the test decides what time it is. */
@SpringBootTest
@Import(TestcontainersConfig.class)
class SlaServiceTest {

    @Autowired SlaService sla;
    @Autowired TicketService tickets;
    @MockitoBean Clock clock;

    @Test
    void stateFollowsTheClock() {
        // Nova Logistics is on the PRO plan: URGENT means 4 hours.
        long id = newTicket("Nova Logistics", Priority.URGENT);

        timeIs(hoursFromNow(1));
        var early = sla.status(id);
        assertThat(early.targetHours()).isEqualTo(4);
        assertThat(early.state()).isEqualTo(SlaState.ON_TRACK);

        timeIs(hoursFromNow(3).plus(Duration.ofMinutes(30)));
        assertThat(sla.status(id).state()).isEqualTo(SlaState.AT_RISK);

        timeIs(hoursFromNow(5));
        var late = sla.status(id);
        assertThat(late.state()).isEqualTo(SlaState.BREACHED);
        assertThat(late.minutesLeft()).isNegative();
    }

    @Test
    void anExtensionMovesTheDeadline() {
        long id = newTicket("Nova Logistics", Priority.URGENT);
        timeIs(hoursFromNow(5));

        var extended = sla.extend(id, 2, "Customer is away until noon");

        assertThat(extended.extraHours()).isEqualTo(2);
        assertThat(extended.state()).isEqualTo(SlaState.AT_RISK);
        assertThat(sla.status(id).dueAt()).isEqualTo(extended.dueAt());
    }

    @Test
    void atRiskListHasTheLateTicketsOnly() {
        long late = newTicket("Acme Robotics", Priority.URGENT);
        long fine = newTicket("Blue Harbor Cafe", Priority.LOW);
        timeIs(hoursFromNow(3));

        var list = sla.atRisk(50);

        assertThat(list).extracting(SlaStatus::ticketId)
                .contains(late).doesNotContain(fine);
        assertThat(list).extracting(SlaStatus::dueAt).isSorted();
        assertThat(list).extracting(SlaStatus::state)
                .containsOnly(SlaState.AT_RISK, SlaState.BREACHED);
    }

    @Test
    void aClosedTicketCannotBeExtended() {
        long id = newTicket("Pixel Garden", Priority.HIGH);
        timeIs(hoursFromNow(1));
        tickets.close(id);

        assertThat(sla.status(id).state()).isEqualTo(SlaState.MET);
        assertThatThrownBy(() -> sla.extend(id, 2, "More time"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("clock has stopped");
    }

    @Test
    void badInputGetsAClearMessage() {
        long id = newTicket("Pixel Garden", Priority.HIGH);
        timeIs(hoursFromNow(1));

        assertThatThrownBy(() -> sla.extend(id, 500, "More time"))
                .hasMessageContaining("between 1 and 72");
        assertThatThrownBy(() -> sla.extend(id, 2, "  "))
                .hasMessageContaining("reason is required");
        assertThatThrownBy(() -> sla.extend(id, 2, "x".repeat(301)))
                .hasMessageContaining("too long");
    }

    long newTicket(String customer, Priority priority) {
        return tickets.create(new NewTicket(customer, "SLA test",
                "Created by SlaServiceTest.", priority)).id();
    }

    void timeIs(Instant instant) {
        when(clock.instant()).thenReturn(instant);
    }

    static Instant hoursFromNow(int hours) {
        return Instant.now().plus(Duration.ofHours(hours));
    }
}
