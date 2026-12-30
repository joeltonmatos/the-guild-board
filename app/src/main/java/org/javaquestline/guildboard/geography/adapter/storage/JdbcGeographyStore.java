package org.javaquestline.guildboard.geography.adapter.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.geography.application.GeographyStore;
import org.javaquestline.guildboard.geography.domain.CatalogEntry;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Climate;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Details;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Kind;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.LocationType;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Terrain;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@Profile("!test-memory")
public class JdbcGeographyStore implements GeographyStore {
  private final JdbcClient jdbc;

  public JdbcGeographyStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<CatalogEntry> list(Kind kind, UUID parent, Enum<?> classification) {
    var query =
        jdbc.sql(
            "SELECT * FROM "
                + table(kind)
                + switch (kind) {
                  case CONTINENT -> "";
                  case REGION ->
                      " WHERE (CAST(:parent AS uuid) IS NULL OR continent_id = :parent)"
                          + " AND (CAST(:classification AS text) IS NULL OR terrain = :classification)";
                  case LOCATION ->
                      " WHERE (CAST(:parent AS uuid) IS NULL OR region_id = :parent)"
                          + " AND (CAST(:classification AS text) IS NULL OR type = :classification)";
                }
                + " ORDER BY code COLLATE \"C\"");
    if (kind != Kind.CONTINENT) {
      query.param("parent", parent).param("classification", name(classification));
    }
    return query.query((row, index) -> entry(row, kind)).list();
  }

  @Override
  public Optional<CatalogEntry> find(Kind kind, UUID id) {
    return jdbc.sql("SELECT * FROM " + table(kind) + " WHERE id = :id")
        .param("id", id)
        .query((row, index) -> entry(row, kind))
        .optional();
  }

  @Override
  public boolean insert(Kind kind, CatalogEntry entry) {
    var columns =
        switch (kind) {
          case CONTINENT -> "";
          case REGION -> ", continent_id, terrain, climate, tags";
          case LOCATION -> ", region_id, type, tags";
        };
    var values =
        switch (kind) {
          case CONTINENT -> "";
          case REGION -> ", :parent, :terrain, :climate, string_to_array(:tags, ',')";
          case LOCATION -> ", :parent, :type, string_to_array(:tags, ',')";
        };
    var query =
        jdbc.sql(
                "INSERT INTO "
                    + table(kind)
                    + " (id, code, name, description"
                    + columns
                    + ") VALUES (:id, :code, :name, :description"
                    + values
                    + ") ON CONFLICT (code) DO NOTHING")
            .param("id", entry.id())
            .param("code", entry.code());
    if (kind != Kind.CONTINENT) {
      query.param("parent", entry.parentId());
    }
    if (kind == Kind.LOCATION) {
      query.param("type", entry.details().type().name());
    }
    return details(query, kind, entry.details()).update() == 1;
  }

  @Override
  public Optional<CatalogEntry> patch(Kind kind, UUID id, Details changes) {
    var extras =
        switch (kind) {
          case CONTINENT -> "";
          case REGION ->
              ", terrain = COALESCE(:terrain, terrain), climate = COALESCE(:climate, climate),"
                  + " tags = COALESCE(string_to_array(:tags, ','), tags)";
          case LOCATION -> ", tags = COALESCE(string_to_array(:tags, ','), tags)";
        };
    var query =
        jdbc.sql(
                "UPDATE "
                    + table(kind)
                    + " SET name = COALESCE(:name, name), description = COALESCE(:description, description)"
                    + extras
                    + " WHERE id = :id RETURNING *")
            .param("id", id);
    return details(query, kind, changes).query((row, index) -> entry(row, kind)).optional();
  }

  private static JdbcClient.StatementSpec details(
      JdbcClient.StatementSpec query, Kind kind, Details details) {
    query.param("name", details.name()).param("description", details.description());
    if (kind == Kind.REGION) {
      query.param("terrain", name(details.terrain())).param("climate", name(details.climate()));
    }
    if (kind != Kind.CONTINENT) {
      query.param("tags", details.tags() == null ? null : String.join(",", details.tags()));
    }
    return query;
  }

  private static CatalogEntry entry(ResultSet row, Kind kind) throws SQLException {
    var parent =
        switch (kind) {
          case CONTINENT -> null;
          case REGION -> row.getObject("continent_id", UUID.class);
          case LOCATION -> row.getObject("region_id", UUID.class);
        };
    var details =
        new Details(
            row.getString("name"),
            row.getString("description"),
            kind == Kind.REGION ? Terrain.valueOf(row.getString("terrain")) : null,
            kind == Kind.REGION ? Climate.valueOf(row.getString("climate")) : null,
            kind == Kind.LOCATION ? LocationType.valueOf(row.getString("type")) : null,
            kind == Kind.CONTINENT ? null : List.of((String[]) row.getArray("tags").getArray()));
    return new CatalogEntry(
        row.getObject("id", UUID.class), row.getString("code"), parent, details);
  }

  private static String table(Kind kind) {
    return switch (kind) {
      case CONTINENT -> "continents";
      case REGION -> "regions";
      case LOCATION -> "locations";
    };
  }

  private static String name(Enum<?> value) {
    return value == null ? null : value.name();
  }
}
