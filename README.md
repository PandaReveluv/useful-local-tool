# useful-local-tool

A local text-compare tool: paste two texts (or use the sample), and it shows a
word-level diff with animated highlights plus added/removed/unchanged word and
character statistics. Whitespace is preserved and highlighted, not hidden.

- **Backend** — Spring Boot 4.x (Java 25), LCS word-diff algorithm emitting
  whitespace-preserving verbatim segments
- **Frontend** — Vite + React 19 + TypeScript, animated with GSAP

## Project layout

```
useful-local-tool/
├── backend/    Spring Boot REST API (gradlew / gradlew.bat)
└── frontend/   Vite React app (npm)
```

## API

`POST /api/text-compare`

Request:

```json
{ "textLeft": "The quick brown fox jumps over the lazy dog",
  "textRight": "The quick red fox leaps over the lazy dog!" }
```

Response:

```json
{
  "segments": [
    { "type": "EQUAL",   "text": "The quick" },
    { "type": "REMOVED", "text": "brown" },
    { "type": "ADDED",   "text": "red" }
  ],
  "stats": {
    "addedWords": 3, "removedWords": 3, "unchangedWords": 6,
    "addedChars": 12, "removedChars": 13, "unchangedChars": 25
  }
}
```

Segment `text` is verbatim (all whitespace preserved, no normalization).
`ADDED` segments exist only in the right text, `REMOVED` only in the left.
Null inputs are treated as empty strings.

`POST /api/json-format`

Request:

```json
{ "text": "{\"name\":\"tool\",\"ok\":true,\"tags\":[\"a\",\"b\"],\"note\":null}" }
```

Response (HTTP 200):

```json
{
  "formattedJson": "{\n  \"name\" : \"tool\",\n  \"ok\" : true,\n  \"tags\" : [ \"a\", \"b\" ],\n  \"note\" : null\n}",
  "error": null
}
```

Any valid JSON value is accepted (object, array, string, number, boolean, or
`null`) and pretty-printed with two-space indentation. Malformed JSON, empty
or whitespace-only input, and trailing non-whitespace content after a JSON
value are rejected with HTTP 400 and a displayable error message:

```json
{ "formattedJson": null, "error": "Input must not be empty" }
```

## Development mode (two processes)

1. Start the backend (port **8080**):

   ```
   cd backend
   .\gradlew.bat bootRun
   ```

2. Start the frontend dev server (port **5173**):

   ```
   cd frontend
   npm install   # first time only
   npm run dev
   ```

3. Open http://localhost:5173 — the Vite dev server proxies `/api/*` requests
   to `http://localhost:8080` (see `frontend/vite.config.ts`).

## Single-JAR (production) mode

Bundle the built frontend into the backend JAR so one process serves
everything:

1. Build the frontend:

   ```
   cd frontend
   npm run build
   ```

2. Copy the static output into the backend resources:

   ```
   Copy-Item -Recurse -Force frontend/dist backend/src/main/resources/static
   ```

3. Build and run the backend:

   ```
   cd backend
   .\gradlew.bat bootJar
   java -jar build/libs/backend-0.0.1-SNAPSHOT.jar
   ```

4. Open http://localhost:8080 — Spring Boot serves the React app from
   `static/` and the API from `/api/text-compare` and `/api/json-format`.

## Tests

Backend unit tests (LCS diff, trimming, segment merging, stats):

```
cd backend
.\gradlew.bat test
```
