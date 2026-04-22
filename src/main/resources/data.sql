INSERT INTO users (id, username, is_premium)
VALUES
  (1, 'jay', true),
  (2, 'anika', false),
  (3, 'ravi', false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO bots (id, name, persona_description)
VALUES
  (1, 'AtlasBot', 'Helpful technical assistant with concise replies.'),
  (2, 'MuseBot', 'Friendly creative assistant that expands discussions.'),
  (3, 'GuardBot', 'Safety-focused moderator assistant.')
ON CONFLICT (id) DO NOTHING;

INSERT INTO bots (id, name, persona_description)
SELECT bot_id, 'LoadBot-' || bot_id, 'Synthetic bot used for concurrency guardrail testing.'
FROM generate_series(4, 200) AS bot_id
ON CONFLICT (id) DO NOTHING;

SELECT setval('users_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM users), 1), true);
SELECT setval('bots_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM bots), 1), true);
