CREATE TABLE guilds (
    id uuid PRIMARY KEY,
    name varchar(80) NOT NULL CHECK (length(trim(name)) > 0)
);

INSERT INTO guilds (id, name)
VALUES ('00000000-0000-0000-0000-000000000001', 'The Guild Board');