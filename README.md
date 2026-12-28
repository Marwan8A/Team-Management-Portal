# Team Management Portal

A Spring Boot and Thymeleaf app for managing soccer teams, player profiles, rosters, and starting lineups. PostgreSQL stores player records and the saved lineup for each team.

## Run locally

Install Java 24 and start Docker Desktop. From the repository folder in PowerShell:

```powershell
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

Open [the portal](http://localhost:8080/). If you already have the project's PostgreSQL database running on port 5333, reuse it and run only the Maven command. The original Docker setup may have stored data in the existing container's PostgreSQL volume. Keep that container and volume if you need those records.

On macOS or Linux, use `./mvnw spring-boot:run`.

Spring connects to `jdbc:postgresql://localhost:5333/soccerdb` by default. The Compose service and app use local development credentials by default. Set `POSTGRES_USER` and `POSTGRES_PASSWORD` in the environment before initializing a fresh database to use your own credentials. Set `SPRING_DATASOURCE_URL` to connect to a different database. Hibernate updates the local schema at startup and preserves saved records between restarts.

## Using the portal

- Create a team, open its roster, and add existing players.
- Create player profiles with or without a team. Unassigned players appear in the `Unspecified` roster.
- Use the formation builder below the team roster to save named lineups. Open **Manage lineups** to create a blank lineup, duplicate a saved lineup, or rename it. Existing lineups appear as **Starting XI** until renamed.
- Choose a 4-3-3, 4-4-2, or 3-5-2 and place players on the pitch or substitutes bench. The builder shows open positions and flags players outside their listed role.
- Search the player directory by name and filter by position or team. The team roster shows who is starting or on the bench in the selected lineup.
- Use the pencil beside a player on the roster to remove them from the team or permanently delete their record. Removing a player or deleting a team keeps the affected players in the directory as unassigned.

## REST API

Both `/teams` and `/players` support listing and creation. Their `/{id}` routes support lookup, partial updates with `PATCH`, and deletion. See `requests.http` for example requests.

## Tests

With the development database available, run `.\mvnw.cmd test` on Windows or `./mvnw test` on macOS or Linux. The workflow tests cover lineup persistence, duplicate assignments, roster removal, and player filters.
