package org.javaquestline.guildboard.geography.domain;

import java.util.List;
import java.util.UUID;

public record CatalogEntry(UUID id, String code, UUID parentId, Details details) {
  public enum Kind {
    CONTINENT,
    REGION,
    LOCATION
  }

  public record Details(
      String name,
      String description,
      Terrain terrain,
      Climate climate,
      LocationType type,
      List<String> tags) {}

  public enum Terrain {
    PLAINS,
    FOREST,
    MOUNTAINS,
    TUNDRA,
    WETLANDS,
    DESERT,
    COASTLANDS,
    HIGHLANDS
  }

  public enum Climate {
    COLD,
    TEMPERATE,
    ARID,
    TROPICAL
  }

  public enum LocationType {
    CITY,
    TOWN,
    VILLAGE,
    FORTRESS,
    RUINS,
    CAVE,
    WILDERNESS,
    LANDMARK
  }
}
