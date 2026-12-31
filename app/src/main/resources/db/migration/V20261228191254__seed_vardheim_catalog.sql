-- Curated world from docs/WORLD-REFERENCE.md.
INSERT INTO continents (id, code, name, description)
VALUES ('5490d928-6d09-5fc3-8707-6809c20c4d03', 'vardheim', 'Vardheim', 'A northern frontier continent of wooded river valleys, high ridges, snowbound passes, flooded lowlands and storm-lashed shores. Small self-governing settlements exchange goods along fragile roads and waterways; remnants of old infrastructure still connect communities, while unexplored terrain and local disputes create demand for practical guild expeditions.');

INSERT INTO regions (id, code, name, description, continent_id, terrain, climate, tags)
VALUES ('51c60071-17be-5341-ac51-3c661a2cd6d1', 'ashen-highlands', 'The Ashen Highlands', 'Wind sweeps over slate hills and exposed iron-rich rock. Small quarries and workshops supply metal tools, stone blocks and repair parts to the other regions. Old signal forts once protected the ridge roads; today maintenance belongs to scattered communities and hired guides. Spring rockfalls and disputed quarry access interrupt carriage traffic. Residents mark safe paths with stacks of flat stones, and an unlit beacon can mean a failed repair, neglect or something stranger.', '5490d928-6d09-5fc3-8707-6809c20c4d03', 'HIGHLANDS', 'TEMPERATE', ARRAY['mining', 'stonework', 'trade-roads']);

INSERT INTO regions (id, code, name, description, continent_id, terrain, climate, tags)
VALUES ('d2450499-6649-5680-808e-e6164211760e', 'whispering-reach', 'The Whispering Reach', 'A broad temperate forest shelters villages along clear streams and the main river. The region supplies lumber, herbs, honey and skilled scouts. Wet autumns muddy connecting roads, and changing water levels reveal old foundations. Residents use carved wooden waymarks rather than clearing new paths everywhere. Local storytellers describe strange sounds in the woods, but guides know that wind, nesting birds and abandoned culverts can explain many of them.', '5490d928-6d09-5fc3-8707-6809c20c4d03', 'FOREST', 'TEMPERATE', ARRAY['folklore', 'forestry', 'rivers']);

INSERT INTO regions (id, code, name, description, continent_id, terrain, climate, tags)
VALUES ('f21546ba-35ee-52f4-929b-43b784099f2c', 'frostbound-peaks', 'The Frostbound Peaks', 'Steep slopes, snowfields and short growing seasons shape settlement life. Pastoral communities follow sheltered summer valleys and return below the snow line as winter approaches. Salt, cloth and metal arrive from the lowlands; wool, preserved food and guide services travel back. Safe passage depends on weather, knowledge of the slopes and well-maintained shelters. Some distant lights are simply shepherds or reflections; others remain unexplained.', '5490d928-6d09-5fc3-8707-6809c20c4d03', 'MOUNTAINS', 'COLD', ARRAY['herding', 'mountain-passes', 'snow']);

INSERT INTO regions (id, code, name, description, continent_id, terrain, climate, tags)
VALUES ('727e0a1e-220d-5e03-a2ee-cd7b8e4a7237', 'drowned-vale', 'The Drowned Vale', 'Flooded meadows, reed beds and slow channels conceal portions of the old road network. Boats and raised paths carry fish, rushes, medicinal plants and messages between communities. Residents understand that waterways shift, and rumors spread when outsiders mistake submerged structures for newly discovered places. Ferry operators depend on reliable poles, depth markers and local records; disagreement over safe access often needs patient verification.', '5490d928-6d09-5fc3-8707-6809c20c4d03', 'WETLANDS', 'TEMPERATE', ARRAY['ferries', 'floods', 'ruins']);

INSERT INTO regions (id, code, name, description, continent_id, terrain, climate, tags)
VALUES ('18713b95-d487-5e53-a43e-0317adfd5304', 'saltwind-coast', 'The Saltwind Coast', 'Strong winds, rocky coves and shifting shoals shape life at the continental edge. Fishing villages supply preserved catches and salt. Larger settlements receive inland wool, timber and metalwork in exchange. Seasonal storms can damage moorings, obscure navigation marks or strand shipments in sheltered bays. Sailors trade inconsistent stories about abandoned coastal works; a careful investigator may uncover mundane causes or an unresolved mystery.', '5490d928-6d09-5fc3-8707-6809c20c4d03', 'COASTLANDS', 'TEMPERATE', ARRAY['fishing', 'maritime-trade', 'storms']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('baee920a-ec15-5ced-8094-d128810c3b72', 'emberhold', 'Emberhold', 'A terraced market town built around slate workshops and communal forges. Its weekly tool market draws forest traders and ridge guides.', '51c60071-17be-5341-ac51-3c661a2cd6d1', 'TOWN', ARRAY['market', 'smithing']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('2d709ca3-5e9a-550c-9703-c72f49c7b2c7', 'hollow-watch', 'Hollow Watch', 'A disused signal fort overlooks a ridge road. Travelers occasionally shelter in its intact lower courtyard; the beacon stair is damaged.', '51c60071-17be-5341-ac51-3c661a2cd6d1', 'FORTRESS', ARRAY['old-road', 'watchtower']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('9382d395-7b00-5ebd-865a-d1e458dd821d', 'cinderstep-quarry', 'Cinderstep Quarry', 'A terraced extraction site with red-grey stone and a spring-fed pool. The workings are intermittently active, and competing crews dispute access.', '51c60071-17be-5341-ac51-3c661a2cd6d1', 'LANDMARK', ARRAY['quarry', 'rockfall']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('6d552ab9-4b6a-50d3-99fc-851fce55150d', 'thornhaven', 'Thornhaven', 'A timber-and-stone river city with a covered market, public ledger hall and the guild''s home board. Ferries and forest tracks connect its surrounding communities.', 'd2450499-6649-5680-808e-e6164211760e', 'CITY', ARRAY['guild-hub', 'market', 'river-crossing']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('058b6047-9768-59cc-a543-465c0acf0ebb', 'moonroot-grove', 'Moonroot Grove', 'A secluded stand of pale-rooted trees beside a creek. Herbalists visit in daylight and leave marked collection paths to protect fragile growth.', 'd2450499-6649-5680-808e-e6164211760e', 'WILDERNESS', ARRAY['forest', 'herbs']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('0e5577e9-1526-59b1-b9ad-2d39cd26d78f', 'alderford', 'Alderford', 'A riverside hamlet of millers and beekeepers with a seasonal ford. Repairs become urgent when the river swells and carts cannot reach Thornhaven.', 'd2450499-6649-5680-808e-e6164211760e', 'VILLAGE', ARRAY['ford', 'honey', 'mill']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('5f618c4d-045b-5af5-a4ce-78bcceb20e76', 'wintergate', 'Wintergate', 'A sheltered valley town with a wool market, communal storehouse and guide station for the northern paths. Routes close during dangerous weather.', 'f21546ba-35ee-52f4-929b-43b784099f2c', 'TOWN', ARRAY['guides', 'winter-stores']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('b6713d6d-75bb-526c-a1c2-5200bd28d7eb', 'silent-pass', 'The Silent Pass', 'A narrow high saddle linking valleys. Stone cairns and shelter niches mark the old route, though snow can conceal them.', 'f21546ba-35ee-52f4-929b-43b784099f2c', 'LANDMARK', ARRAY['mountain-pass', 'snow']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('65fa0a4a-0044-598d-ad1b-75b02fd7f4e8', 'cairnlight-shelter', 'Cairnlight Shelter', 'A roofed stone refuge beside a line of weathered cairns. Local herders maintain its hearth and supply chest for stranded travelers.', 'f21546ba-35ee-52f4-929b-43b784099f2c', 'LANDMARK', ARRAY['old-road', 'refuge']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('2acb1520-77f6-5a61-9f5d-825663feac2c', 'mirewatch', 'Mirewatch', 'A raised settlement along a network of boardwalks. Boatwrights and ferry workers compare water-level notes in a shared hall.', '727e0a1e-220d-5e03-a2ee-cd7b8e4a7237', 'TOWN', ARRAY['boatbuilding', 'ferries']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('6425fcaf-a792-5d22-9b45-89a13b2cf278', 'sunken-sanctuary', 'Sunken Sanctuary', 'The upper walls of a former communal hall emerge from reed-filled waters. A cracked bell frame can be seen from the dry causeway at low water.', '727e0a1e-220d-5e03-a2ee-cd7b8e4a7237', 'RUINS', ARRAY['flooded-ruins', 'mystery']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('bcf41ff6-952d-535c-8eee-58bd852304fa', 'reedcross', 'Reedcross', 'A cluster of homes on wooden platforms beside a narrow ferry crossing. Its residents weave rush mats and maintain channel markers.', '727e0a1e-220d-5e03-a2ee-cd7b8e4a7237', 'VILLAGE', ARRAY['ferry-crossing', 'reeds']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('2ee21dcd-70bd-5d4b-8e91-a4f26d9a0658', 'stormhaven', 'Stormhaven', 'A sheltered harbor with salt stores, a repair yard and a busy quay. Inland traders meet coastal carriers here to exchange cargo.', '18713b95-d487-5e53-a43e-0317adfd5304', 'CITY', ARRAY['harbor', 'market']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('7dc918f8-8bc3-5b40-a37e-1feb685e5b58', 'broken-lighthouse', 'Broken Lighthouse', 'A weather-damaged stone beacon stands on a rocky headland above a shallow reef. Its old signal equipment is unusable and the stair is partly collapsed.', '18713b95-d487-5e53-a43e-0317adfd5304', 'RUINS', ARRAY['beacon', 'storm-damage']);

INSERT INTO locations (id, code, name, description, region_id, type, tags)
VALUES ('bfe62e92-60d9-56be-91aa-3a56bbfa5dae', 'tideglass', 'Tideglass', 'A fishing settlement beside tide pools and a narrow boat landing. Glassy pebbles are exchanged as charms, while local crews maintain shared weather records.', '18713b95-d487-5e53-a43e-0317adfd5304', 'VILLAGE', ARRAY['fishing', 'tide-pools']);
