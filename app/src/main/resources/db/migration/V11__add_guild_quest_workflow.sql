ALTER TABLE quests
    ADD COLUMN workflow varchar(16) NOT NULL DEFAULT 'LEGACY'
        CHECK (workflow IN ('LEGACY', 'GUILD')),
    ADD COLUMN issuer_guild_id uuid REFERENCES guilds (id),
    ADD COLUMN reward_gold integer,
    ADD CONSTRAINT quests_workflow_fields_check CHECK (
        (workflow = 'LEGACY' AND issuer_guild_id IS NULL AND reward_gold IS NULL)
        OR
        (workflow = 'GUILD' AND issuer_guild_id IS NOT NULL AND reward_gold IS NOT NULL AND reward_gold >= 0)
    );

CREATE INDEX quests_workflow_posting_order_idx ON quests (workflow, posting_order);