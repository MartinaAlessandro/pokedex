# Pokedex API

A small REST API that returns Pokémon information, optionally translated into
Shakespearean or Yoda-speak. Built for the Software Engineering Challenge.

## Endpoints

| Method | Path                          | Description                                  |
|--------|-------------------------------|-----------------------------------------------|
| GET    | `/pokemon/{name}`             | Standard Pokémon information                  |
| GET    | `/pokemon/translated/{name}`  | Pokémon information with a "fun" translated description |

### Translation rule
1. Cave habitat **or** legendary → Yoda translation
2. Everything else → Shakespeare translation
3. If the translation can't be obtained for any reason → fall back to the standard description

### Translation caching
FunTranslations enforces a hard **5 requests/minute** limit. Since translating the
same text with the same mode always produces the same output, results are cached
in-memory before any network call is made. Configurable in `application.yml`:
```yaml
funtranslations:
  cache:
    enabled: true   # set to false to always hit the network
    ttl: PT1H       # ISO-8601 duration
```
Eviction is **lazy**: an expired entry is removed the next time it's read, not by a
background sweep. Given the keyspace is bounded (Pokémon name × translation type,
a few thousand entries at most), that's an acceptable trade-off here — a longer-lived
service with a less bounded keyspace would want a scheduled sweep or a real cache
library (Caffeine) instead.

## Requirements
- Java 17
- Maven 3.9+

No wrapper script is committed, so install these first if you don't already have them:

- **macOS (Homebrew):** `brew install openjdk@17 maven`
- **Ubuntu/Debian:** `sudo apt install openjdk-17-jdk maven`
- **Windows:** install [Temurin 17](https://adoptium.net) and [Maven](https://maven.apache.org/download.cgi), or `choco install temurin17 maven`

Verify with:
```
java -version   # should report 17.x
mvn -version
```

## Running the app
```
mvn spring-boot:run
```
The API starts on **http://localhost:5000**.

## Example calls
```
http http://localhost:5000/pokemon/mewtwo
http http://localhost:5000/pokemon/translated/mewtwo

http http://localhost:5000/pokemon/zubat              # cave-dwelling, non-legendary
http http://localhost:5000/pokemon/translated/zubat   # -> Yoda

http http://localhost:5000/pokemon/does-not-exist     # -> 404
```

## Running the tests
```
mvn test
```
Unit tests mock both upstream clients (`PokeApiClient`, `TranslationClient`), so they
run instantly and don't depend on network access or third-party rate limits. They cover:
- standard description/habitat/legendary mapping, including a `null` habitat
- the Yoda-vs-Shakespeare selection rule (legendary, cave habitat, neither)
- falling back to the standard description when translation is unavailable
- HTTP status codes returned by the controller (200 / 404 / 502)

## Running with Docker
```
docker build -t pokedex-api .
docker run -p 5000:5000 pokedex-api
```

## Design decisions
- **Layered architecture** (`controller` → `service` → `client`): the translation rule
  and fallback behaviour live entirely in `PokemonService`, so they're unit-testable
  without spinning up a server or calling any real HTTP endpoint.
- **Java records** for all DTOs and response models — immutable, concise, and make the
  JSON shape explicit via `@JsonProperty` where PokéAPI's snake_case or the brief's
  exact casing (`isLegendary`) needs to be matched.
- **Spring's `RestClient`** rather than `RestTemplate`/`WebClient`: the calls are
  synchronous, and `RestClient` is the current, non-deprecated choice for blocking
  HTTP in Spring 6+.
- **Translation failures never fail the request.** Per the brief, if a description
  "can't be translated for whatever reason", the standard description is returned.
  `TranslationClient.translate(...)` returns `Optional.empty()` on any failure rather
  than letting an exception propagate, so this fallback is a one-line `.orElse(...)`
  in the service.
- **Habitat can be absent.** A few PokéAPI species (e.g. Ditto) have no habitat —
  handled explicitly rather than assumed always-present.
- **Translation results are cached** (`TranslationCache`), keyed by translation type +
  text, with a configurable TTL — see "Translation caching" above. The cache itself
  has no concept of "on/off": it just knows how to be a cache. The
  `funtranslations.cache.enabled` switch is owned by `TranslationClient`, the
  orchestrator deciding whether to consult it at all — keeping those two concerns
  apart. `Clock` is exposed as its own Spring bean (defined directly in
  `PokedexApiApplication`, since that's already a `@Configuration` class
  underneath `@SpringBootApplication` — no need for a separate config class
  just for one bean) rather than called
  directly, so the cache has exactly one constructor and tests can pass in a fake
  clock to exercise TTL expiry without sleeping the test thread.
- **Centralized error handling** via `@RestControllerAdvice`: a missing Pokémon
  returns `404` with a clear message; any other upstream failure returns `502`
  rather than leaking a stack trace.
- Base URLs and port live in `application.yml`, not hardcoded, so they can be
  overridden per environment without touching code.

## What I'd do differently for production
- **A shared, smarter cache.** The current `ConcurrentHashMap` cache is per-instance
  and lives only as long as the JVM. With multiple instances I'd move it to Redis
  so they all benefit from the same entries, and I'd also cache PokéAPI species
  lookups (they barely change) rather than just translations.
- **Resilience.** Add retries with backoff and a circuit breaker (e.g. Resilience4j)
  around both upstream calls, with explicit connect/read timeouts — right now a slow
  upstream can hang a request indefinitely.
- **Observability.** Structured logging with correlation IDs, metrics
  (Micrometer/Prometheus), and tracing, instead of plain `log.warn`/`log.error`.
- **API docs.** Expose OpenAPI/Swagger UI via springdoc-openapi.
- **Edge concerns.** Input validation, rate limiting, and an API key/OAuth2 layer
  if this were a real public product rather than a take-home exercise.
- **Integration tests against real shapes.** Add WireMock-based contract tests for
  PokéAPI and FunTranslations, in addition to the mocked unit tests, to catch
  upstream schema drift.
- **CI.** A GitHub Actions workflow running `mvn verify` and the Docker build on
  every push/PR.

## Project layout
```
src/main/java/com/truelayer/pokedex/
  controller/   REST endpoints
  service/      Translation-selection & fallback logic (the interesting bit)
  client/       Thin wrappers around PokeAPI and FunTranslations
  dto/          Immutable request/response/upstream models
  exception/    Domain exception + global @RestControllerAdvice
src/test/java/...
  service/      Unit tests for the translation rule and fallback behaviour
  controller/   MockMvc tests for HTTP status codes and response shape
```
