INSERT INTO customer (name, plan) VALUES
  ('Acme Robotics',    'ENTERPRISE'),
  ('Blue Harbor Cafe', 'FREE'),
  ('Nova Logistics',   'PRO'),
  ('Pixel Garden',     'PRO');

INSERT INTO ticket (customer_id, subject, description, status, priority,
                    assignee) VALUES
  (1, 'Cannot log in after password reset',
      'Users get an error page after resetting.', 'OPEN', 'HIGH', NULL),
  (1, 'Export to CSV is slow',
      'Monthly export takes more than ten minutes.', 'IN_PROGRESS',
      'MEDIUM', 'sam'),
  (2, 'How do I add a second location?',
      'We opened a new shop and need a second site.', 'OPEN', 'LOW', NULL),
  (3, 'Webhook calls fail with 401',
      'Our webhook endpoint returns 401 since Monday.', 'OPEN', 'URGENT',
      NULL),
  (3, 'Invoice shows wrong VAT rate',
      'The November invoice uses the old rate.', 'RESOLVED', 'MEDIUM',
      'lee'),
  (4, 'Dark mode request',
      'Please add a dark theme to the dashboard.', 'OPEN', 'LOW', NULL);

INSERT INTO ticket_comment (ticket_id, author, body) VALUES
  (2, 'sam', 'Reproduced. The export query has no index.'),
  (5, 'lee', 'Fixed in the billing settings. Invoice re-sent.');

INSERT INTO kb_article (slug, title, body) VALUES
  ('reset-password', 'How to reset a password',
   'Open Settings, Security, then Reset password. The link expires in 1 hour.'),
  ('webhooks-401', 'Fixing webhook 401 errors',
   'A 401 means the signing secret changed. Copy the new secret from Settings, Webhooks.'),
  ('add-location', 'Adding a new location',
   'Go to Settings, Locations, Add. Free plans include one location only.');
