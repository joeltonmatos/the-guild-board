package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record PostGuildQuestRequest(
    @NotBlank @Size(max = 120) String title,
    @NotBlank @Size(max = 1000) String description,
    @NotBlank String difficulty,
    @NotNull @PositiveOrZero Integer rewardGold,
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 80) String region,
    JsonNode claimDeadline,
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 200) String prize) {
  public PostGuildQuestRequest {
    title = title == null ? null : title.strip();
    description = description == null ? null : description.strip();
    region = region == null ? null : region.strip();
    prize = prize == null ? null : prize.strip();
  }
}
