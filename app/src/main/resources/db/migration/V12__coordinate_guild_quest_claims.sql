ALTER TABLE quest_attempts
    ADD COLUMN party_id uuid REFERENCES parties (id),
    ADD COLUMN promised_gold integer,
    ADD CONSTRAINT quest_attempt_party_snapshot_check CHECK (
        (party_id IS NULL AND promised_gold IS NULL)
        OR
        (party_id IS NOT NULL AND promised_gold IS NOT NULL AND promised_gold >= 0)
    );

CREATE TABLE party_quest_reservations (
    attempt_id uuid PRIMARY KEY REFERENCES quest_attempts (id),
    party_id uuid NOT NULL REFERENCES parties (id) ON DELETE CASCADE
);

CREATE INDEX party_quest_reservations_party_idx ON party_quest_reservations (party_id);