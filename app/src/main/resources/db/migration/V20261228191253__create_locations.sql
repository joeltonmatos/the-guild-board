CREATE TABLE locations (
    id uuid PRIMARY KEY,
    code varchar(80) NOT NULL UNIQUE CHECK (code ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name varchar(80) NOT NULL CHECK (length(trim(name)) > 0),
    description varchar(2000) NOT NULL CHECK (length(trim(description)) > 0),
    region_id uuid NOT NULL REFERENCES regions (id),
    type varchar(20) NOT NULL CHECK (type IN (
        'CITY', 'TOWN', 'VILLAGE', 'FORTRESS', 'RUINS', 'CAVE', 'WILDERNESS', 'LANDMARK'
    )),
    tags varchar(40)[] NOT NULL DEFAULT '{}' CHECK (cardinality(tags) <= 10)
);
CREATE INDEX locations_region_id_idx ON locations (region_id);
