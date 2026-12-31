CREATE TABLE continents (
    id uuid PRIMARY KEY,
    code varchar(80) NOT NULL UNIQUE CHECK (code ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name varchar(80) NOT NULL CHECK (length(trim(name)) > 0),
    description varchar(2000) NOT NULL CHECK (length(trim(description)) > 0)
);
