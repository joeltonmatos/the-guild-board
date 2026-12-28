package org.javaquestline.guildboard.party.adapter.http;

final class InvalidPartyRequest extends RuntimeException {
  InvalidPartyRequest(String message) {
    super(message);
  }
}
