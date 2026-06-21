package myapp

import myapp.core.Config

class ConfigSpec extends munit.FunSuite:

  // The minimal required-to-boot environment.
  private val base = Map(
    "DATABASE_URL" -> "jdbc:postgresql://localhost/myapp",
    "DATABASE_USER" -> "myapp",
    "DATABASE_PASSWORD" -> "myapp"
  )

  test("defaults"):
    val c = Config.from(base)
    assertEquals(c.port, 3000)
    assertEquals(c.adminUsername, "admin")
    assertEquals(c.outboundApiBaseUrl, "https://example.com")
    assertEquals(c.outboundApiToken, None)

  test("blank values are treated as absent"):
    assertEquals(Config.from(base + ("ADMIN_USERNAME" -> "  ")).adminUsername, "admin")
    assertEquals(Config.from(base + ("OUTBOUND_API_TOKEN" -> "")).outboundApiToken, None)

  test("base URLs strip trailing slashes"):
    assertEquals(
      Config.from(base + ("OUTBOUND_API_BASE_URL" -> "https://x.example/")).outboundApiBaseUrl,
      "https://x.example"
    )

  test("session secret fallback names"):
    assertEquals(
      Config.from(base + ("SESSION_SECRET" -> "s")).adminSessionSecretBase64,
      "s"
    )

  test("missing required settings throw"):
    intercept[IllegalStateException](Config.from(base - "DATABASE_URL"))
    intercept[IllegalStateException](Config.from(base - "DATABASE_PASSWORD"))
