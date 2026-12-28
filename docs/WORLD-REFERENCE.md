# Vardheim · World reference

This original frontier-fantasy setting is the canonical content reference for The Guild Board's curated geography. It belongs to the application setting, not to any external RPG rules system. It supplies consistent names, relationships and practical story hooks for developers, test authors and facilitators. The [geography design](GEOGRAPHY-DESIGN.md) defines the data model; locations below represent its initial catalog.

## Setting principles

Vardheim is a harsh, sparsely settled continent of mountain passes, inland woodland, marshes and stormy shores. A network of local communities survives through craft, seasonal trade and mutual assistance. There is no continent-wide ruler. Old roads and stone structures show signs of a once more connected civilization, but no living authority controls them.

- Local people have ordinary needs: supplies, safe travel, repairs, missing relatives, disputed routes and food security. Quests should grow from these needs before escalating into mysteries.
- The extraordinary is possible but uncertain. Folklore should inspire investigation, not dictate a single supernatural explanation.
- Guild rank describes capability and experience, not social status or a supernatural power level.
- Communities are diverse in ancestry, occupation and customs; no class, ancestry or origin determines moral character.
- The world is deliberately incomplete. Leave room for new settlements and local stories, without contradicting established geography.

### Inspiration and attribution

The frontier atmosphere, community bonds and uncertain wilderness draw inspiration from *Ironsworn*, created by Shawn Tomkin. The [publisher's licensing page](https://tomkinpress.com/pages/licensing) distinguishes the CC BY-NC-SA 4.0 license on the rulebook text for non-commercial derivatives from the CC BY 4.0 license on specified material such as the SRD. This reference contains original places, names, people and wording, not copied rulebook lore, maps, artwork or game rules. The project's learning purpose does not itself grant permission for every external asset. If a contributor proposes licensed material separately, record its exact source, title, author, applicable license and changes before inclusion; verify the applicable restrictions, including non-commercial and share-alike terms, rather than assuming free download means unrestricted reuse. No external asset is needed for the initial catalog.

## The continent

**Code:** `vardheim`

**Name:** Vardheim

**Seed description:** A northern frontier continent of wooded river valleys, high ridges, snowbound passes, flooded lowlands and storm-lashed shores. Small self-governing settlements exchange goods along fragile roads and waterways; remnants of old infrastructure still connect communities, while unexplored terrain and local disputes create demand for practical guild expeditions.

### History

**The Roadbuilders' Age.** Generations ago, mutually dependent settlements constructed a chain of signal towers, causeways, bridges, cisterns and marked mountain paths. No single empire is required to explain them: craftspeople and councils shared standards to carry salt, metal, timber and medicine between distant communities. Different regional traditions shaped the structures.

**The Breaking Winters.** Several severe winters and changing river courses severed parts of the network. Heavy storms damaged coastal markers, while flooding swallowed portions of the lowland road. Rural communities withdrew to defensible settlements. Some old structures were repurposed and others abandoned. Records survived unevenly in ledgers, oral testimony and fragments of inscriptions.

**The Present Compact.** Trade is recovering through informal agreements between town councils, carriers and guides. Communities pool supplies and warn one another before difficult expeditions. The guild headquartered in Thornhaven helps coordinate voluntary work across regions. The compact is not a kingdom; local leaders retain authority and can disagree about routes, prices and access.

### Shared customs and institutions

- **Waymark custom:** travelers repair trail markers when safe and leave warnings about washed-out paths. A broken marker is a mundane problem until evidence suggests otherwise.
- **Winter stores:** villages maintain communal reserves, and a shortage may trigger a gathering, escort or repair request.
- **Guest ledgers:** inns, ferry landings and watch posts record travelers for safety. Conflicting entries can motivate an investigation.
- **Boundary councils:** disputes over grazing, fishing or timber are heard locally; visiting adventurers may escort mediators, verify records or deliver messages.
- **Guild board:** facilitators offer tasks from the guild. Parties choose whether to undertake them, report outcomes and receive agreed rewards according to the application rules. This setting does not add automatic authority, taxes, travel cost or inventory mechanics.

The established examples Mira Ashwood and the Lantern Company are fictional participants in this world. Their names can be used in demos independently of the configured guild identity.

## Regions and connections

The Whispering Reach lies at the continent's central river junction. Ridge roads lead west into the Ashen Highlands and north toward the Frostbound Peaks. Downriver, the Drowned Vale opens into wetlands and eventually reaches the Saltwind Coast. Routes are narrative connections, not a modeled graph, and no precise distances are asserted.

The following tables define one continent, five regions and fifteen locations. Codes are stable seed keys; uppercase classifications match the geography design. Tags are data, not rules. The region descriptions below the table and location descriptions in each region are the initial descriptive content. Review and polish them before generating SQL; preserve the agreed codes and hierarchy. The [seed identities](#seed-identities) are shared across installations.

| Code | Region | Terrain | Climate | Tags |
| --- | --- | --- | --- | --- |
| ashen-highlands | The Ashen Highlands | HIGHLANDS | TEMPERATE | mining, stonework, trade-roads |
| whispering-reach | The Whispering Reach | FOREST | TEMPERATE | forestry, rivers, folklore |
| frostbound-peaks | The Frostbound Peaks | MOUNTAINS | COLD | mountain-passes, snow, herding |
| drowned-vale | The Drowned Vale | WETLANDS | TEMPERATE | ferries, floods, ruins |
| saltwind-coast | The Saltwind Coast | COASTLANDS | TEMPERATE | fishing, maritime-trade, storms |

### The Ashen Highlands

Wind sweeps over slate hills and exposed iron-rich rock. Small quarries and workshops supply metal tools, stone blocks and repair parts to the other regions. Old signal forts once protected the ridge roads; today maintenance belongs to scattered communities and hired guides. Spring rockfalls and disputed quarry access interrupt carriage traffic. Residents mark safe paths with stacks of flat stones, and an unlit beacon can mean a failed repair, neglect or something stranger.

**Local concerns:** damaged bridges, shortages of wagon fittings, unclear rights to abandoned workings, unexpected smoke from empty watch posts.

**Quest hooks:** inspect a fallen ridge bridge; mediate a quarry dispute; recover a missing survey notebook without disturbing unstable tunnels.

| Code | Location | Type | Description | Tags |
| --- | --- | --- | --- | --- |
| emberhold | Emberhold | TOWN | A terraced market town built around slate workshops and communal forges. Its weekly tool market draws forest traders and ridge guides. | smithing, market |
| hollow-watch | Hollow Watch | FORTRESS | A disused signal fort overlooks a ridge road. Travelers occasionally shelter in its intact lower courtyard; the beacon stair is damaged. | watchtower, old-road |
| cinderstep-quarry | Cinderstep Quarry | LANDMARK | A terraced extraction site with red-grey stone and a spring-fed pool. The workings are intermittently active, and competing crews dispute access. | quarry, rockfall |

### The Whispering Reach

A broad temperate forest shelters villages along clear streams and the main river. The region supplies lumber, herbs, honey and skilled scouts. Wet autumns muddy connecting roads, and changing water levels reveal old foundations. Residents use carved wooden waymarks rather than clearing new paths everywhere. Local storytellers describe strange sounds in the woods, but guides know that wind, nesting birds and abandoned culverts can explain many of them.

Thornhaven's river crossing, covered market and network of trusted carriers make it an appropriate guild headquarters. The guild's actual seeded name and identity are defined by the guild capability; the geography integration assigns its home here without renaming it.

**Local concerns:** missing messengers, disputed timber boundaries, interrupted medicine deliveries, damaged river crossings.

**Quest hooks:** escort a medicine cart; look for a missing courier; investigate altered trail markers.

| Code | Location | Type | Description | Tags |
| --- | --- | --- | --- | --- |
| thornhaven | Thornhaven | CITY | A timber-and-stone river city with a covered market, public ledger hall and the guild's home board. Ferries and forest tracks connect its surrounding communities. | guild-hub, market, river-crossing |
| moonroot-grove | Moonroot Grove | WILDERNESS | A secluded stand of pale-rooted trees beside a creek. Herbalists visit in daylight and leave marked collection paths to protect fragile growth. | herbs, forest |
| alderford | Alderford | VILLAGE | A riverside hamlet of millers and beekeepers with a seasonal ford. Repairs become urgent when the river swells and carts cannot reach Thornhaven. | mill, ford, honey |

### The Frostbound Peaks

Steep slopes, snowfields and short growing seasons shape settlement life. Pastoral communities follow sheltered summer valleys and return below the snow line as winter approaches. Salt, cloth and metal arrive from the lowlands; wool, preserved food and guide services travel back. Safe passage depends on weather, knowledge of the slopes and well-maintained shelters. Some distant lights are simply shepherds or reflections; others remain unexplained.

**Local concerns:** snow-damaged shelters, separated herds, travelers overdue at the next station, unsafe trail markers.

**Quest hooks:** deliver emergency supplies to a valley; guide a survey party to the pass; locate a missing shepherd.

| Code | Location | Type | Description | Tags |
| --- | --- | --- | --- | --- |
| wintergate | Wintergate | TOWN | A sheltered valley town with a wool market, communal storehouse and guide station for the northern paths. Routes close during dangerous weather. | guides, winter-stores |
| silent-pass | The Silent Pass | LANDMARK | A narrow high saddle linking valleys. Stone cairns and shelter niches mark the old route, though snow can conceal them. | mountain-pass, snow |
| cairnlight-shelter | Cairnlight Shelter | LANDMARK | A roofed stone refuge beside a line of weathered cairns. Local herders maintain its hearth and supply chest for stranded travelers. | refuge, old-road |

### The Drowned Vale

Flooded meadows, reed beds and slow channels conceal portions of the old road network. Boats and raised paths carry fish, rushes, medicinal plants and messages between communities. Residents understand that waterways shift, and rumors spread when outsiders mistake submerged structures for newly discovered places. Ferry operators depend on reliable poles, depth markers and local records; disagreement over safe access often needs patient verification.

**Local concerns:** collapsed footbridges, missing ferries, unusual bell sounds from old masonry, conflicts over access to reed beds.

**Quest hooks:** inspect a signal from submerged ruins; find a missing reed boat; restore a damaged route marker. The existing demo, *The Bell Beneath the Marsh*, fits naturally in the Sunken Sanctuary without changing its published API example.

| Code | Location | Type | Description | Tags |
| --- | --- | --- | --- | --- |
| mirewatch | Mirewatch | TOWN | A raised settlement along a network of boardwalks. Boatwrights and ferry workers compare water-level notes in a shared hall. | ferries, boatbuilding |
| sunken-sanctuary | Sunken Sanctuary | RUINS | The upper walls of a former communal hall emerge from reed-filled waters. A cracked bell frame can be seen from the dry causeway at low water. | flooded-ruins, mystery |
| reedcross | Reedcross | VILLAGE | A cluster of homes on wooden platforms beside a narrow ferry crossing. Its residents weave rush mats and maintain channel markers. | reeds, ferry-crossing |

### The Saltwind Coast

Strong winds, rocky coves and shifting shoals shape life at the continental edge. Fishing villages supply preserved catches and salt. Larger settlements receive inland wool, timber and metalwork in exchange. Seasonal storms can damage moorings, obscure navigation marks or strand shipments in sheltered bays. Sailors trade inconsistent stories about abandoned coastal works; a careful investigator may uncover mundane causes or an unresolved mystery.

**Local concerns:** lost cargo, damaged warning lights, interrupted fishing access, disputes over mooring rights.

**Quest hooks:** recover a ship's ledger washed ashore; inspect a failed beacon; escort supplies to a fishing village.

| Code | Location | Type | Description | Tags |
| --- | --- | --- | --- | --- |
| stormhaven | Stormhaven | CITY | A sheltered harbor with salt stores, a repair yard and a busy quay. Inland traders meet coastal carriers here to exchange cargo. | harbor, market |
| broken-lighthouse | Broken Lighthouse | RUINS | A weather-damaged stone beacon stands on a rocky headland above a shallow reef. Its old signal equipment is unusable and the stair is partly collapsed. | beacon, storm-damage |
| tideglass | Tideglass | VILLAGE | A fishing settlement beside tide pools and a narrow boat landing. Glassy pebbles are exchanged as charms, while local crews maintain shared weather records. | fishing, tide-pools |

## Seed identities

| Resource | Code | UUID |
| --- | --- | --- |
| Continent | `vardheim` | `5490d928-6d09-5fc3-8707-6809c20c4d03` |
| Region | `ashen-highlands` | `51c60071-17be-5341-ac51-3c661a2cd6d1` |
| Region | `whispering-reach` | `d2450499-6649-5680-808e-e6164211760e` |
| Region | `frostbound-peaks` | `f21546ba-35ee-52f4-929b-43b784099f2c` |
| Region | `drowned-vale` | `727e0a1e-220d-5e03-a2ee-cd7b8e4a7237` |
| Region | `saltwind-coast` | `18713b95-d487-5e53-a43e-0317adfd5304` |
| Location | `emberhold` | `baee920a-ec15-5ced-8094-d128810c3b72` |
| Location | `hollow-watch` | `2d709ca3-5e9a-550c-9703-c72f49c7b2c7` |
| Location | `cinderstep-quarry` | `9382d395-7b00-5ebd-865a-d1e458dd821d` |
| Location | `thornhaven` | `6d552ab9-4b6a-50d3-99fc-851fce55150d` |
| Location | `moonroot-grove` | `058b6047-9768-59cc-a543-465c0acf0ebb` |
| Location | `alderford` | `0e5577e9-1526-59b1-b9ad-2d39cd26d78f` |
| Location | `wintergate` | `5f618c4d-045b-5af5-a4ce-78bcceb20e76` |
| Location | `silent-pass` | `b6713d6d-75bb-526c-a1c2-5200bd28d7eb` |
| Location | `cairnlight-shelter` | `65fa0a4a-0044-598d-ad1b-75b02fd7f4e8` |
| Location | `mirewatch` | `2acb1520-77f6-5a61-9f5d-825663feac2c` |
| Location | `sunken-sanctuary` | `6425fcaf-a792-5d22-9b45-89a13b2cf278` |
| Location | `reedcross` | `bcf41ff6-952d-535c-8eee-58bd852304fa` |
| Location | `stormhaven` | `2ee21dcd-70bd-5d4b-8e91-a4f26d9a0658` |
| Location | `broken-lighthouse` | `7dc918f8-8bc3-5b40-a37e-1feb685e5b58` |
| Location | `tideglass` | `bfe62e92-60d9-56be-91aa-3a56bbfa5dae` |

## Practical use in fixtures and quest writing

Create fictional quests around specific needs rather than assigning every location a monster or magical explanation. A settlement can request maintenance, investigation or protection; a wilderness site or ruin can provide a target for exploration. Use location codes to identify catalog entries in seed reviews and resolve actual UUIDs for HTTP calls. A story may span neighboring regions in lore, but the current quest relationship refers to one optional target location.

| Quest concept | Target location code | Category | Suggested difficulty |
| --- | --- | --- | --- |
| Escort the medicine cart | alderford | ESCORT | EASY |
| Restore the ridge beacon | hollow-watch | RECOVERY | MODERATE |
| Locate the overdue guide | silent-pass | RESCUE | HARD |
| The Bell Beneath the Marsh | sunken-sanctuary | INVESTIGATION | EASY |
| Inspect the damaged coastal beacon | broken-lighthouse | EXPLORATION | MODERATE |

These quests are narrative examples, not automatic gameplay records: the seed population must create geography only. Tests and Bruno scenarios explicitly post their own quests, parties and templates. Keep the initial counts deterministic, preserve legacy records, and record any changes to names, classification, tags or lore in the owning implementation review.
