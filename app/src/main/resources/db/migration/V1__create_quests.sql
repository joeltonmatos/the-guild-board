CREATE TABLE quests (
    id uuid PRIMARY KEY,
    posting_order bigint GENERATED ALWAYS AS IDENTITY UNIQUE NOT NULL,
    title varchar(120) NOT NULL CHECK (length(trim(title)) > 0),
    description varchar(1000) NOT NULL CHECK (length(trim(description)) > 0),
    created_at timestamptz NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('OPEN', 'CLAIMED')),
    claimed_by varchar(80),
    CONSTRAINT valid_claim CHECK (
        (status = 'OPEN' AND claimed_by IS NULL) OR
        (status = 'CLAIMED' AND claimed_by IS NOT NULL AND length(trim(claimed_by)) > 0)
    )
);
CREATE INDEX quests_open_order ON quests (posting_order) WHERE status = 'OPEN';
