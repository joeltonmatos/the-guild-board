ALTER TABLE quests ADD COLUMN prize varchar(200) CHECK (length(trim(prize)) > 0);
