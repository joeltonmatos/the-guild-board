ALTER TABLE guilds ADD COLUMN location_id uuid REFERENCES locations (id);

DO $$
BEGIN
    UPDATE guilds
    SET location_id = locations.id
    FROM locations
    WHERE guilds.id = '00000000-0000-0000-0000-000000000001'
        AND locations.id = '6d552ab9-4b6a-50d3-99fc-851fce55150d'
        AND locations.type IN ('CITY', 'TOWN', 'VILLAGE');
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Configured guild or its home settlement is missing';
    END IF;
END $$;

ALTER TABLE guilds ALTER COLUMN location_id SET NOT NULL;
