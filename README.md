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

`/api/text-templates` — save templates with `{name}`-style placeholders and
render them by supplying a value for each variable.

`GET /api/text-templates` returns all templates, ordered by title
(case-insensitive):

```json
[
  {
    "id": "9b1c...",
    "title": "Greeting",
    "content": "Hello {name}, your order {order} has shipped!",
    "variables": ["name", "order"]
  }
]
```

`POST /api/text-templates` creates a template (HTTP 201) and
`PUT /api/text-templates/{id}` updates one. Request body:

```json
{ "title": "Greeting", "content": "Hello {name}, your order {order} has shipped!" }
```

Both respond with the stored template (`id`, `title`, `content`, `variables`).
Titles are trimmed, must be 1–100 characters long, and must be unique ignoring
case; the stored title keeps your casing. Content must be non-blank, and every
brace in it must belong to a well-formed placeholder.

`POST /api/text-templates/{id}/render` replaces each placeholder with its
value:

```json
{ "values": { "name": "Ari", "order": "ORD-42" } }
```

```json
{ "result": "Hello Ari, your order ORD-42 has shipped!" }
```

`values` must contain exactly one entry per placeholder — no missing, blank,
or unknown keys. Rendering is a single pass, so values containing `{`, `}`,
`$` or `\` are inserted literally and never interpreted as placeholders. A
repeated variable such as `Hi {name}. Thanks, {name}` takes one value that
fills every occurrence. `DELETE /api/text-templates/{id}` removes a template
and returns HTTP 204.

Validation failures return HTTP 400 and unknown ids HTTP 404, each with a
displayable message:

```json
{ "error": "A template with this title already exists." }
```

Placeholder names start with a letter and continue with letters, digits or
underscores (`{name}`, `{order_id}`); names are case-sensitive. Any other
brace left in the content is rejected as malformed. This means literal `{` and
`}` characters cannot appear in a template, so templates for JSON snippets or
code containing braces are not supported.

## Template storage and backup

Templates are stored in an H2 file database under your home directory:
`~/.localtool/text-templates.mv.db`. To back up, stop the app first, then copy
the `.mv.db` file; to restore, stop the app, copy the file back to the same
location, and start the app again.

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
   `static/` and the API from `/api/text-compare`, `/api/json-format` and
   `/api/text-templates`.

## Tests

Backend unit tests (LCS diff, trimming, segment merging, stats):

```
cd backend
.\gradlew.bat test
```
