ALTER TABLE quests
    ADD COLUMN region varchar(80) CHECK (length(trim(region)) > 0),
    ADD COLUMN difficulty varchar(16) CHECK (difficulty IN ('EASY', 'MODERATE', 'HARD'));
