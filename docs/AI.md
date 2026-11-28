# ShelfMind AI Librarian & MCP Architecture

ShelfMind's AI Librarian (`POST /api/v1/ai/books/ask`, `GET /api/v1/ai/books/ask/stream`) uses Google Gemini (`spring.ai.google.genai`) paired with **read-only catalog tools** (`BookTools`) and Qdrant semantic search.

## Read-Only Catalog Tools (`ai/tool/BookTools.java`, `ai/tool/BookToolsService.java`)

All tools query public catalog data only (never user emails, tokens, or borrower records):

| Tool | Purpose |
|---|---|
| `search_books` | Semantic vector search in Qdrant (`query`, `limit`, `availableOnly`) |
| `find_by_title` | Case-insensitive title match (exact match first) |
| `get_book` | Detailed metadata including license type, digital PDF status, rating, availability, and description |
| `count_books` | Exact catalog counts (`total`, `available`, `borrowed`) |
| `list_by_author` | Books matching an author name |
| `list_by_genre` | Books matching a genre |

## Embeddings & PDF Indexing (`BookVectorIndexService`)

- Queries and catalog documents are normalized to lowercase before generating 768-dimensional embeddings (`text-embedding-004`).
- When a book has a bundled or uploaded digital PDF, `BookPdfService` uses **Apache PDFBox** to extract an opening text excerpt (first 5 pages, up to 1,200 characters) to enrich the embedded document and SHA-256 `contentHash`.
- Incremental indexing triggers on schedule, on `BookChangedEvent` (`CREATED`, `UPDATED`, `DELETED`) after transaction commit, or manually via `POST /api/v1/ai/books/index` (`USER` JWT or `X-Index-Token`).

## MCP Server (`/mcp`)

- Stateless streamable HTTP endpoint (`shelfmind-library` v1.0.0) protected by constant-time SHA-256 comparison against `MCP_API_TOKEN` (`McpTokenFilter`) and rate-limited (`mcp.rate-limit-per-minute`, default 60/min).
- Returns `401` when `MCP_API_TOKEN` is unset.

## Evaluation

Run the automated assistant evaluation suite against a running instance:

```bash
./deploy/ai-eval.sh http://localhost:8080 --fresh
```
