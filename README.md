<div align="center">

<img src="Frontend/public/favicon.svg" alt="Agarly logo" width="64" height="64" />

# Agarly

**Local Peer-to-Peer Rental Marketplace**

Peer-to-peer item rental platform built with PostgreSQL, Spring Boot 4, and Angular 21.

<p>
  <img src="https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Java-21+-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21+" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 4.0" />
  <img src="https://img.shields.io/badge/Angular-21-DD0031?style=flat-square&logo=angular&logoColor=white" alt="Angular 21" />
  <img src="https://img.shields.io/badge/Tailwind%20CSS-3-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white" alt="Tailwind CSS" />
  <img src="https://img.shields.io/badge/Leaflet-1.9-199900?style=flat-square&logo=leaflet&logoColor=white" alt="Leaflet" />
</p>

<p>
  <a href="#screenshots">Screenshots</a> ·
  <a href="#architecture-and-stack">Architecture</a> ·
  <a href="#core-workflows">Workflows</a> ·
  <a href="#quick-start">Quick start</a> ·
  <a href="#api-overview">API</a> ·
  <a href="#verification">Verification</a>
</p>

</div>

Owners list idle tools, electronics, and household gear with daily or hourly pricing in EGP, pickup coordinates, and uploaded photos. Admins review new listings and item requests before they appear in public search. Borrowers filter nearby items by category, price, and distance radius, book date or hour slots, pay via internal wallet or Paymob checkout, and confirm returns. Live notifications push to open browser sessions over Server-Sent Events (`/event-stream`).

## Screenshots

End-to-end walkthrough from sign-in through discovery, booking, wallet settlement, owner tools, and admin moderation.

### Authentication & Discovery

| Login | Home Feed |
| :---: | :---: |
| ![Login](docs/screenshots/01-login.png) | ![Home Feed](docs/screenshots/02-home.png) |

| Search & Filters | Item Details |
| :---: | :---: |
| ![Search Results](docs/screenshots/03-search.png) | ![Item Details](docs/screenshots/04-item-details.png) |

### Booking & Payment Flow

| Confirm Booking | Payment Options |
| :---: | :---: |
| ![Book Item](docs/screenshots/05-book-item.png) | ![Payment](docs/screenshots/06-payment.png) |

| Payment Complete | Dashboard |
| :---: | :---: |
| ![Payment Complete](docs/screenshots/07-payment-complete.png) | ![Dashboard](docs/screenshots/08-dashboard.png) |

### Listings, Requests & Profile

| Add Listing | Community Requests |
| :---: | :---: |
| ![Add Item](docs/screenshots/09-add-item.png) | ![Requests](docs/screenshots/10-requests.png) |

| Profile & Achievements |
| :---: |
| ![Profile](docs/screenshots/11-profile.png) |

### Admin Portal

| Admin Login | Admin Dashboard |
| :---: | :---: |
| ![Admin Login](docs/screenshots/12-admin-login.png) | ![Admin Dashboard](docs/screenshots/13-admin-dashboard.png) |

| Pending Moderation |
| :---: |
| ![Admin Moderation](docs/screenshots/14-admin-moderation.png) |


## Architecture and stack

The Angular 21 client talks to one Spring Boot 4.0 backend over stateless JWT-authenticated REST calls and an SSE notification stream (`/event-stream`). Spring Data JPA persists domain entities in PostgreSQL through HikariCP with `@EntityGraph` fetch graphs, while uploaded item and avatar images are validated and stored on disk by `ImageStorageService`.

| Layer | Technology |
| :--- | :--- |
| Database | PostgreSQL (Spring Data JPA / Hibernate, HikariCP pool, `@EntityGraph` fetch plans) |
| Backend | Java 21+, Spring Boot 4.0, Spring Security (JWT + Google ID token verification), SSE (`/event-stream`), RestClient (Paymob) |
| Frontend | Angular 21 (standalone components, signals), Tailwind CSS, Leaflet 1.9.4 + OpenStreetMap, `lucide-angular` |
| Payments & mail | Paymob Sandbox (Card, Wallet, Fawry, `HmacSHA512` webhooks), Jakarta Mail (SMTP / Mailpit) |

<details>
<summary>Repository layout</summary>

```text
Agarly/
├── Backend/        Spring Boot 4.0 REST API, JWT security, Paymob client, unit tests
│   ├── src/main/   Controllers, JPA models/repos, services, filters, GlobalExceptionHandler
│   └── src/test/   Paymob HMAC/client, ImageStorageService, and exception handler tests
├── Frontend/       Angular 21 SPA, Tailwind theme tokens, Leaflet map components, public icons
├── .env.example    Template for database, JWT, Google OAuth, SMTP, and Paymob variables
└── .gitignore      Excludes .env, uploads, build targets, and IDE files
```

</details>

## Core workflows

### Listings, requests, and booking lifecycle

- Owners submit listings in three steps (details, map coordinates, and up to six photos). New items start in `PENDING` status and require admin approval before entering `/items/feed` and `/items/search`. Only `PENDING` listings can be edited by the owner.
- Borrowers who cannot find a needed item post an `ItemRequest` (`/item-requests`) so owners can send matching `Offer` replies (`/offers`).
- A booking starts in `AWAITING_PAYMENT`, moves to `PENDING` upon settlement, progresses through `APPROVED` and `ACTIVE`, and completes after return confirmation (`COMPLETED`). Both participants can submit item and user reviews (`/reviews`) and earn profile achievements (`/api/achievements`).

### Payments and webhooks

- `POST /payments/initiate` settles rentals either directly from the borrower's `INTERNAL_WALLET` balance or via external Paymob sandbox channels (`CARD`, mobile `WALLET`, and `FAWRY`) using integer piaster arithmetic (`BigDecimal` scaled by 100).
- `POST /payments/webhook` authenticates incoming Paymob callbacks in `PaymobHmacVerifier` with `HmacSHA512` and constant-time digest comparison (`MessageDigest.isEqual`), records `Transaction` ledger entries, updates `Booking` state inside a database transaction, and emits SSE events after commit.
- `GET /payments/verify` reads the persisted transaction status in PostgreSQL instead of trusting redirect query parameters.

### Real-time events and account security

- Passwords use BCrypt (`strength = 12`). JWT tokens carry an explicit `role` claim (`USER` or `ADMIN`) so `JwtFilter` resolves the caller against the right table on each request.
- Email OTP codes expire and require verification (`POST /register/verify`) before the account receives a verified badge; OTPs and tokens are never returned in API JSON responses or logs.
- `EventController` keeps an SSE connection open per user (`/event-stream`) to deliver instant booking updates, moderation outcomes, and forced logouts when an admin bans an account.

## Quick start

Prerequisites: PostgreSQL (local instance or hosted Postgres such as Supabase), Java 21+, Node.js 20+, and npm.

### 1. Environment variables

```bash
cp .env.example .env
```

Edit `.env` before starting the backend:

| Variable | Purpose |
| :--- | :--- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL JDBC URL (add `?sslmode=require` for managed cloud DBs like Supabase) |
| `JWT_SECRET` | Base64-encoded secret of at least 32 bytes (`openssl rand -base64 32`) |
| `APP_FRONTEND_URL`, `APP_BACKEND_URL` | Allowed CORS origin (`http://localhost:4200`) and public backend URL for webhooks |
| `GOOGLE_CLIENT_ID` | Optional Google OAuth client ID for Google Sign-In (leave empty to disable) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP settings (defaults target local Mailpit on `localhost:1025`) |
| `PAYMOB_*` | Paymob sandbox API key, HMAC secret, iframe ID, and integration IDs |

### 2. Backend server

```bash
cd Backend
./mvnw spring-boot:run
```

`application.properties` loads `../.env` automatically (`DB_URL` defaults to `jdbc:postgresql://localhost:5432/agarly`, Hibernate `ddl-auto` defaults to `update`). The server listens on `http://localhost:8080`.

Admin sign-in (`/admin-login`) authenticates against the `admin` table; admin registration (`/account/Admin-register`) is restricted to existing administrators.

### 3. Frontend

```bash
cd Frontend
npm ci
npm start          # http://localhost:4200
```

Development builds read `Frontend/src/environments/environment.ts` (`apiUrl: 'http://localhost:8080'`). Update `environment.ts` (and `environment.prod.ts` before `npm run build`) if your backend runs on another host or ngrok tunnel.

## API overview

| Area | Endpoints |
| :--- | :--- |
| Public auth & verification | `POST /account/register`, `POST /account/login`, `POST /account/gAuth`, `POST /account/Admin-login`, `POST /register/verify`, `POST /register/resend-otp` |
| Public reads & webhook | `GET /users/{id}`, `GET /users/{id}/items`, `GET /uploads/**`, `POST /payments/webhook` |
| Items, search & uploads | `GET /items/feed`, `GET /items/search`, `POST /api/items`, `PUT /api/items/{id}`, `DELETE /api/items/{id}`, `POST /api/items/{id}/return`, `POST /api/images/upload` |
| Requests, offers & bookings | `GET /item-requests`, `POST /item-requests`, `POST /offers/request/{requestId}`, `PATCH /offers/{offerId}/status`, `POST /bookings`, `PUT /bookings/{id}/status`, `GET /bookings`, `GET /bookings/sent` |
| Payments, profile & support | `POST /payments/initiate`, `GET /payments/verify`, `GET /payments/history`, `GET /users/profile`, `PUT /users/profile`, `PATCH /users/password`, `GET /api/user/preferences`, `POST /support/tickets`, `GET /support/tickets` |
| Admin (`ROLE_ADMIN`) | `GET /admin/stats`, `GET /admin/users`, `PUT /admin/users/{id}/ban`, `PUT /admin/users/{id}/unban`, `PUT /admin/items/{id}/approve`, `PUT /admin/items/{id}/reject`, `GET /admin/tickets`, `PUT /admin/tickets/{id}/close` |
| Events | `GET /event-stream` (`text/event-stream`) |

## Verification

```bash
# Backend unit tests (achievements, Paymob HMAC & client, image validation, error handler; no DB required)
cd Backend && ./mvnw test -Dtest=AchievementServiceTest,PaymobHmacVerifierTest,PaymobClientTest,ImageStorageServiceTest,GlobalExceptionHandlerTest

# Full backend test suite (includes Spring Boot context load; requires .env and Postgres)
cd Backend && ./mvnw test

# Frontend production build check
cd Frontend && npm run build
```
