CREATE TABLE quest_party_claim_locks (
    party_name varchar(80) PRIMARY KEY CHECK (length(trim(party_name)) > 0)
);
