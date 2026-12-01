# StayScape – Hotel Management & Booking System

StayScape is a Java Spring Boot web application for hotel discovery, hotel-owner management, customer bookings and administrative operations.

## Main modules

- User registration and login with role-based access control
- Customer hotel browsing and hotel details
- Hotel-owner application and administrator approval workflow
- Hotel creation, editing and image uploads for approved owners
- Booking creation, availability checking, cancellation and booking history
- Super-admin management of users, hotels, owner applications and bookings
- Customer profile, profile image and cover image management

## Technology stack

- Java 21
- Spring Boot 4.1.1
- Spring MVC and Thymeleaf
- Spring Security
- Spring Data JPA / Hibernate
- MySQL
- Maven
- HTML, CSS and JavaScript

## Requirements

- JDK 21 or a compatible newer JDK
- MySQL Server
- Git (optional, for source control)

## Run locally

1. Clone or download this repository.
2. Create the MySQL database:

   ```sql
   CREATE DATABASE hotel_management_db;
   ```

3. Configure the following environment variables in your IDE Run Configuration or operating-system environment:

   | Variable | Example for local development | Purpose |
   |---|---|---|
   | `DB_URL` | `jdbc:mysql://localhost:3306/hotel_management_db` | MySQL JDBC URL |
   | `DB_USERNAME` | `root` | MySQL username |
   | `DB_PASSWORD` | Your local MySQL password | MySQL password |
   | `PORT` | `8080` | Web server port (optional) |

   Do not commit real passwords or production credentials to GitHub.

4. Open the project in IntelliJ IDEA as a Maven project and run `HotelManagementApplication`, or use the Maven wrapper:

   **Windows:**

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   **macOS / Linux:**

   ```bash
   ./mvnw spring-boot:run
   ```

5. Open `http://localhost:8080` in your browser.

## Configuration reference

The application reads database settings from `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. The local defaults are intended only for development. Set `JPA_DDL_AUTO=validate` in production only after the production database schema has been created and checked. The default `update` setting is retained to avoid changing the current development workflow.

Optional settings:

- `JPA_DDL_AUTO` – Hibernate schema mode; defaults to `update`.
- `JPA_SHOW_SQL` – show SQL statements; defaults to `false`.
- `JPA_FORMAT_SQL` – format SQL output; defaults to `false`.
- `MAX_FILE_SIZE` – maximum uploaded file size; defaults to `5MB`.
- `MAX_REQUEST_SIZE` – maximum multipart request size; defaults to `6MB`.
- `TOMCAT_MAX_SWALLOW_SIZE` – Tomcat max-swallow size; defaults to `30MB`.

## Upload storage note

Uploaded hotel images, customer profile/cover images and private owner documents are stored under the runtime `uploads/` directory by the current application code. This directory is intentionally excluded from Git because it can contain private documents and user-uploaded content.

For production deployment, configure persistent file storage (a persistent disk or an object-storage service) and ensure private owner documents are not exposed through public static URLs. A temporary container filesystem may be cleared when the application restarts or redeploys.

## Deployment checklist

Before deploying:

- Create a production MySQL database and a dedicated database user.
- Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `PORT` in the hosting provider's environment settings.
- Prepare and verify the database schema before setting `JPA_DDL_AUTO=validate`.
- Configure persistent storage for uploaded files.
- Keep private owner documents outside public web access.
- Use HTTPS and review production security settings.
- Test registration, login, role permissions, hotel management, booking, cancellation and file uploads on the deployed site.

## Security

Never commit database passwords, API keys, private owner documents, customer uploads, production credentials or local environment files. The `.gitignore` file excludes the runtime `uploads/` directory and common local secret files.

## Project status

This repository is a work in progress. Features and deployment configuration should be verified against the latest application code before production use.
