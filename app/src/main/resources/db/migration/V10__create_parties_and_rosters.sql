CREATE TABLE parties (
    id uuid PRIMARY KEY,
    guild_id uuid NOT NULL REFERENCES guilds (id),
    name varchar(80) NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 80),
    party_rank varchar(16) NOT NULL CHECK (party_rank IN ('BRONZE', 'SILVER', 'GOLD'))
);

CREATE TABLE party_members (
    adventurer_id uuid PRIMARY KEY REFERENCES adventurers (id),
    party_id uuid NOT NULL REFERENCES parties (id) ON DELETE CASCADE,
    name varchar(80) NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 80),
    character_class varchar(20) NOT NULL CHECK (character_class IN (
        'FIGHTER', 'GUARDIAN', 'DUELIST', 'ARCHER',
        'SCOUT', 'HUNTER', 'ROGUE', 'BEASTKEEPER',
        'MAGE', 'ELEMENTALIST', 'ENCHANTER', 'ALCHEMIST',
        'HEALER', 'BARD', 'TACTICIAN', 'SMITH'
    )),
    joined_order integer NOT NULL CHECK (joined_order > 0),
    CONSTRAINT party_members_party_order_unique UNIQUE (party_id, joined_order)
);