# ShelfMind — Open-Access Digital Library & Semantic Discovery Platform

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.2-4338ca)](https://github.com/spring-projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-059669?logo=openjdk)](https://openjdk.org/projects/jdk/21/)
[![Angular](https://img.shields.io/badge/Angular-22-4338ca?logo=angular)](https://angular.dev/)

**ShelfMind** is a full-stack digital reading room and semantic library platform built around **royalty-free books with free digital PDFs** (Public Domain classics and Creative Commons open editions). It combines an archival Angular reading interface, Apache PDFBox streaming/indexing, PostgreSQL persistence, Qdrant semantic search, a streaming Google Gemini AI librarian, and an MCP server.

## Highlights

- **Curated Royalty-Free Catalog (16 Open-Access Editions)**: Seeded via Flyway (`V7`) with verified Public Domain classics (*Frankenstein*, *Pride and Prejudice*, *Relativity*, *The Adventures of Sherlock Holmes*, *Meditations*, *Flatland*, *On the Origin of Species*, *The Time Machine*, *The Art of War*, *Leaves of Grass*) and Creative Commons / open textbooks (*Pro Git*, *Think Python*, *Eloquent JavaScript*, *SICP*, *Operating Systems: Three Easy Pieces*, *The Nature of Code*).
- **Built-In Digital PDF Reading Room & Upload Engine**:
  - Streams bundled and user-uploaded `.pdf` editions natively at `/books/:id/read` via `GET /api/v1/books/{id}/pdf` (`inline` preview or `?download=true` attachment with download tracking).
  - Validates uploaded PDFs (`%PDF-` signature + Apache PDFBox parsing), auto-detects page counts, and extracts opening pages to enrich Qdrant semantic vectors.
- **Industry-Standard REST Architecture (`/api/v1/**`)**:
  - Multi-facet catalog filtering (`search`, `genre`, `licenseType`, `availableOnly`, `hasPdf`), strict sort allowlisting, library KPI stats, genre facets, and personal shelf bookmarks.
  - Owner-enforced `PUT`/`DELETE` access control, Bean Validation (`@Valid`), and RFC 7807 `ProblemDetail` error responses.
- **AI Librarian & MCP Server**:
  - Streaming SSE AI assistant (`GET /api/v1/ai/books/ask/stream`) and structured `POST /api/v1/ai/books/ask` backed by read-only `BookTools`, Qdrant vector search, Google Gemini (`gemini-2.0-flash` + `text-embedding-004`), response caching, and per-user/per-IP daily quotas.
  - Stateless streamable HTTP **MCP server** at `POST /mcp` (`shelfmind-library`), bearer-token protected (`MCP_API_TOKEN`) and rate limited.
- **Archival Indigo & Sage Reading UI**:
  - Light-first alabaster paper theme with midnight slate dark mode, custom geometric SVG book jackets, `Newsreader` + `Plus Jakarta Sans` + `JetBrains Mono` self-hosted fonts, slide-over AI Librarian drawer, and **My Shelf** workspace (bookmarks, active loans, history, and contributions).

## Architecture

```mermaid
flowchart TB
    subgraph Clients
        direction LR
        B["Browser<br/>Angular 22 SPA + PDF Reader"]
        M["MCP Clients<br/>Streamable HTTP"]
    end

    P["Reverse Proxy / nginx"]

    subgraph App["ShelfMind Spring Boot Backend"]
        direction LR
        API["REST API /api/v1<br/>Catalog · PDFs · Auth · SSE"]
        PDF["BookPdfService<br/>Apache PDFBox 3"]
        AG["AI Librarian<br/>max 3 tool calls"]
        MCP["MCP Server /mcp<br/>Bearer token"]
        T["BookTools<br/>6 read-only tools"]
        IDX["Vector Indexer<br/>scheduled · event · manual"]
    end

    subgraph Data
        direction LR
        PG[("PostgreSQL 18")]
        Q[("Qdrant Vectors")]
    end

    B -- "HTTPS" --> P
    M -- "MCP / HTTPS" --> P
    P -- "REST · SSE · PDF" --> API
    P -- "MCP" --> MCP
    API -- "SQL" --> PG
    API --> PDF
    API --> AG
    AG -- "tool loop" --> C["Google Gemini API"]
    AG --> T
    MCP --> T
    T -- "SQL" --> PG
    T -- "vector search" --> Q
    IDX -- "metadata + PDF text" --> PDF
    IDX -- "embeddings" --> C
    IDX -- "upsert" --> Q
```

## Quick Start

Prerequisites: JDK 21, Node.js 24+, Docker with Compose, and a Google Gemini API key (optional for non-AI catalog/PDF workflows).

```bash
# 1. Start PostgreSQL + Qdrant
cd backend && docker compose -f docker-compose.db.yml up -d

# 2. Configure dev profile
cp src/main/resources/application-dev.example.yml src/main/resources/application-dev.yml
export GEMINI_API_KEY=<your-gemini-key>
export JWT_SECRET=$(openssl rand -base64 48)

# 3. Start backend (http://localhost:8080)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 4. Start frontend (http://localhost:4200)
cd ../frontend && npm install && npm start
```

- **Swagger UI (dev profile)**: `http://localhost:8080/swagger-ui.html`
- **Actuator Health**: `http://localhost:8080/actuator/health`
- **Backend Verification (Unit + Testcontainers IT)**:
  ```bash
  cd backend && ./mvnw -B verify
  ```
- **Frontend Tests & Build**:
  ```bash
  cd frontend && npm run test -- --watch=false && npm run test:scripts
  ```

## API Surface (`/api/v1`)

| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| `POST` | `/api/v1/auth/signup`, `/signin`, `/refresh` | Public | Register, sign in, refresh JWT |
| `GET` | `/api/v1/auth/me`, `PATCH /api/v1/auth/profile` | USER | Current profile & update |
| `GET` | `/api/v1/books`, `/books/{id}`, `/books/stats`, `/books/genres` | Public | Paginated & filtered catalog, metrics, facets |
| `GET` | `/api/v1/books/{id}/pdf` | Public | Stream inline PDF or `?download=true` |
| `POST / PUT / DELETE` | `/api/v1/books`, `/books/{id}`, `/books/{id}/pdf` | USER | Create, owner-checked update/delete, upload PDF |
| `GET / POST / DELETE` | `/api/v1/bookmarks`, `/bookmarks/{bookId}` | USER | Personal reading shelf bookmarks |
| `GET / POST / PUT` | `/api/v1/borrows/me`, `/borrows/{bookId}`, `/borrows/{bookId}/return` | USER | Borrow physical copy, view loans, return |
| `GET / POST` | `/api/v1/comments/{bookId}`, `/api/v1/ratings/{bookId}` | Public GET / USER POST | Reader reviews & 1–5 star ratings |
| `GET / POST` | `/api/v1/ai/books/ask/stream`, `/ask`, `/search`, `/index`, `/remaining` | Public stream & search / USER ask & index | Semantic search, AI chat, indexing |
| `POST` | `/mcp` | Bearer `MCP_API_TOKEN` | MCP streamable HTTP tool server |

For AI/MCP details see [docs/AI.md](docs/AI.md). For production deployment see [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).
