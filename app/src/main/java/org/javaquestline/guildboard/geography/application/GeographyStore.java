package org.javaquestline.guildboard.geography.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.geography.domain.CatalogEntry;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Details;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Kind;

public interface GeographyStore {
  List<CatalogEntry> list(Kind kind, UUID parent, Enum<?> classification);

  Optional<CatalogEntry> find(Kind kind, UUID id);

  boolean insert(Kind kind, CatalogEntry entry);

  Optional<CatalogEntry> patch(Kind kind, UUID id, Details changes);
}
