package dev.supporthub.mcp.sla;

import java.time.Duration;
import java.time.Instant;

/**
 * The SLA rules, with no database and no clock inside, so a plain
 * unit test can check every case.
 */
final class SlaCalculator {

    /** A ticket is "at risk" when less than a quarter of its time is left. */
    static final double AT_RISK_SHARE = 0.25;

    private SlaCalculator() { }

    static Instant dueAt(Instant createdAt, int targetHours,
                         int extraHours) {
        return createdAt.plus(Duration.ofHours(targetHours + extraHours));
    }

    /**
     * @param finishedAt when the ticket was resolved or closed,
     *                   or null while people still work on it
     */
    static SlaState state(Instant createdAt, Instant dueAt,
                          Instant finishedAt, Instant now) {
        if (finishedAt != null) {
            return finishedAt.isAfter(dueAt)
                    ? SlaState.BREACHED : SlaState.MET;
        }
        if (!now.isBefore(dueAt)) {
            return SlaState.BREACHED;
        }
        long total = Duration.between(createdAt, dueAt).toMinutes();
        long left = Duration.between(now, dueAt).toMinutes();
        return left < total * AT_RISK_SHARE
                ? SlaState.AT_RISK : SlaState.ON_TRACK;
    }
}
