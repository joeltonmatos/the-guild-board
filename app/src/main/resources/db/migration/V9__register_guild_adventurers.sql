CREATE TABLE adventurers (
    id uuid PRIMARY KEY,
    guild_id uuid NOT NULL REFERENCES guilds (id),
    name varchar(80) NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 80),
    character_class varchar(20) NOT NULL CHECK (character_class IN (
        'FIGHTER', 'GUARDIAN', 'DUELIST', 'ARCHER',
        'SCOUT', 'HUNTER', 'ROGUE', 'BEASTKEEPER',
        'MAGE', 'ELEMENTALIST', 'ENCHANTER', 'ALCHEMIST',
        'HEALER', 'BARD', 'TACTICIAN', 'SMITH'
    )),
    description varchar(500) CHECK (description IS NULL OR length(trim(description)) BETWEEN 1 AND 500)
);