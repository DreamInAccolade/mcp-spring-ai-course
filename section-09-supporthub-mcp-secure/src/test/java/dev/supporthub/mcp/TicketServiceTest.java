package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.supporthub.mcp.ticket.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfig.class)
class TicketServiceTest {

    @Autowired
    TicketService service;

    @Test
    void seedDataIsLoaded() {
        var open = service.search(Status.OPEN, null, null, 10);
        assertThat(open).hasSize(4);
        assertThat(open).extracting(TicketSummary::priority)
                .containsExactly(Priority.URGENT, Priority.HIGH,
                        Priority.LOW, Priority.LOW);
    }

    @Test
    void searchMatchesCustomerName() {
        var acme = service.search(null, null, "acme", 10);
        assertThat(acme).extracting(TicketSummary::customer)
                .containsOnly("Acme Robotics");
    }

    @Test
    void createAssignAndComment() {
        var created = service.create(new NewTicket("Pixel Garden",
                "Login loop", "Login page keeps reloading.",
                Priority.HIGH));
        var assigned = service.assign(created.id(), "sam");
        assertThat(assigned.status()).isEqualTo(Status.IN_PROGRESS);

        var commented = service.addComment(created.id(), "sam",
                "Looking into it.");
        assertThat(commented.comments()).hasSize(1);
    }

    @Test
    void unknownTicketThrows() {
        assertThatThrownBy(() -> service.get(9999))
                .isInstanceOf(TicketNotFoundException.class);
    }
}
