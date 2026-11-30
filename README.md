
# Mail System

A web-based mail application with a **Spring Boot (Kotlin)** backend and an **Angular** frontend. Users can register, log in with JWT, and write, send, reply to and manage emails with attachments.

Built as a university project at THM (Technische Hochschule Mittelhessen).

![Inbox](docs/screenshots/inbox.png)

## Screenshots

| Compose with CC and attachment | Mail detail with attachment |
|---|---|
| ![Compose dialog](docs/screenshots/compose.png) | ![Mail detail](docs/screenshots/mail-detail.png) |

| Login |
|---|
| ![Login](docs/screenshots/login.png) |

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Kotlin 2.0, Spring Boot 3.3, Spring Security, Spring Data JPA, JWT (`com.auth0:java-jwt`) |
| Frontend | Angular 21, TypeScript |
| Database | PostgreSQL 16 (via Docker Compose) |
| Build | Gradle (Kotlin DSL), npm |

## Features

### User Management
- User registration
- Login with **JWT authentication** (HTTP interceptor and route guard in the frontend)
- Profile view showing the user's email

### Mail
- Inbox, Sent and Drafts views
- Compose new emails in a dialog
- Edit, send and delete drafts
- Reply to emails
- Recipient types: **TO, CC, BCC, Reply-To**

### Attachments
- Upload attachments to emails
- Remove attachments from emails

### Pagination
- Inbox, Sent and Drafts are paginated with **20 emails per page**, so large mailboxes are not rendered all at once

## Project Structure

```
server/   Spring Boot backend (REST API, security, persistence)
client/   Angular frontend
docker-compose.yml   PostgreSQL database for local development
```

## Getting Started

**Prerequisites:** JDK 21, Node.js (LTS) with npm, Docker

1. **Start the database**
   ```bash
   docker compose up -d
   ```
   PostgreSQL runs on port `1905`.

2. **Start the backend**
   ```bash
   ./gradlew :server:bootRun
   ```
   The API runs on http://localhost:8080. The test accounts below are created on startup.

3. **Start the frontend**
   ```bash
   cd client
   npm install
   npm start
   ```
   The app runs on http://localhost:4200.

## Test Accounts

Created by the sample data loader on startup:

| Email | Password |
|---|---|
| pierre@test.de | test123 |
| simon@test.de | test123 |
| oyono@test.de | test123 |
| essam@test.de | test123 |

## Configuration Note

The secrets in `server/src/main/resources/application.properties` and `docker-compose.yml` (database password, JWT secret, password pepper) are **placeholders for local development only**. Replace them, for example through environment variables, before running the app anywhere else.
