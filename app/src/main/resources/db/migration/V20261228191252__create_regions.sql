CREATE TABLE regions (
    id uuid PRIMARY KEY,
    code varchar(80) NOT NULL UNIQUE CHECK (code ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name varchar(80) NOT NULL CHECK (length(trim(name)) > 0),
    description varchar(2000) NOT NULL CHECK (length(trim(description)) > 0),
    continent_id uuid NOT NULL REFERENCES continents (id),
    terrain varchar(20) NOT NULL CHECK (terrain IN (
        'PLAINS', 'FOREST', 'MOUNTAINS', 'TUNDRA', 'WETLANDS', 'DESERT', 'COASTLANDS', 'HIGHLANDS'
    )),
    climate varchar(20) NOT NULL CHECK (climate IN ('COLD', 'TEMPERATE', 'ARID', 'TROPICAL')),
    tags varchar(40)[] NOT NULL DEFAULT '{}' CHECK (cardinality(tags) <= 10)
);
CREATE INDEX regions_continent_id_idx ON regions (continent_id);
