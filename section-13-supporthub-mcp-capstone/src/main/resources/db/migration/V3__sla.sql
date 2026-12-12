-- Capstone (Section 13): how fast a ticket must be resolved,
-- by customer plan and ticket priority.
CREATE TABLE sla_policy (
    id            BIGSERIAL PRIMARY KEY,
    plan          VARCHAR(20) NOT NULL,
    priority      VARCHAR(20) NOT NULL,
    resolve_hours INT         NOT NULL CHECK (resolve_hours > 0),
    UNIQUE (plan, priority)
);

INSERT INTO sla_policy (plan, priority, resolve_hours) VALUES
  ('ENTERPRISE', 'URGENT', 2),  ('ENTERPRISE', 'HIGH', 8),
  ('ENTERPRISE', 'MEDIUM', 24), ('ENTERPRISE', 'LOW', 72),
  ('PRO',        'URGENT', 4),  ('PRO',        'HIGH', 24),
  ('PRO',        'MEDIUM', 48), ('PRO',        'LOW', 120),
  ('FREE',       'URGENT', 24), ('FREE',       'HIGH', 72),
  ('FREE',       'MEDIUM', 120), ('FREE',      'LOW', 240);

-- Extra time granted on one ticket. Rows are only added, never
-- changed, so the table is also the history of who gave what.
CREATE TABLE sla_extension (
    id         BIGSERIAL PRIMARY KEY,
    ticket_id  BIGINT       NOT NULL REFERENCES ticket(id),
    hours      INT          NOT NULL CHECK (hours > 0),
    reason     VARCHAR(300) NOT NULL,
    granted_by VARCHAR(80)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_sla_extension_ticket ON sla_extension(ticket_id);

-- Demo data: make two seed tickets old enough to be interesting.
-- Ticket 1 (ENTERPRISE, HIGH, 8 hours) is 7 hours old: at risk.
-- Ticket 4 (PRO, URGENT, 4 hours) is 6 hours old: breached.
UPDATE ticket SET created_at = now() - interval '7 hours' WHERE id = 1;
UPDATE ticket SET created_at = now() - interval '6 hours' WHERE id = 4;
