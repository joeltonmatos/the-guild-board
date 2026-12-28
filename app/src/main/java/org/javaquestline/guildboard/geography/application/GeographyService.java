package org.javaquestline.guildboard.geography.application;

import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.geography.domain.CatalogEntry;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Details;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Kind;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!test-memory")
public class GeographyService {
  private final GeographyStore store;

  public GeographyService(GeographyStore store) {
    this.store = store;
  }

  public CatalogEntry create(Kind kind, String code, UUID parent, Details details) {
    switch (kind) {
      case REGION -> read(Kind.CONTINENT, parent);
      case LOCATION -> read(Kind.REGION, parent);
      case CONTINENT -> {}
    }
    var entry = new CatalogEntry(UUID.randomUUID(), code, parent, details);
    if (!store.insert(kind, entry)) {
      throw new GeographyFailure(kind, true);
    }
    return entry;
  }

  public CatalogEntry read(Kind kind, UUID id) {
    return store.find(kind, id).orElseThrow(() -> new GeographyFailure(kind, false));
  }

  public List<CatalogEntry> list(Kind kind, UUID parent, Enum<?> classification) {
    return store.list(kind, parent, classification);
  }

  public CatalogEntry patch(Kind kind, UUID id, Details changes) {
    return store.patch(kind, id, changes).orElseThrow(() -> new GeographyFailure(kind, false));
  }

  public static final class GeographyFailure extends RuntimeException {
    private final Kind kind;
    private final boolean conflict;

    GeographyFailure(Kind kind, boolean conflict) {
      super(conflict ? "Catalog code already exists" : "Catalog resource was not found");
      this.kind = kind;
      this.conflict = conflict;
    }

    public Kind kind() {
      return kind;
    }

    public boolean conflict() {
      return conflict;
    }
  }
}
