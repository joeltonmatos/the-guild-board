CREATE TABLE quest_templates (
    id uuid PRIMARY KEY,
    name varchar(80) NOT NULL CHECK (length(trim(name)) > 0),
    description varchar(1000) NOT NULL CHECK (length(trim(description)) > 0),
    category varchar(20) NOT NULL CHECK (category IN (
        'EXPLORATION', 'INVESTIGATION', 'HUNTING', 'RESCUE', 'ESCORT', 'DELIVERY',
        'DEFENSE', 'RECOVERY', 'DIPLOMACY', 'CRAFTING'
    )),
    suggested_title varchar(120) NOT NULL CHECK (length(trim(suggested_title)) > 0),
    suggested_description varchar(1000) NOT NULL CHECK (length(trim(suggested_description)) > 0),
    default_difficulty varchar(8) NOT NULL CHECK (default_difficulty IN ('EASY', 'MODERATE', 'HARD')),
    default_reward_gold integer NOT NULL CHECK (default_reward_gold >= 0),
    tags varchar(40)[] NOT NULL CHECK (cardinality(tags) <= 10),
    active boolean NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE INDEX quest_templates_active_order_idx ON quest_templates (created_at, id) WHERE active;
