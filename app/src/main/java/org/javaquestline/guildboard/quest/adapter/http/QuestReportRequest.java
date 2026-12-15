package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record QuestReportRequest(@NotBlank String outcome, @NotBlank @Size(max = 1000) String account) {
  QuestReportRequest {
    account = account == null ? null : account.strip();
  }
}
