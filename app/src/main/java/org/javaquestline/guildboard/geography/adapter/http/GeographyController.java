package org.javaquestline.guildboard.geography.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.javaquestline.guildboard.geography.application.GeographyService;
import org.javaquestline.guildboard.geography.application.GeographyService.GeographyFailure;
import org.javaquestline.guildboard.geography.domain.CatalogEntry;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Climate;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Details;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Kind;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.LocationType;
import org.javaquestline.guildboard.geography.domain.CatalogEntry.Terrain;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@Profile("!test-memory")
@RequestMapping("/api/v2/{resource:continents|regions|locations}")
class GeographyController {
  private static final Pattern SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
  private final GeographyService geography;

  GeographyController(GeographyService geography) {
    this.geography = geography;
  }

  @PostMapping
  ResponseEntity<CatalogResponse> create(
      @PathVariable String resource, @RequestBody JsonNode body) {
    var kind = kind(resource);
    validateFields(kind, body, true);
    var code = slug(text(body.get("code"), "code", 80), "code");
    var parent =
        switch (kind) {
          case CONTINENT -> null;
          case REGION -> uuid(text(body.get("continentId"), "continentId", 36));
          case LOCATION -> uuid(text(body.get("regionId"), "regionId", 36));
        };
    var created = geography.create(kind, code, parent, details(kind, body, true));
    return ResponseEntity.created(URI.create("/api/v2/" + resource + "/" + created.id()))
        .body(CatalogResponse.from(kind, created));
  }

  @GetMapping("/{id}")
  CatalogResponse read(@PathVariable String resource, @PathVariable String id) {
    var kind = kind(resource);
    return CatalogResponse.from(kind, geography.read(kind, uuid(id)));
  }

  @GetMapping
  List<CatalogResponse> list(
      @PathVariable String resource, @RequestParam MultiValueMap<String, String> filters) {
    var kind = kind(resource);
    var allowed =
        switch (kind) {
          case CONTINENT -> Set.of();
          case REGION -> Set.of("continentId", "terrain");
          case LOCATION -> Set.of("regionId", "type");
        };
    filters.forEach(
        (key, values) -> {
          if (!allowed.contains(key) || values.size() != 1 || values.getFirst().isBlank()) {
            throw invalid("Invalid filter: " + key);
          }
        });
    var parent =
        switch (kind) {
          case CONTINENT -> null;
          case REGION -> optionalUuid(filters.getFirst("continentId"));
          case LOCATION -> optionalUuid(filters.getFirst("regionId"));
        };
    Enum<?> classification =
        switch (kind) {
          case CONTINENT -> null;
          case REGION -> classification(Terrain.class, filters.getFirst("terrain"));
          case LOCATION -> classification(LocationType.class, filters.getFirst("type"));
        };
    return geography.list(kind, parent, classification).stream()
        .map(entry -> CatalogResponse.from(kind, entry))
        .toList();
  }

  @PatchMapping("/{id}")
  CatalogResponse patch(
      @PathVariable String resource, @PathVariable String id, @RequestBody JsonNode body) {
    var kind = kind(resource);
    validateFields(kind, body, false);
    return CatalogResponse.from(kind, geography.patch(kind, uuid(id), details(kind, body, false)));
  }

  @ExceptionHandler(GeographyFailure.class)
  ProblemDetail catalogFailure(GeographyFailure failure) {
    var resource = failure.kind().name().toLowerCase(Locale.ROOT);
    var problem =
        ProblemDetail.forStatusAndDetail(
            failure.conflict() ? HttpStatus.CONFLICT : HttpStatus.NOT_FOUND, failure.getMessage());
    problem.setProperty("code", resource + (failure.conflict() ? "_code_conflict" : "_not_found"));
    return problem;
  }

  @ExceptionHandler({InvalidRequest.class, HttpMessageNotReadableException.class})
  ProblemDetail invalidRequest(Exception failure) {
    var problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            failure instanceof InvalidRequest
                ? failure.getMessage()
                : "A valid JSON object is required");
    problem.setProperty("code", "invalid_request");
    return problem;
  }

  private static void validateFields(Kind kind, JsonNode body, boolean create) {
    if (!body.isObject() || body.isEmpty()) {
      throw invalid("A nonempty JSON object is required");
    }
    var editable =
        switch (kind) {
          case CONTINENT -> Set.of("name", "description");
          case REGION -> Set.of("name", "description", "terrain", "climate", "tags");
          case LOCATION -> Set.of("name", "description", "tags");
        };
    var creationOnly =
        switch (kind) {
          case CONTINENT -> Set.of("code");
          case REGION -> Set.of("code", "continentId");
          case LOCATION -> Set.of("code", "regionId", "type");
        };
    body.properties()
        .forEach(
            field -> {
              if (field.getValue().isNull()
                  || !(editable.contains(field.getKey())
                      || create && creationOnly.contains(field.getKey()))) {
                throw invalid("Invalid field: " + field.getKey());
              }
            });
  }

  private static Details details(Kind kind, JsonNode body, boolean create) {
    return new Details(
        field(body, "name", 80, create),
        field(body, "description", 2000, create),
        kind == Kind.REGION
            ? classification(Terrain.class, field(body, "terrain", 20, create))
            : null,
        kind == Kind.REGION
            ? classification(Climate.class, field(body, "climate", 20, create))
            : null,
        kind == Kind.LOCATION && create
            ? classification(LocationType.class, field(body, "type", 20, true))
            : null,
        kind == Kind.CONTINENT ? null : tags(body.get("tags"), create));
  }

  private static List<String> tags(JsonNode value, boolean create) {
    if (value == null) {
      return create ? List.of() : null;
    }
    if (!value.isArray() || value.size() > 10) {
      throw invalid("Tags must be an array with up to ten entries");
    }
    var tags = new ArrayList<String>();
    value.forEach(
        node -> tags.add(slug(text(node, "tag", 40).strip().toLowerCase(Locale.ROOT), "tag")));
    var normalized = tags.stream().distinct().sorted().toList();
    if (normalized.size() != tags.size()) {
      throw invalid("Tags must be distinct");
    }
    return normalized;
  }

  private static String field(JsonNode body, String field, int max, boolean required) {
    if (!required && !body.has(field)) {
      return null;
    }
    return text(body.get(field), field, max).strip();
  }

  private static String text(JsonNode node, String field, int max) {
    if (node == null || !node.isTextual()) {
      throw invalid(field + " must be a string");
    }
    return checked(node.asText(), max, field);
  }

  private static String checked(String value, int max, String field) {
    if (value.isBlank() || value.strip().length() > max) {
      throw invalid(field + " must contain 1 to " + max + " characters");
    }
    return value;
  }

  private static String slug(String value, String field) {
    if (!SLUG.matcher(value).matches()) {
      throw invalid(field + " must be a lowercase hyphenated identifier");
    }
    return value;
  }

  private static UUID optionalUuid(String input) {
    return input == null ? null : uuid(input);
  }

  private static UUID uuid(String input) {
    try {
      var parsed = UUID.fromString(input);
      if (parsed.toString().equalsIgnoreCase(input)) {
        return parsed;
      }
    } catch (IllegalArgumentException ignored) {
      // Also reject UUID forms accepted by Java that shorten individual groups.
    }
    throw invalid("ID must be a UUID");
  }

  private static <T extends Enum<T>> T classification(Class<T> type, String input) {
    if (input == null) {
      return null;
    }
    try {
      return Enum.valueOf(type, input);
    } catch (IllegalArgumentException exception) {
      throw invalid("Invalid " + type.getSimpleName());
    }
  }

  private static Kind kind(String resource) {
    return switch (resource) {
      case "continents" -> Kind.CONTINENT;
      case "regions" -> Kind.REGION;
      case "locations" -> Kind.LOCATION;
      default -> throw new IllegalArgumentException("Unknown catalog resource");
    };
  }

  private static InvalidRequest invalid(String message) {
    return new InvalidRequest(message);
  }

  private static final class InvalidRequest extends RuntimeException {
    InvalidRequest(String message) {
      super(message);
    }
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  record CatalogResponse(
      UUID id,
      String code,
      String name,
      String description,
      UUID continentId,
      UUID regionId,
      Terrain terrain,
      Climate climate,
      LocationType type,
      List<String> tags) {
    static CatalogResponse from(Kind kind, CatalogEntry entry) {
      var details = entry.details();
      return new CatalogResponse(
          entry.id(),
          entry.code(),
          details.name(),
          details.description(),
          kind == Kind.REGION ? entry.parentId() : null,
          kind == Kind.LOCATION ? entry.parentId() : null,
          details.terrain(),
          details.climate(),
          details.type(),
          details.tags());
    }
  }
}
