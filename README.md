# scala-kyo-template

A starter template for a **Scala 3 / Kyo** web service: typed effects, a
Tapir + Netty HTTP server, a server-rendered admin UI, and Postgres persistence
via Magnum + Flyway — runnable locally and deployable as a single jar.

Use it to spin up a new project with the same stack without re-deriving the
wiring.

## Stack

| Concern      | Choice |
|--------------|--------|
| Language     | Scala 3.8 on JVM 25, built with [scala-cli](https://scala-cli.virtuslab.org/) (`project.scala`) |
| Effects      | [Kyo](https://getkyo.io) — `A < Sync` / `A < Async`, `direct { … .now }` |
| Web          | [Tapir](https://tapir.softwaremill.com/) on kyo-tapir's Netty backend |
| HTML         | [ScalaTags](https://com-lihaoyi.github.io/scalatags/) + Tailwind (CDN) |
| Auth         | HMAC-signed JWT session cookie (`jwt-scala`) |
| Database     | Postgres via [Magnum](https://github.com/AugustNagro/magnum) + HikariCP + [Flyway](https://flywaydb.org/) |
| JSON         | [uPickle](https://com-lihaoyi.github.io/upickle/) |
| Config       | `.env` + process env (`dotenv-java`) |
| Tests        | [munit](https://scalameta.org/munit/) + [Testcontainers](https://github.com/testcontainers/testcontainers-scala) |
| Tooling      | [mise](https://mise.jdx.dev/) (toolchain), Docker, [Railway](https://railway.app/), scalafmt + scalafix |

## Make it yours

The whole template uses the placeholder **`myapp`**. To rebrand:

1. Replace the package root `myapp` and the rename token everywhere:
   ```bash
   grep -rl myapp . --exclude-dir=.scala-build --exclude-dir=.git | \
     xargs sed -i '' 's/myapp/yourname/g'        # GNU sed: drop the '' after -i
   # then move the source dirs to match the package
   git mv src/myapp src/yourname
   git mv test/src/myapp test/src/yourname
   ```
2. Reshape the example `items` table for your domain: edit
   `resources/migrations/V1__init.sql`, `src/.../core/domain.scala`, and
   `src/.../storage/Repos.scala`.
3. Update this README and `AGENTS.md`.

> The example `Item` (title/body/status) exists only to show the full path —
> migration → model → repo → route → view → test. Replace it with your real
> entity.

## Setup

```bash
mise install            # Java 25 + Scala 3.8
cp .env.template .env   # then fill in secrets (ADMIN_SESSION_SECRET_BASE64 etc.)
```

Generate a session secret with `openssl rand -base64 16`. Optionally install the
VS Code **Metals** extension for IDE support.

## Run it locally

```bash
# 1. Start Postgres
docker compose up -d postgres

# 2. Apply migrations (Main also migrates on boot; this is standalone)
scala run . --main-class myapp.app.Migrate

# 3. Start the web app (serves on :3000)
scala run .
```

Then open <http://localhost:3000>:

- **Admin UI:** `http://localhost:3000` (redirects to `/login`)
- **Login:** `admin` / `changeme1234` (defaults in `core/Config.scala`; override
  via `ADMIN_USERNAME` / `ADMIN_PASSWORD`)
- **Health check:** `GET /health` → `ok`
- **Postgres:** `jdbc:postgresql://localhost:5432/myapp` (user/pass `myapp`)

## Development

```bash
scala compile .          # compile
scala test .             # run tests (Testcontainers tests need Docker)
scala fmt .              # format (scalafmt)
scala fix . --power      # lint (scalafix)
scala repl .             # REPL with the project classpath
```

### REPL-driven development

```scala
import myapp.repl.Repl.*
import kyo.*

run(direct(21 * 2))                                   // 42
run(Console.printLine("hello"))                       // prints, returns ()

// With live Postgres + .env:
runEnv(myapp.storage.Migrations.run)
runEnv(direct(myapp.storage.Repos.live.now.listItems.now))
```

Pure modules are callable directly with zero setup — push logic there and keep
the effectful edges (HTTP, DB) thin. `run` executes a Kyo effect to its value;
`runEnv` first loads `Config` from `.env` + the environment.

## Project layout

```
project.scala            scala-cli build: deps, Scala/JVM version, compiler opts
src/myapp/
  app/                   Main (web) + Migrate entrypoints
  core/                  Config, domain models
  storage/               Db, Migrations, Repos
  web/                   Server (routes), Views (HTML), Auth (JWT)
  providers/             Http (outbound API seam)
  repl/                  Repl helpers
resources/migrations/    Flyway SQL
test/src/myapp/          munit + Testcontainers specs
docker-compose.yml       local Postgres
Dockerfile               two-stage build → single assembly jar
railway.json             Railway deploy (Dockerfile builder, /health check)
mise.toml                pinned toolchain (Java 25, Scala 3.8)
.github/workflows/ci.yml fmt-check, scalafix-check, compile, test
```

## Deploy on Railway

- `railway.json` + `Dockerfile` build the app with
  `scala --power package . --assembly --main-class myapp.app.Main` and run the
  resulting jar. Health check is `GET /health`.
- Add a **Postgres** service and reference its `DATABASE_URL`; set
  `DATABASE_USER` / `DATABASE_PASSWORD` and the admin/session vars.
- `.env.template` lists every variable the app reads.

## CI

`.github/workflows/ci.yml` runs on push to `main` and on PRs: formatting check,
scalafix lint, compile, and tests. Testcontainers-backed tests run in CI (Docker
is available there) and skip locally when Docker isn't running.
