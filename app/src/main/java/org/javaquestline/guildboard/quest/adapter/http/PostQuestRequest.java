package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record PostQuestRequest(
    @NotBlank @Size(max = 120) String title,
    @NotBlank @Size(max = 1000) String description,
    String region,
    String difficulty,
    JsonNode claimDeadline,
    JsonNode prize) {
  public PostQuestRequest {
    title = title == null ? null : title.strip();
    description = description == null ? null : description.strip();
  }
}
