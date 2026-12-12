# Recruiter Email Sending System (Java + Spring Boot + Angular)

A full-stack outreach system built with **Java 17 + Spring Boot 3** (backend) and **Angular 18** (frontend) to manage recruiter email lists, personalize applications with your resume (`Resume (1).pdf`), preview rendered emails, and send rate-limited batches via SMTP (e.g., Gmail).

## Features
- **Bulk Recruiter Importer**: Paste comma-, space-, or newline-separated emails (or upload `.txt`/`.csv`). Deduplicates automatically and auto-infers greeting names (`Hi Iti,`, `Hi Hiring Team,`) and company names (`at Q1tech.com`, or `"with your organization"` for Gmail/Outlook addresses).
- **Preloaded Seed List**: Includes the recruiter email list extracted from your uploaded sheet (`backend/src/main/resources/seed-recruiters.txt`), loaded automatically on first startup.
- **Template & Resume Manager**: Pre-configured with your **Java Developer (4 years)** email template and automatically picks up `Resume (1).pdf` from the workspace root (or lets you upload a new PDF/DOCX in the UI).
- **Live Preview & Test Email**: Preview how any email renders before sending, and send a single test email to your own inbox first.
- **Safe Rate-Limited Batch Sending + Dry-Run Mode**:
  - **Dry-Run Mode** is enabled by default so you can safely test importing, rendering, and batching without hitting external SMTP servers.
  - Configurable delay between emails (default `3 seconds`) and max batch size to avoid Gmail rate limits.
  - Real-time progress bar with Stop/Cancel support and full **Send History & Audit Logs**.
- **Zero-Setup Database (H2) + Optional MySQL**: Uses embedded file-based H2 (`backend/data/email_system_db`) by default, with an optional `mysql` profile (`backend/src/main/resources/application-mysql.yml`).

---

## Prerequisites

Install **Java 17+**, **Maven**, and **Node.js 18+ (npm)** if not already installed on Windows:

```powershell
winget install EclipseAdoptium.Temurin.17.JDK
winget install Apache.Maven
winget install OpenJS.NodeJS.LTS
```
*(Restart your terminal after installing so `java`, `mvn`, `node`, and `npm` are on your `PATH`.)*

---

## Quick Start

### 1. Start the Spring Boot Backend (port `8080`)
Double-click `start-backend.cmd` or run in PowerShell:
```powershell
.\start-backend.cmd
```
Or manually:
```powershell
cd backend
mvn spring-boot:run
```

To run backend unit tests:
```powershell
cd backend
mvn test
```

*(Optional MySQL mode: edit `backend/src/main/resources/application-mysql.yml` and run `mvn spring-boot:run "-Dspring-boot.run.profiles=mysql"`.)*

### 2. Start the Angular Frontend (port `4200`)
In a second terminal (or double-click `start-frontend.cmd`):
```powershell
.\start-frontend.cmd
```
Or manually:
```powershell
cd frontend
npm install
npm start
```

Then open **http://localhost:4200** in your browser.

---

## Gmail SMTP Setup (for Live Sending)
1. Go to **Google Account → Security** and enable **2-Step Verification**.
2. Create an **App Password** under Security → *App passwords*.
3. In the web app, open the **SMTP Settings** tab:
   - Host: `smtp.gmail.com`, Port: `587`, STARTTLS enabled
   - Username: `rajeshkumar76249@gmail.com`
   - App Password: your 16-character Gmail App Password
4. Click **Save Settings**, then **Test SMTP Connection**.
5. Uncheck **Dry-Run / Simulation Mode** and click **Save Settings** when you are ready to send real emails.

---

## API Endpoints Overview
- `GET /api/recruiters` — List/filter/search recruiter contacts
- `POST /api/recruiters/bulk-import` — Extract & deduplicate emails from raw text
- `POST /api/recruiters/import-sample` — Re-import `seed-recruiters.txt`
- `PUT /api/recruiters/{id}` — Edit greeting name, company, email, or status
- `GET /api/template`, `PUT /api/template`, `POST /api/template/preview` — Manage & preview template
- `GET /api/resume`, `POST /api/resume/upload` — Inspect or replace attached resume
- `GET /api/smtp`, `PUT /api/smtp`, `POST /api/smtp/test-connection` — Configure & verify SMTP
- `POST /api/campaign/send-test`, `POST /api/campaign/send-batch`, `GET /api/campaign/progress`, `POST /api/campaign/cancel`, `GET /api/campaign/logs`
