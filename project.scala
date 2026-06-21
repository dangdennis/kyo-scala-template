//> using scala 3.8.3
//> using jvm 25
//> using mainClass myapp.app.Main
//> using resourceDir resources
//> using options -deprecation -feature -explain -Wunused:all -Wvalue-discard -Wnonunit-statement

// ── Kyo effect system ───────────────────────────────────────────────────────
//> using dep io.getkyo::kyo-core::1.0-RC1
//> using dep io.getkyo::kyo-direct::1.0-RC1
//> using dep io.getkyo::kyo-combinators::1.0-RC1
//> using dep io.getkyo::kyo-data::1.0-RC1

// ── Web: Tapir endpoints on kyo-tapir's Netty backend + ScalaTags HTML ───────
//> using dep io.getkyo::kyo-tapir::1.0-RC1
//> using dep com.softwaremill.sttp.tapir::tapir-core::1.13.19
//> using dep com.softwaremill.sttp.tapir::tapir-json-upickle::1.13.19
//> using dep com.lihaoyi::scalatags::0.13.1
//> using dep com.github.jwt-scala::jwt-core::11.0.4
//> using dep com.lihaoyi::upickle::4.4.3

// ── Persistence: Magnum over Postgres, Hikari pool, Flyway migrations ────────
//> using dep com.augustnagro::magnum::2.0.0-M3
//> using dep org.postgresql:postgresql:42.7.11
//> using dep com.zaxxer:HikariCP:7.0.2
//> using dep org.flywaydb:flyway-database-postgresql:12.8.1

// ── Config + logging ─────────────────────────────────────────────────────────
//> using dep io.github.cdimascio:dotenv-java:3.2.0
//> using dep org.slf4j:slf4j-api:2.0.17
//> using dep ch.qos.logback:logback-classic:1.5.34

// ── Tests: munit + Testcontainers for real-Postgres integration tests ────────
//> using test.dep org.scalameta::munit::1.3.2
//> using test.dep org.scalameta::munit-scalacheck::1.3.0
//> using test.dep com.dimafeng::testcontainers-scala-munit::0.44.1
//> using test.dep com.dimafeng::testcontainers-scala-postgresql::0.44.1
