# Winter Safe-Walk Check-In (Winter Hacks 2026)

A cloud dead-man's-switch web app for late-night winter commutes. Instead of relying on a phone with dying battery or poor signal to send an alert, the backend arms a cloud timer the moment a walk begins. If the commuter does not check in before the timer expires, trusted contacts are automatically alerted.

## Architecture & Tech Stack
- **Backend:** Java 17+, Spring Boot 3.4, Spring Data JPA, Spring Cloud AWS (SQS), AWS SDK v2 (EventBridge Scheduler, S3 Presigner, SES), PostgreSQL
- **Frontend:** React 19, Vite, Tailwind CSS v4, Web Audio API (`AudioContext`), `localStorage` offline queue with `Idempotency-Key`
- **Zero-Cost Local Dev:** Docker Compose with PostgreSQL 16 + LocalStack (SQS, S3, SES)

## Quick Start (Zero-Cost Local Mode)

1. **Start PostgreSQL & LocalStack:**
   ```bash
   docker compose up -d
   ```

2. **Run the Spring Boot Backend:**
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
   *(On Windows PowerShell: `.\mvnw.cmd spring-boot:run`)*

3. **Run the React Frontend:**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open [http://localhost:5173](http://localhost:5173).

## Switching to Real AWS Free Tier
Set `SPRING_PROFILES_ACTIVE=aws` and provide:
- `AWS_REGION` (e.g. `us-east-1`)
- `SAFEWALK_S3_BUCKET`
- `SAFEWALK_SQS_QUEUE_NAME`
- `SAFEWALK_SQS_QUEUE_ARN`
- `SAFEWALK_SCHEDULER_ROLE_ARN`
- `SAFEWALK_SES_FROM_EMAIL`
