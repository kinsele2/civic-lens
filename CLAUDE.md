# Civic Lens — Project Context for Claude Code

## What This Is

Civic Lens is an Irish local authority finance explorer — a civic transparency tool that lets
citizens navigate public spending across all 31 local authorities in Ireland, from a national
map entry point down to individual project level, with budget vs actual spend comparison
sourced from real public data.

The core insight driving the project: the data to build this already exists publicly across
three sources (council Annual Financial Statements, eTenders contract award notices, and
C&AG annual reports), but nobody has joined them into a single coherent interface. Civic
Lens does that.

A fully working HTML/JS POC was designed and iterated in Claude.ai prior to this
implementation phase. The POC demonstrates the complete UX flow and data model. The
implementation phase builds the real application on top of that foundation.

---

## Design Principles

These are non-negotiable and must be maintained throughout implementation.

**Apple Maps aesthetic.** The map is the UI. On load, the entire viewport is Ireland — clean,
dark, uncluttered. Nothing competes with the map for attention. Controls are minimal and
contextual, appearing only when relevant.

**Content is the interface.** No decorative chrome. No sidebars full of options. The data
itself, presented clearly, is the product. Every pixel should earn its place.

**Immediate familiarity.** A user who has never seen the app should understand how to use it
within three seconds, because it follows the same interaction patterns as Apple Maps and
Google Maps — tap a region, get detail, drill deeper, swipe back.

**Mobile-first.** The primary interaction model on mobile is: full-screen map → tap council →
bottom sheet slides up → drag to expand → drill to categories → drill to projects. Desktop
shows the panel alongside the map. Both are first-class experiences.

**Minimalist colour language.** Dark background (#0a0a0f), restrained use of accent blue
(#4a9eff), red (#ff5857) for overruns, green (#34c27a) for on/under budget, amber (#f5a623)
for minor variance. These colours carry meaning — they should not be used decoratively.

**Data source transparency.** Every figure shown in the app is attributed to its source
(eTenders reference, AFS page number, C&AG report). Users must always be able to trace a
number back to its origin.

---

## Confirmed Tech Stack

### Frontend
- **React** (Vite scaffold)
- **Mapbox GL JS** — vector tile map rendering, custom dark style, OSi GeoJSON county
  boundaries. This replaces the SVG map used in the POC and gives the premium Apple Maps
  feel for the production version.
- **Tailwind CSS** — utility classes only, no component libraries initially
- **react-spring-bottom-sheet** — mobile bottom sheet interaction pattern

### Backend
- **Java Spring Boot** — REST API, data ingestion pipeline, cross-reference logic
- **Postgres + PostGIS** — primary data store with spatial query support
- **Spring Batch** — for scheduled ingestion jobs (AFS, eTenders sync)
- **Apache PDFBox 3.x** — PDF text extraction for AFS ingestion (all 31 councils publish
  PDFs only; no structured CSV source exists on data.gov.ie)

### Infrastructure
- Containerised from day one (Docker Compose for local dev)
- Kubernetes-ready structure (aligns with existing Mastercard deployment experience)
- Local dev: Postgres via Docker Compose, React on Vite dev server, Spring Boot via mvnw

---

## Data Sources

### 1. Council websites / Local Government Audit Service — Annual Financial Statements (AFS)
- **What it provides:** Actual spend per council, per category, per year. This is the
  "actual" figure in every budget vs actual comparison.
- **Format:** PDF only. Despite what data.gov.ie's CKAN API might suggest, no structured
  CSV/Excel AFS data exists on data.gov.ie for individual councils. Each council publishes
  its AFS as a PDF on its own website. The Local Government Audit Service (lgaudit.ie) also
  holds audited versions.
- **Granularity:** Council level, category level (Housing, Roads, Water, Environment etc.)
  Not project level — project-level actuals require cross-referencing with eTenders.
- **Update frequency:** Annual (typically 12–18 months in arrears)
- **PDF structure:** All 31 councils use the same Department of Housing prescribed format.
  The relevant table is "Statement of Comprehensive Income" (sometimes "Summary Income and
  Expenditure Account"), appearing within the first few pages. Rows map directly to our
  category slugs via `AfsCategoryMapper`.
- **Phase 1 approach:** Download the Wicklow AFS PDF from wicklow.ie or lgaudit.ie and
  place at `backend/src/main/resources/data/wicklow_afs.pdf`. The `AfsIngestionJob` uses
  Apache PDFBox with a parser strategy pattern to extract figures — no manual data entry.
- **Phase 2 approach:** Same job, same parsers. One PDF per council per year. Because the
  format is prescribed and standardised, the `StandardAfsParser` handles all modern PDFs.
  A separate parser implementation is added only when format variation is encountered for
  a specific council/year combination.

### 2. eTenders / OGP Open Data — Contract Award Notices

There are two distinct data sources at different coverage levels. The OGP CSV is the
primary source; the TED API is supplementary for EU-threshold notices only.

#### 2a. OGP National CSV (primary — all contracts ≥€25K)
- **What it provides:** All Irish public procurement contract awards from January 2013
  to present, covering every contracting authority, every CPV category, both national
  and EU-threshold contracts.
- **Source:** Office of Government Procurement, published quarterly on data.gov.ie
- **CSV URL:** `https://assets.gov.ie/static/documents/7ba65f1b/Public_Procurement_Opendata_Dataset.csv`
- **CKAN dataset ID:** `b0204c93-f54f-4ab0-8c50-0a77ff79a1fa`
- **Update frequency:** Quarterly
- **Key columns (confirmed from live data):**
  ```
  Tender ID                       — unique notice identifier
  Contracting Authority           — council / buyer name (filter by this)
  Tender/Contract Name            — project title
  Main Cpv Code                   — primary CPV code
  Main Cpv Code Description       — CPV description
  Additional CPV Codes on CFT     — semicolon-separated
  Spend Category                  — high-level spend bucket
  Contract Type                   — Works / Services / Supplies
  Threshold Level                 — "National" or "EU" (key: National = below TED threshold)
  Notice Estimated Value (€)      — estimated value at tender stage
  Awarded Value (€)               — actual awarded amount
  Award Published                 — award date (null = not yet awarded — filter non-null)
  Contract Start Date
  Contract End Date
  Contract Duration (Months)
  Awarded Suppliers               — contractor name
  No of Bids Received
  No of SMEs Bids Received        — post-Circular 05/2023 only
  No of Awarded SMEs
  TED Notice Link                 — link to TED for EU-threshold contracts
  Platform                        — "ED Platform" = eTenders.gov.ie
  ```
- **Why this supersedes the TED API approach:** The OGP CSV includes *all* contracts
  (National + EU threshold), so it renders the TED API redundant for Irish councils.
  Where a contract also appears on TED, the CSV includes the TED notice link.
  For Wicklow roads, TED returned 27 notices; the OGP CSV will return far more because
  it includes the majority of roads spending that falls below the EU works threshold.
- **Ingestion approach:** Spring Batch job (`EtendersNationalIngestionJob`) that:
  1. Downloads the CSV using a `ResourceItemReader` or HTTP client
  2. Filters rows where `Award Published` is non-empty and `Contracting Authority`
     matches the target council (exact or contains match)
  3. Maps `Awarded Value (€)` → `awardedAmount`, `Main Cpv Code` → CPV lookup, etc.
  4. De-duplicates on `Tender ID` (replaces `etendersNoticeId` as the unique key)
  5. Runs quarterly (scheduled Spring Batch trigger)
- **Filtering for relevant contracts:** `Award Published` not blank AND
  `Awarded Value (€)` > 0. Optionally filter `Threshold Level = "National"` to
  ingest only below-EU-threshold contracts (avoiding duplication with any retained TED job).

#### 2b. TED Open Data API (secondary — EU-threshold only, real-time)
- **What it provides:** EU Official Journal contract award notices above EU thresholds
  (~€5.35M for works, ~€214K for services). Real-time API, richer structured data per
  notice than the CSV, but covers only a small fraction of Irish council contracts.
- **API:** `POST https://api.ted.europa.eu/v3/notices/search`
- **Query syntax:** `buyer-name ~ "Wicklow County Council"` with `fields` selection
- **Status:** `EtendersIngestionJob` already built and operational using this API.
  Returns 27 award notices for Wicklow. This job should be **retired** once the OGP CSV
  ingestion job is built, as the CSV is a superset of TED data for Irish councils.
- **CPV codes relevant to roads:** 4523xxxx range
  - 45233140 — Road surfacing works
  - 45233162 — Cycle path construction
  - 45221100 — Bridge construction
  - 45232130 — Storm drain construction
- **Threshold:** EU works threshold ~€5.35M; services ~€214K
- **SME flag:** Available on contracts post-July 2024 only.

### 3. C&AG — Comptroller and Auditor General Annual Reports
- **What it provides:** Authoritative identification of significant overruns, abandoned
  projects, non-compliant procurement, and sunk costs on projects that never completed.
  This is the primary source for the "sunk cost" category — spend on projects that were
  abandoned before any physical work took place.
- **Format:** PDF, published annually at gov.ie
- **Extraction approach:** PDF text extraction (Apache PDFBox in Spring Boot) targeting
  known section structures. Key sections: "Local Authorities", "Value for Money",
  "Examination of Specific Projects".
- **Integration:** C&AG findings are cross-referenced against eTenders records to flag
  specific contracts. Where a C&AG reference exists, it is shown as an attribution badge
  on the project card in the UI.
- **Limitation:** Retrospective and selective — covers significant cases only, not
  comprehensive project-level tracking.

---

## Data Model

Core entities. Expand as the ingestion pipeline reveals the real data structure.

```
Council
  id, name, nuts_code, population, geojson_boundary_ref

Category
  id, name, cpv_prefix, icon, colour_hex

AnnualFinancialStatement
  id, council_id, year, category_id, budgeted_amount, actual_amount, source_ref

ContractAward (from eTenders)
  id, council_id, category_id, etenders_notice_id,
  title, description, contractor_name, company_reg,
  awarded_amount, award_date, start_date, planned_end_date,
  bids_received, lowest_bid, highest_bid, cpv_codes[], is_sme,
  status (active | complete | overrun | planned | abandoned)

ActualSpend (cross-referenced)
  id, contract_award_id, actual_amount, actual_end_date,
  variance_amount, variance_pct, source_ref, source_type (etenders | afs | cag)

Contractor
  id, name, company_reg, total_awarded, total_projects,
  overrun_count, cro_ref

CagFlag
  id, contract_award_id, cag_report_year, cag_page_ref, description, flag_type
  (overrun | abandoned | non_compliant | sunk_cost)
```

### The Key Join Problem
Matching an eTenders contract award to its corresponding AFS line item is the central
data engineering challenge. A council may award a roads contract in eTenders under one
description and record the spend in the AFS under a different budget heading, or split
across multiple headings. The join strategy:

1. Match by council + year + CPV-to-category mapping (broad match)
2. Refine by awarded amount proximity (within 15% tolerance)
3. Flag unmatched records for manual review
4. Store match confidence score on ActualSpend record

This matching logic lives in a dedicated Spring Batch job, not in the API layer.

---

## Known Data Gaps and How to Handle Them

### Sunk Costs / Abandoned Projects
Preliminary spend on projects that never broke ground (feasibility studies, planning
consultants, legal costs, environmental assessments) is the least visible category in
Irish public procurement data. It does not appear as a discrete eTenders record because
much of it is commissioned through framework agreements or below-threshold direct awards.

Sources to cross-reference:
- AFS "preliminary and general" expenditure line (aggregated, not project-named)
- eTenders cancellation notices (only captures post-advertisement abandonment)
- C&AG reports (named cases only, retrospective)

In the UI, these are surfaced in a dedicated **Sunk Cost** category alongside the standard
AFS categories, populated from C&AG extracts and AFS write-off line items.

### Pre-2014 Data
eTenders contract award publication only became mandatory from August 2014. Historical
projects before this date will have AFS actuals but no corresponding eTenders record.
Handle gracefully — show AFS data without the eTenders enrichment layer, flagged as
"pre-2014, limited procurement data available".

### Completion Dates
eTenders provides planned duration but not actual completion date. Sources for actual
completion:
- Planning register commencement/completion certificates (scrape-able)
- Council meeting minutes (increasingly machine-readable PDFs)
- C&AG reports for flagged cases

Where actual completion date is unavailable, show planned end date with a "planned"
indicator rather than leaving the field empty.

---

## UX Flow (Implementation Reference)

### Desktop
```
Map (full left panel) | Detail Panel (340px right)
                      |
     [All Councils]   | [Council selected]
                      |   Header: name, budgeted, actual, variance, per-capita
     Hover: tooltip   |   Variance summary pills: over / on / under
     with council     |   Tab bar: Accounts | Top Contractors
     name + variance  |
                      |   Accounts tab:
     Click: opens     |     Category rows with dual spend bars
     detail panel     |     Click category → project list
                      |
                      |   Top Contractors tab:
                      |     National summary chips
                      |     Ranked contractor cards (by awarded value)
                      |     Each card: awarded vs actual bars, overrun record,
                      |     project breakdown
                      |
                      |   [Category selected]
                      |     Back button → council
                      |     Variance summary pills
                      |     Search input
                      |     Filter row: All | Over budget | On budget | Under
                      |     Project cards:
                      |       Name, source badge (eTenders | AFS | C&AG)
                      |       Contractor, CPV, start, planned end, actual end
                      |       Awarded vs actual comparison bars
                      |       Delta badge with % variance
                      |       C&AG flag if applicable
```

### Mobile
```
Full screen map
  ↓ tap county
Bottom sheet (peek at 30% height)
  Council name + headline variance figure
  ↓ drag up to 60%
  Category list with spend bars
  ↓ tap category
  Project list (sheet goes to 90%)
  Search + filter controls
  Project cards (scrollable)
  ↓ swipe down
  Returns to county view
```

---

## Phased Implementation Plan

### Phase 1 — Data Spike (Start Here)
**Goal:** Prove the data pipeline works end to end for one council before scaling.

**Status: COMPLETE.**

Completed:
- React + Vite + TypeScript + Tailwind + Mapbox GL JS frontend scaffolded
- Spring Boot 3.5 + Postgres via Docker Compose scaffolded
- Flyway schema (V1–V8): all tables created, Wicklow council and 8 categories seeded
- `AfsRowProcessor` + `AfsCategoryMapper` + `MatchConfidenceCalculator` — core batch logic built and tested
- `AfsIngestionJobConfig` (Spring Batch) — job wired with `PdfAfsItemReader` reading `data/wicklow_afs.pdf`
- `AfsParser` interface + `StandardAfsParser` (PDFBox) + `AfsParserRegistry` — Strategy pattern for multi-council PDF parsing
- `PdfAfsItemReader` — lazy PDF loading; parses on first `read()` call so context loads without the PDF present
- `AfsEtendersMatchingJob` (Spring Batch) — matches contracts to AFS with confidence scoring
- `GET /api/councils/{slug}/categories/{category}/projects` — live, returns valid JSON
- `POST /api/jobs/{jobSlug}` — `JobController` triggers `afs-ingestion`, `etenders-ingestion`, `matching` jobs; returns 202 with executionId
- Mapbox map of Ireland with all 31 counties (OSi GeoJSON reprojected WGS84); Wicklow selectable
- Detail panel: AFS 2023 actual figures + TED contract cards for Wicklow roads
- 69 unit and integration tests passing
- Wicklow AFS 2023 PDF ingested — 8 categories, real figures (e.g. Roads €30.6M gross expenditure)
- `EtendersIngestionJob` (TED API) — operational, 27 Wicklow award notices loaded
- Matching job operational (no year overlap between 2023 AFS and 2024–2026 TED contracts yet)

**Known limitations carried into Phase 2:**
- AFS `budgeted_amount` stores gross expenditure as a placeholder (same as actual). Real adopted
  estimates require parsing AFS Note 16 — not yet implemented. UI detects and shows "Budget: pending".
- `EtendersIngestionJob` uses TED API (EU-threshold only). The OGP national CSV (see Data Source 2a)
  will replace this in Phase 2A, giving full coverage of all Wicklow contracts ≥€25K.
- OSi GeoJSON simplified to 9.8MB (every 4th coordinate kept) — sufficient for Phase 1.

**Success criterion:** ✓ Clicking Wicklow on the map shows real road projects with real
awarded values from eTenders and real actual spend from the AFS.

### Phase 2 — Full Product (complete UX + all 31 councils)

**Part A — Complete the UX for Wicklow before scaling**

The current detail panel shows roads projects only. This part completes the full UX
as specified, still against Wicklow data:
- All 8 AFS categories visible in the detail panel (not just roads)
- Category rows with dual spend bars → click to drill into project list
- Tab bar: Accounts | Top Contractors
- Top Contractors tab: ranked contractor cards with awarded vs actual bars
- Search input and filter row (All | Over budget | On budget | Under) on project list
- Variance summary pills (over / on / under count) at council and category level
- Per-capita spend in council header
- Mobile bottom sheet (react-spring-bottom-sheet): peek → category list → project list
- `Contractor` entity, aggregation queries, and contractor endpoints

**Part A also includes — Replace TED API with OGP National CSV**

Before scaling to 31 councils, replace the current `EtendersIngestionJob` (TED API, 27 notices)
with a new `EtendersNationalIngestionJob` that ingests the OGP quarterly CSV. This gives
complete contract coverage for Wicklow (all contracts ≥€25K, not just EU-threshold):
- New Spring Batch job: `EtendersNationalIngestionJob`
- Reader: downloads `Public_Procurement_Opendata_Dataset.csv` from assets.gov.ie
- Filter: `Award Published` non-empty AND `Contracting Authority` matches council name
- Map: `Tender ID` → `etendersNoticeId`, `Awarded Value (€)` → `awardedAmount`,
  `Main Cpv Code` → CPV lookup, `Awarded Suppliers` → `contractorName`, etc.
- Retire the TED `EtendersIngestionJob` once the CSV job is validated
- Add `POST /api/jobs/etenders-national` to `JobController`

**Part B — Scale to all 31 councils**

Once the full UX is proven against Wicklow:
- Seed all 31 councils in the database (Flyway migration)
- Expand AFS PDF ingestion to all 31 councils (one PDF per council; same `StandardAfsParser`)
- The OGP CSV already contains all 31 councils — no per-council configuration needed,
  just filter by `Contracting Authority` for each council name
- All counties interactive on the map (not just Wicklow)
- Cross-council comparison: map colour coded by variance, hover tooltips with headline figure
- Scheduled Spring Batch jobs: OGP CSV quarterly (Spring `@Scheduled`), AFS annually
- PostGIS spatial queries for boundary rendering (replaces client-side GeoJSON at scale)

### Phase 3 — Enrichment Layer
- C&AG PDF extraction pipeline (Apache PDFBox — same approach as AFS, different table structure)
- `CagFlag` entity: flag specific contracts with overrun / abandoned / non-compliant / sunk_cost
- Sunk cost category populated from C&AG extracts and AFS write-off line items
- C&AG attribution badge on project cards in the UI
- CRO cross-reference for contractor company profiles (company number → CRO lookup)
- Planning register integration for actual completion dates
- SME flag enrichment for post-July 2024 contracts

---

## Local Dev Setup (Target)

```bash
# Prerequisites: Java 17+, Node 20+, Docker Desktop

# Start Postgres
docker compose up -d

# Run Spring Boot
./mvnw spring-boot:run

# Run React frontend
cd frontend && npm run dev

# App available at:
# Frontend: http://localhost:5173
# API:      http://localhost:8080/api
# DB:       localhost:5432/civiclens
```

---

## Key Reference URLs

- AFS PDFs — search "[Council name] Annual Financial Statements" on council website or lgaudit.ie
- OGP National CSV (all Irish contracts ≥€25K): `https://assets.gov.ie/static/documents/7ba65f1b/Public_Procurement_Opendata_Dataset.csv`
- OGP CSV CKAN package: `https://data.gov.ie/dataset/b0204c93-f54f-4ab0-8c50-0a77ff79a1fa`
- TED Open Data API (EU-threshold only, secondary): `https://api.ted.europa.eu/v3/notices/search`
- eTenders platform (browse notices): `https://www.etenders.gov.ie`
- OSi boundary data: `https://data.gov.ie/dataset/osi-national-statutory-boundaries`
- C&AG reports: `https://www.audit.gov.ie/en/find-report/`
- data.gov.ie CKAN API: `https://data.gov.ie/api/3/action/`

---

## What Has Already Been Built

### HTML/JS POC (Claude.ai — reference only)
A fully interactive proof-of-concept demonstrating the complete UX with mock data:
- SVG map of all 31 councils with overrun colour indicators
- Council → category → project drill-down flow
- Budget vs actual comparison bars, source attribution, contractor data
- Top 5 contractors tab, filter row, variance summary pills

The POC data model and visual design language directly inform the production implementation.

### Production implementation (this repo)

**Infrastructure**
- Git repository, Docker Compose (postgis/postgis:16-3.4), `.env` configuration
- Spring Boot 3.5 (Java 17, Maven) at `backend/`
- React 19 + Vite + TypeScript + Tailwind CSS + Mapbox GL JS at `frontend/`

**Backend — `backend/src/main/java/ie/civiclens/`**
- JPA entities: `Council`, `Category`, `AnnualFinancialStatement`, `ContractAward`, `ActualSpend`
- Spring Data repositories for all entities
- Flyway migrations V1–V7: full schema + Wicklow council + 8 AFS categories seeded
- `AfsCategoryMapper` — maps AFS PDF service labels to category slugs
- `AfsRow` — shared data contract between PDF reader and row processor
- `AfsRowProcessor` — ItemProcessor: resolves council/category, parses amounts
- `AfsIngestionJobConfig` — Spring Batch job (PDF reader pending; CSV reader placeholder exists)
- `MatchConfidenceCalculator` — 0–1.0 confidence score with 15% tolerance
- `MatchingJobConfig` — Spring Batch job linking ContractAwards to AFS records
- `ProjectQueryService` + `ProjectController` — `GET /api/councils/{slug}/categories/{category}/projects`
- CORS configured for `localhost:5173`

**Frontend — `frontend/src/`**
- `MapView.tsx` — Mapbox GL JS, dark-v11 style, Ireland centered, loads `counties.geojson`
- `DetailPanel.tsx` — 340px right panel, AFS comparison bars, project cards with variance badges
- `useCouncilData` hook — fetches from backend API with loading/error states
- Types in `types/api.ts` matching backend DTO

**Tests**
- 36 passing tests: `AfsCategoryMapperTest` (13), `AfsRowProcessorTest` (5),
  `MatchConfidenceCalculatorTest` (13), `ProjectControllerTest` (4),
  `CivicLensApplicationTests` (1, TestContainers integration)

**API verified working**
- `GET /api/councils/wicklow/categories/roads/projects` returns valid JSON
- Flyway migrations apply cleanly on startup against a fresh Postgres instance
