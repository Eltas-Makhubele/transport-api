# Transport API

A backend for running school and holiday transport: parents, drivers, routes, daily runs and attendance, with safeguards that stop children being picked up or dropped off by mistake.

I built this for my own small taxi business. Before it, everything ran on WhatsApp messages and phone calls, and once the wrong child was collected. The rules in this API are designed to make that mistake hard to repeat.

## What it does

- **Roles:** admin (the operator), driver, and parent, each limited to their own endpoints.
- **Children, guardians and schools:** an admin links each child to their parent's account, and parents only ever see their own children.
- **Routes and stops:** a route belongs to one school, one taxi and one driver. A child must attend the route's school, can only be on a route once, and the taxi can't be overfilled.
- **Daily runs and a driver manifest:** the driver sees an ordered list of only the children on their route, with live status (`WAITING`, `ON_BOARD`, `DROPPED_OFF`, `ABSENT`, `NO_SHOW`).
- **Absences:** parents report a child absent for a future day, and the child is marked `ABSENT` on the manifest automatically.

## Safeguards

- A child who is not on the route cannot be picked up on that run.
- A child cannot be dropped off before being picked up, or recorded twice.
- A run cannot be completed while a child is still on board or unaccounted for.
- Crèche children on an afternoon run need the name of the person receiving them.
- A child reported absent cannot be picked up.
- A driver can only work on runs assigned to them.

These rules are covered by unit tests in `RunControllerTest`.

## Tech stack

Java 21, Spring Boot 4, Spring Security (JWT, HS256), Spring Data JPA / Hibernate, MySQL, Flyway migrations, Maven, Lombok, JUnit 5 and Mockito.

## Running it locally

1. Create the database and a user:
   ```sql
   CREATE DATABASE transport_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'transport_user'@'localhost' IDENTIFIED BY 'choose_a_password';
   GRANT ALL PRIVILEGES ON transport_db.* TO 'transport_user'@'localhost';
   ```
2. Set two environment variables:
   - `DB_PASSWORD`: the password you chose above
   - `JWT_SECRET`: a random Base64 string of at least 32 bytes
3. Start the app (`./mvnw spring-boot:run`, or `.\mvnw.cmd spring-boot:run` on Windows, or run `TransportApiApplication` in your IDE). Flyway creates all tables on first start. The API runs on `http://localhost:8081`.
4. Register a parent with `POST /api/auth/register`. Public sign-up only creates parent accounts, so promote your first admin directly in the database:
   ```sql
   UPDATE users SET role = 'ADMIN' WHERE email = 'you@example.com';
   ```

## Running the tests

The safeguard tests use mocked repositories, so they need no database or environment variables:

```
./mvnw -Dtest=RunControllerTest test
```

On Windows PowerShell: `.\mvnw.cmd "-Dtest=RunControllerTest" test`

## API overview

| Area | Endpoints | Who |
|---|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me` | Public / logged in |
| Schools, vehicles, drivers, students | `/api/schools`, `/api/vehicles`, `/api/drivers`, `/api/students` | Admin |
| Link a parent to a child | `POST /api/students/{id}/guardians` | Admin |
| Routes and stops | `/api/routes`, `POST /api/routes/{id}/stops`, `DELETE /api/routes/{id}/stops/{stopId}` | Admin |
| Schedule a run | `POST /api/runs` | Admin |
| Today's runs | `GET /api/driver/runs/today` | Driver |
| Run workflow | `POST /api/runs/{id}/start`, `POST /api/runs/{id}/events`, `POST /api/runs/{id}/complete` | Driver |
| Manifest | `GET /api/runs/{id}/manifest` | Driver, admin |
| My children | `GET /api/parent/children` | Parent |
| Absences | `GET/POST /api/parent/absences`, `DELETE /api/parent/absences/{id}` | Parent |

## Roadmap

- Parent notifications on pick-up and drop-off
- React web app: driver screen (mobile) and parent screen
- Billing and holiday trip bookings
- Integration tests against a real database