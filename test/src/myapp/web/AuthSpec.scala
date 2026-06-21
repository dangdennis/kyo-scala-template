package myapp.web

import myapp.core.Config

class AuthSpec extends munit.FunSuite:

  private val config = Config.from(
    Map(
      "DATABASE_URL" -> "jdbc:postgresql://localhost/myapp",
      "DATABASE_USER" -> "myapp",
      "DATABASE_PASSWORD" -> "myapp",
      "ADMIN_USERNAME" -> "admin",
      "ADMIN_PASSWORD" -> "secret",
      "ADMIN_SESSION_SECRET_BASE64" -> "dGVzdC1zZWNyZXQtMTIz"
    )
  )

  test("login validates against configured credentials"):
    assert(Auth.loginValid(config, "admin", "secret"))
    assert(!Auth.loginValid(config, "admin", "wrong"))
    assert(!Auth.loginValid(config, "nobody", "secret"))

  test("issued token round-trips through verify"):
    val token = Auth.issue(config)
    assert(Auth.verify(config, token))

  test("tampered token fails verification"):
    assert(!Auth.verify(config, Auth.issue(config) + "x"))
    assert(!Auth.verify(config, "not-a-jwt"))
