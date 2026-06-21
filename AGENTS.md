# AGENTS.md

Guidance for AI agents (and humans) working in this repository. This is a
Scala 3 / Kyo starter template: a typed-effect web service over Postgres with a
server-rendered admin UI.

> **Rename token:** everything app-specific uses the placeholder **`myapp`** —
> the package root (`myapp.*`), the DB name, the jar name, and labels in views.
> When starting a real project, replace `myapp` throughout (see README "Make it
> yours").

## Stack

- **Language/runtime:** Scala 3.8 on JVM 25, built with **scala-cli** (config in
  `project.scala`).
- **Effects:** **Kyo** (`io.getkyo`) — programs are values of type `A < Effects`
  (e.g. `A < Sync`, `A < Async`). `direct { ... .now }` composes them
  imperatively.
- **Web:** **Tapir** endpoints served on **kyo-tapir**'s Netty backend
  (`NettyKyoServer`). HTML via **ScalaTags** (Tailwind from CDN, no JS build).
  Auth is an HMAC-signed JWT session cookie (`jwt-scala`).
- **Persistence:** **Magnum** over Postgres with a **HikariCP** pool, **Flyway**
  migrations. JSON via **uPickle**.
- **Config:** `.env` (via `dotenv-java`) overlaid with process env; shell wins.
- **Tests:** **munit** + **Testcontainers** (real Postgres for integration
  tests, skipped when Docker is unavailable).
- **Tooling:** **mise** pins Java/Scala; Docker + Railway for deploy; scalafmt +
  scalafix in CI.

## Command surface

All commands run from the repo root.

- `scala compile .` — compile.
- `scala test .` — run the test suite (munit; Testcontainers tests need Docker).
- `scala fmt .` — format with scalafmt; `scala fmt --check .` to verify.
- `scala fix . --power` — lint with scalafix; `scala fix --check . --power` to verify.
- `scala repl .` — REPL with the project classpath.
- `scala run .` — start the web app (`myapp.app.Main`; migrates on boot, serves on :3000).
- `scala run . --main-class myapp.app.Migrate` — run Flyway migrations only.
- `mise install` — provision Java 25 and Scala 3.8.
- **Verification baseline after edits:** `scala compile .` then `scala test .`.

## Architecture map

```
src/myapp/
  app/        Main.scala (web entrypoint), Migrate.scala (migrations entrypoint)
  core/       Config.scala (typed env), domain.scala (Magnum @Table models)
  storage/    Db.scala (Hikari+Magnum over Kyo), Migrations.scala (Flyway), Repos.scala
  web/        Server.scala (Tapir routes), Views.scala (ScalaTags HTML), Auth.scala (JWT)
  providers/  Http.scala (outbound JDK HttpClient seam, lifted into Kyo Sync)
  repl/       Repl.scala (run Kyo effects from the REPL / worksheets)
resources/
  migrations/ Flyway SQL (V1__init.sql, add V2__…, V3__…)
  logback.xml logging config
test/src/myapp/  munit specs (ConfigSpec, web/AuthSpec, storage/StorageIT)
```

- **Boot flow:** `Main` loads `Config`, binds it into Kyo's `Env`, runs Flyway,
  starts the Netty server, then blocks. The server is bound by an enclosing
  `Scope`; releasing it closes the pool.
- **Request flow:** Tapir endpoint → `gateHtml`/`gateJson` (cookie check via
  `Auth.verify`) → `Repos` reads/writes → `Views` renders → response tuple.
- **DB access:** reads via `db.query` (auto-commit), writes via `db.transact`.
  Magnum `Repo[Creator, Entity, Id]` covers CRUD; raw `sql"..."` for the rest.

## Conventions

- **Keep effects at the boundary.** Push logic into pure functions in `core`/
  domain modules; keep HTTP, DB, and IO edges thin. Pure modules are directly
  unit-testable with zero setup.
- **Validate/normalize inbound data early** (request params, provider payloads,
  DB rows) so downstream code stays simple.
- **Use Kyo effects (`A < Sync`/`A < Async`) for IO**, and `direct { ... .now }`
  for linear effectful composition. Don't run effects in the middle of pure code.
- **Add storage functions to `storage/Repos.scala`** rather than embedding SQL in
  handlers. Parse provider responses into normalized shapes before persistence.
- **Config comes from `.env` + process env** — never hardcode secrets. Add new
  settings to `core/Config.scala` with a default and a test in `ConfigSpec`.
- **Migrations are append-only:** add `V2__…sql`, never edit applied files.
- **Tests:** add focused munit specs in `test/src/myapp/` for changed behavior.
  Integration tests that need Postgres use Testcontainers and `assume(Docker…)`
  so they skip cleanly when Docker is absent.
- **Style:** run `scala fmt .` and `scala fix . --power` before committing; CI
  enforces both. `null`, `return`, and XML literals are banned by scalafix.

## Adding things

- **A new page/route:** add an `endpoint` in `web/Server.scala`, register it in
  the `List(...)`, add a `def` to `web/Views.scala`. Gate it with `gateHtml`.
- **A new table:** write a `V<n>__…sql` migration, a model in `core/domain.scala`
  (`@Table … derives DbCodec, ReadWriter`), a creator + methods in
  `storage/Repos.scala`, and a round-trip test in `storage/StorageIT.scala`.
- **An outbound API:** keep request-building pure; call `providers/Http` at the
  edge; parse the response into your own types.

## REPL-driven development

```scala
import myapp.repl.Repl.*
import kyo.*

run(direct(21 * 2))                                   // 42
runEnv(myapp.storage.Migrations.run)                  // loads Config from .env, runs Flyway
runEnv(direct(myapp.storage.Repos.live.now.listItems.now))
```

`run(effect)` executes a Kyo effect to its value (blocking); `runEnv(effect)`
first loads `Config` from `.env` + environment.
