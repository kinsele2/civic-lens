# Civic Lens

Irish local authority finance explorer — navigate public spending across all 31 local authorities, from national map to individual project level.

**Phase 1 scope:** Wicklow County Council, Roads category, real AFS + eTenders data.

---

## Prerequisites

- Java 17+
- Node 20+
- Docker Desktop

---

## Getting started

### 1. Environment setup

```bash
cp .env.example .env
```

Edit `.env` and set a Postgres password. The defaults work for local dev.

Also create the frontend env file:

```bash
echo "VITE_MAPBOX_TOKEN=<your_token>" > frontend/.env
```

Get a free Mapbox token at [mapbox.com](https://mapbox.com). Required for the map to render.

### 2. Start the database

```bash
docker compose up -d
```

### 3. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

Flyway migrations run automatically on startup. The database schema and seed data (Wicklow council, 8 categories) are applied on first run.

API available at: `http://localhost:8080/api`

### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend available at: `http://localhost:5173`

---

## Loading real data (Phase 1)

The app starts with an empty dataset. Three things are needed to see real data:

### Step 1 — AFS PDF (Wicklow annual spend figures)

Wicklow County Council publishes their Annual Financial Statements as PDFs. The backend extracts the figures automatically using PDFBox — no manual transcription needed.

**Get the PDF:**
Search for "Wicklow County Council Annual Financial Statements" on wicklow.ie under Finance > Publications, or search the Local Government Audit Service reports at lgaudit.ie.

**Save the PDF** to:

```
backend/src/main/resources/data/wicklow_afs.pdf
```

**Trigger ingestion:**

```bash
curl -X POST http://localhost:8080/api/jobs/afs-ingestion
```

The response returns immediately with a job execution ID:

```json
{ "jobName": "afsIngestionJob", "executionId": 1, "status": "STARTED" }
```

The parser reads the "Statement of Comprehensive Income" or "Summary Income and Expenditure" table from the PDF and loads the 8 service rows into the database. Figures must be text-based (not scanned images) — all modern Wicklow AFS PDFs qualify.

### Step 2 — eTenders contracts (Wicklow roads)

Query the TED Open Data API for Wicklow roads contracts (free, no auth required):

```
https://ted.europa.eu/api/v3.0/notices/search?q=COUNTRY[IE]+NUTS[IE062]+CPV[4523*]
```

If Wicklow roads data is sparse (below EU threshold), register at [etenders.gov.ie](https://etenders.gov.ie) for API access, or export CSV manually filtered to NUTS code IE062 and CPV prefix 4523.

Once data is available, trigger ingestion:

```bash
curl -X POST http://localhost:8080/api/jobs/etenders-ingestion
```

Then run the matching job to link contracts to AFS figures:

```bash
curl -X POST http://localhost:8080/api/jobs/matching
```

### Step 3 — OSi county boundaries (map layer)

Download the OSi National Statutory Boundaries GeoJSON from:

```
https://data.gov.ie/dataset/osi-national-statutory-boundaries
```

Save the file to:

```
frontend/public/counties.geojson
```

The map uses the `NUTS3` property to identify Wicklow (`IE062`). Verify the property name in the downloaded file — it may be `COUNTYNAME` or `NUTS3CODE` depending on the version.

---

## Verify end-to-end

Once all three data steps are complete:

```bash
# Check the API returns real projects
curl http://localhost:8080/api/councils/wicklow/categories/roads/projects | python3 -m json.tool

# Open the frontend
open http://localhost:5173
```

Click Wicklow on the map — the panel should show real road projects with awarded values from eTenders and actual spend from the AFS.

---

## Running tests

```bash
cd backend
./mvnw test
```

Tests use TestContainers (Docker required). 58 tests across unit and integration layers.

---

## Project structure

```
civic-lens/
├── docker-compose.yml          Postgres 16 + PostGIS
├── backend/                    Spring Boot 3.5, Java 17, Maven
│   └── src/main/java/ie/civiclens/
│       ├── batch/              AFS ingestion, eTenders ingestion, matching job
│       ├── controller/         REST endpoints
│       ├── model/              JPA entities
│       ├── repository/         Spring Data repositories
│       └── service/            Query logic
└── frontend/                   React 19, Vite, TypeScript, Tailwind, Mapbox GL JS
    └── src/
        ├── components/         MapView, DetailPanel
        ├── hooks/              useCouncilData
        └── types/              API response types
```
