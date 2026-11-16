# Team Management Portal

A Java Spring Boot application for managing soccer teams and players through a web interface and REST API. The project uses PostgreSQL for data storage, Spring Data JPA for database access, and Thymeleaf templates for server-rendered pages.

## Features

- Create, browse, and delete soccer teams and players.
- View team rosters and individual player profiles, including position and age.
- Assign existing players to teams through the web interface.
- Manage team and player records through REST endpoints, including partial updates using `PATCH`.
- Automatically assign newly created players without a team to an **Unspecified** team.

> **Important:** In the current implementation, the **Delete Player** action on an individual team page deletes the player record, rather than merely removing that player from the team. Deleting a team may also delete its associated players because of the JPA cascade configuration.

## Tech Stack

| Layer | Technology |
| --- | --- |
| Backend | Java 24, Spring Boot 3.5.0 |
| Web UI | Thymeleaf, HTML, CSS |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Database environment | Docker Compose |
| Build | Maven (Maven Wrapper included) |

## Getting Started

### Prerequisites

- **JDK 24** (the Maven configuration targets Java 24)
- **Docker** with Docker Compose
- An available local port **5333** for PostgreSQL and **8080** for Spring Boot

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/YOUR_REPOSITORY.git
cd YOUR_REPOSITORY
```

Replace the placeholders with your repository's actual GitHub path.

### 2. Start PostgreSQL

The included `docker-compose.yml` defines a PostgreSQL container named `postgres-soccer-spring-boot` and maps host port **5333** to container port **5432**.

```bash
docker compose up -d
```

The project's current development database settings are:

| Setting | Value |
| --- | --- |
| Database | `soccerdb` |
| Host | `localhost` |
| Port | `5333` |
| Username | `marwan` |
| Password | `password` |

These values are hard-coded in the supplied `docker-compose.yml` and `src/main/resources/application.properties`. **They are for local development only.** Use environment variables or a separate, untracked configuration for any deployment.

### 3. Run the application

On macOS or Linux:

```bash
./mvnw spring-boot:run
```

On Windows (Command Prompt):

```bat
mvnw.cmd spring-boot:run
```

The app is configured to use PostgreSQL at `jdbc:postgresql://localhost:5333/soccerdb` and normally serves HTTP requests on port **8080**.

### 4. Open the web interface

Once the application is running, visit:

- **Teams:** http://localhost:8080/teams/view
- **Players:** http://localhost:8080/players/view

From these pages, you can create teams or players, open team rosters, and manage records. A homepage template exists in the project, but the supplied controllers do not currently define a handler for `/`, so start with one of the URLs above.

### 5. Stop the database

```bash
docker compose down
```

> **Data persistence warning:** The current `spring.jpa.hibernate.ddl-auto=create-drop` configuration recreates the application tables on startup and drops them on shutdown. **Team and player data should not be considered persistent across application restarts**, even though Docker uses a named volume. Change the schema-management strategy before storing data you need to keep.

## REST API

In addition to the web pages, the application exposes JSON-based endpoints:

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/teams` | List teams |
| `GET` | `/teams/{id}` | Get a team by ID |
| `POST` | `/teams` | Create a team |
| `PATCH` | `/teams/{id}` | Update team fields |
| `DELETE` | `/teams/{id}` | Delete a team |
| `GET` | `/players` | List players |
| `GET` | `/players/{id}` | Get a player by ID |
| `POST` | `/players` | Create a player |
| `PATCH` | `/players/{id}` | Update player fields |
| `DELETE` | `/players/{id}` | Delete a player |

Example request to create a team:

```bash
curl -X POST http://localhost:8080/teams \
  -H "Content-Type: application/json" \
  -d '{"name":"FC Barcelona"}'
```

Example request to list teams:

```bash
curl http://localhost:8080/teams
```

A `requests.http` file is also included with example requests for experimenting with the API.

## Project Structure

```text
.
├── docker-compose.yml              # PostgreSQL development container
├── pom.xml                         # Maven dependencies and Java version
├── mvnw / mvnw.cmd                 # Maven wrapper scripts
├── requests.http                   # Example API requests
└── src/
    ├── main/
    │   ├── java/com/example/demo/
    │   │   ├── SoccerPlayer.java                 # Player JPA entity
    │   │   ├── Team.java                         # Team JPA entity
    │   │   ├── SoccerPlayerRepository.java       # Player persistence
    │   │   ├── SoccerTeamRepository.java         # Team persistence
    │   │   ├── SoccerPlayerService.java          # Player logic
    │   │   ├── SoccerTeamService.java            # Team logic
    │   │   ├── SoccerPlayerController.java       # Player REST API
    │   │   ├── SoccerTeamController.java         # Team REST API
    │   │   └── ViewController.java               # Web page routes
    │   └── resources/
    │       ├── application.properties            # Local database settings
    │       ├── templates/                       # Thymeleaf HTML pages
    │       └── static/styles.css                # Styling
    └── test/java/com/example/demo/              # Spring context smoke tests
```

## Tests

The repository currently includes Spring Boot context-loading smoke tests, not a comprehensive automated test suite. With PostgreSQL running, you can attempt them using:

```bash
./mvnw test
```

Testing has not been independently verified for this README.

## Known Limitations

- Database credentials are stored directly in local configuration files.
- The `create-drop` Hibernate setting resets application data across restarts.
- The root `/` page is not mapped by the current controllers.
- Removing a player from a team's page currently deletes the player instead of unassigning them.
- Entity relationships use cascading deletes, so deleting a team can delete players on that team.
- Automated tests currently cover application context startup only.

## Possible Improvements

- Externalize database credentials and switch to a data-preserving migration strategy.
- Add a homepage route and improve form validation/error handling.
- Separate player unassignment from player deletion.
- Add unit and integration tests for CRUD operations and team assignments.
- Add screenshots of the web interface to this README.

---

Built as a full-stack Java/Spring Boot project exploring relational data modeling, CRUD operations, REST APIs, and server-rendered web interfaces.
