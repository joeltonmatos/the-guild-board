package org.javaquestline.guildboard.guild.domain;

import java.util.UUID;

public record Guild(UUID id, String name, UUID locationId) {
  public static final UUID CONFIGURED_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
  public static final String CONFIGURED_NAME = "The Guild Board";
  public static final UUID CONFIGURED_HOME_ID =
      UUID.fromString("6d552ab9-4b6a-50d3-99fc-851fce55150d");
}
