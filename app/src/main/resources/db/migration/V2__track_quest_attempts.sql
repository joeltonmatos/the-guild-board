CREATE TABLE quest_attempts (
    id uuid PRIMARY KEY,
    quest_id uuid NOT NULL REFERENCES quests (id),
    party_name varchar(80) NOT NULL CHECK (length(trim(party_name)) > 0),
    started_at timestamptz,
    ended_at timestamptz,
    CHECK (ended_at IS NULL OR started_at IS NULL OR ended_at >= started_at)
);
CREATE UNIQUE INDEX quest_attempts_one_active ON quest_attempts (quest_id) WHERE ended_at IS NULL;
CREATE INDEX quest_attempts_active_party ON quest_attempts (party_name, quest_id) WHERE ended_at IS NULL;
INSERT INTO quest_attempts (id, quest_id, party_name)
SELECT gen_random_uuid(), id, claimed_by FROM quests WHERE status = 'CLAIMED';
DROP INDEX quests_open_order;
ALTER TABLE quests DROP COLUMN status, DROP COLUMN claimed_by;
