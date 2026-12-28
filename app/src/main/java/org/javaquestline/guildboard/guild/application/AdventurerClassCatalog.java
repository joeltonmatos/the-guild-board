package org.javaquestline.guildboard.guild.application;

import java.util.List;

public final class AdventurerClassCatalog {
  private static final List<AdventurerClass> CLASSES =
      List.of(
          new AdventurerClass("FIGHTER", "Fighter", "Combat"),
          new AdventurerClass("GUARDIAN", "Guardian", "Combat"),
          new AdventurerClass("DUELIST", "Duelist", "Combat"),
          new AdventurerClass("ARCHER", "Archer", "Combat"),
          new AdventurerClass("SCOUT", "Scout", "Exploration"),
          new AdventurerClass("HUNTER", "Hunter", "Exploration"),
          new AdventurerClass("ROGUE", "Rogue", "Exploration"),
          new AdventurerClass("BEASTKEEPER", "Beastkeeper", "Exploration"),
          new AdventurerClass("MAGE", "Mage", "Magic and craft"),
          new AdventurerClass("ELEMENTALIST", "Elementalist", "Magic and craft"),
          new AdventurerClass("ENCHANTER", "Enchanter", "Magic and craft"),
          new AdventurerClass("ALCHEMIST", "Alchemist", "Magic and craft"),
          new AdventurerClass("HEALER", "Healer", "Party support"),
          new AdventurerClass("BARD", "Bard", "Party support"),
          new AdventurerClass("TACTICIAN", "Tactician", "Party support"),
          new AdventurerClass("SMITH", "Smith", "Party support"));

  public List<AdventurerClass> all() {
    return CLASSES;
  }

  public boolean containsCode(String code) {
    return CLASSES.stream().anyMatch(adventurerClass -> adventurerClass.code().equals(code));
  }
}
