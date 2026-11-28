# ShelfMind Deployment Guide

ShelfMind ships as a Docker Compose stack (`deploy/compose.prod.yml`) consisting of PostgreSQL 18, Qdrant, `shelfmind-backend`, and `shelfmind-frontend` (nginx).

## Architecture

- `shelfmind-frontend` serves the Angular 22 SPA and proxies `/api/` (including 30 MB PDF uploads) and unbuffered `/mcp` to `shelfmind-backend:8080`.
- `shelfmind-backend` stores user-uploaded PDFs on the `pdf-data` volume (`PDF_STORAGE_DIR=/app-data/pdfs`) while serving the 16 curated open-access editions directly from packaged classpath resources.
- Production secrets are injected at runtime via Infisical (`deploy/redeploy.sh <tag>`), never committed to git.

## PrimeUI License (Frontend Build)

- `frontend/scripts/generate-primeui-license.mjs` generates `src/environments/primeui-license.generated.ts` from `PRIMEUI_LICENSE`.
- `npm run build` (`--require`) requires `PRIMEUI_LICENSE` to be set (or pass via Docker BuildKit secret `--secret id=primeui_license,env=PRIMEUI_LICENSE`).
- `npm start` and `npm test` run cleanly without the environment variable in local development.

## Health & Verification

- Health check endpoint: `GET /api/v1/books` and `GET /actuator/health`.
- `deploy/redeploy.sh` performs automatic rollback if the deployed tag fails health verification.
