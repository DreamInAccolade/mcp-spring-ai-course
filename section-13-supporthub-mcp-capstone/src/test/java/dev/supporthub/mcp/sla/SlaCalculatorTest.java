package dev.supporthub.mcp.sla;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Plain JUnit: no Spring, no database, runs in milliseconds. */
class SlaCalculatorTest {

    static final Instant CREATED = Instant.parse("2026-12-01T08:00:00Z");
    static final Instant DUE = SlaCalculator.dueAt(CREATED, 8, 0);

    @Test
    void dueDateAddsTargetAndExtension() {
        assertThat(DUE).isEqualTo("2026-12-01T16:00:00Z");
        assertThat(SlaCalculator.dueAt(CREATED, 8, 4))
                .isEqualTo("2026-12-01T20:00:00Z");
    }

    @Test
    void plentyOfTimeIsOnTrack() {
        assertThat(stateAfter(Duration.ofHours(1)))
                .isEqualTo(SlaState.ON_TRACK);
    }

    @Test
    void exactlyAQuarterLeftIsStillOnTrack() {
        assertThat(stateAfter(Duration.ofHours(6)))
                .isEqualTo(SlaState.ON_TRACK);
    }

    @Test
    void lessThanAQuarterLeftIsAtRisk() {
        assertThat(stateAfter(Duration.ofHours(6).plusMinutes(1)))
                .isEqualTo(SlaState.AT_RISK);
    }

    @Test
    void theDeadlineItselfIsBreached() {
        assertThat(stateAfter(Duration.ofHours(8)))
                .isEqualTo(SlaState.BREACHED);
    }

    @Test
    void finishedInTimeIsMetForever() {
        Instant finished = CREATED.plus(Duration.ofHours(7));
        Instant muchLater = CREATED.plus(Duration.ofDays(30));
        assertThat(SlaCalculator.state(CREATED, DUE, finished, muchLater))
                .isEqualTo(SlaState.MET);
    }

    @Test
    void finishedLateStaysBreached() {
        Instant finished = CREATED.plus(Duration.ofHours(9));
        assertThat(SlaCalculator.state(CREATED, DUE, finished, finished))
                .isEqualTo(SlaState.BREACHED);
    }

    static SlaState stateAfter(Duration age) {
        return SlaCalculator.state(CREATED, DUE, null, CREATED.plus(age));
    }
}
