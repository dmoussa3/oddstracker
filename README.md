# OddsTracker

[![Tests](https://github.com/dmoussa3/oddstracker/actions/workflows/test.yml/badge.svg)](https://github.com/dmoussa3/oddstracker/actions/workflows/test.yml)

A Spring Boot REST service that pulls NFL betting odds from [The Odds API](https://the-odds-api.com/) on a schedule, stores every price change in Postgres, and exposes endpoints for current odds, line movement, and the best available price per game.

Built to practice production-style Java and Spring Boot: layered architecture, JPA, scheduled jobs, external API integration, and tests at the service and web layers.

## Architecture

```
Scheduler / POST /ingest
        |
        v
OddsApiClient (RestClient) --> The Odds API
        |
        v
OddsIngestionService --> repositories --> PostgreSQL
                                              ^
GET endpoints --> controllers --> OddsQueryService
```

- **Controller** layer maps HTTP requests to service calls and returns DTO records.
- **Service** layer holds the logic: ingestion with change detection, current-odds lookup, line movement, best price.
- **Repository** layer uses Spring Data JPA, with derived queries and a few JPQL `@Query` methods.
- **Client** layer wraps the external API and reads the remaining-credits header.

Data model: `Event` (a game), `Bookmaker`, and `OddsSnapshot` (one price for one outcome at one bookmaker, with the timestamp it first appeared and the timestamp it was last seen).

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/ingest?sport=americanfootball_nfl` | Fetch odds now and store changes. Returns rows inserted and credits remaining. |
| GET | `/events?sport=` | Upcoming events for a sport. |
| GET | `/events/{id}` | One event. |
| GET | `/events/{id}/odds` | Current odds for a game, grouped by market. |
| GET | `/events/{id}/movement?bookmaker=&market=&outcome=` | Price history for one line, oldest first. |
| GET | `/odds/best?sport=&market=` | Best available price per outcome for each upcoming game. Defaults: `americanfootball_nfl`, `h2h`. |

Unknown events or empty histories return a 404.

## Design decisions

**Change-only snapshots.** A new row is inserted only when the price or point differs from the latest stored row for the same event, bookmaker, market, and outcome. This keeps the table small and makes line movement a simple ordered query.

**`lastSeenAt` for withdrawn lines.** Change-only storage cannot tell "unchanged" from "withdrawn". Every ingest therefore refreshes `lastSeenAt` on unchanged lines, and "current" means the latest row per line that was still on the board in the newest fetch for that game. `fetchedAt` keeps meaning "when this price first appeared", so movement history stays accurate.

**Best price is a numeric max.** In American odds a higher number is always better for the bettor (+100 beats -110, and -105 beats -120), so no conversion is needed. Lines with different points (for example -5.5 and -6.0) are separate bets and are never merged.

**API credit budget.** The Odds API charges credits as markets times regions. One fetch of three markets in one region costs 3 credits, and the free tier is 500 per month. The scheduler runs every 6 hours (about 360 credits per month), is disabled by default, and skips a run if the last known remaining credits fall below a configurable floor.

## Running it

Requirements: Java 21, Maven (wrapper included), PostgreSQL.

1. Create the database:

   ```
   createdb oddstracker
   ```

2. Set configuration through environment variables (never commit keys):

   ```
   export SPRING_DATASOURCE_PASSWORD=your-db-password
   export ODDS_API_KEY=your-odds-api-key
   ```

   Other settings live in `src/main/resources/application.properties`, including the datasource URL and username, the scheduler toggle (`odds.scheduler.enabled`), interval, initial delay, credit floor, and sport list.

3. Start the app and load data:

   ```
   ./mvnw spring-boot:run
   curl -X POST "http://localhost:8080/ingest?sport=americanfootball_nfl"
   curl "http://localhost:8080/odds/best"
   ```

## Tests

```
./mvnw test
```

10 tests, no database or network required:

- **Ingestion service (Mockito):** a new line inserts a row, a changed price inserts a row, and an unchanged line refreshes only `lastSeenAt` without touching `fetchedAt`.
- **Query service (Mockito):** the highest price wins, including all-negative lines, lines with different points stay separate, games sort by start time, and no data returns an empty list.
- **Controller (`@WebMvcTest` and MockMvc):** 404 for an unknown event, default request parameters, and the JSON response shape.

GitHub Actions runs the suite on every push and pull request.

## Known limitations

- **N+1 lookups during ingest.** Change detection runs one query per outcome (a few hundred to about a thousand per run). A single query that loads the latest snapshots per event and compares them in memory would remove this.
- **Started games stay visible.** `/events/{id}/odds` keeps returning the last known lines for a game that has started, which works as a closing line. `/odds/best` hides started games.
- **Schema management.** The schema comes from Hibernate `ddl-auto=update`. A migration tool such as Flyway would be the next step for real deployments.