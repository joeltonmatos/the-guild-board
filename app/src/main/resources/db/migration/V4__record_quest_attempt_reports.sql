CREATE TABLE quest_attempt_reports (
    attempt_id uuid PRIMARY KEY REFERENCES quest_attempts (id),
    outcome varchar(16) NOT NULL CHECK (outcome IN ('SUCCESS', 'PARTIAL_SUCCESS', 'FAILURE')),
    account varchar(1000) NOT NULL CHECK (length(trim(account)) > 0),
    recorded_at timestamptz NOT NULL
);
