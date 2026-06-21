package myapp.web

import myapp.core.Config
import pdi.jwt.Jwt
import pdi.jwt.JwtAlgorithm
import pdi.jwt.JwtClaim

/**
 * Admin session auth: an HMAC-signed JWT carried in the `myapp-admin-session` cookie —
 * tamper-evident, keyed by a server secret. The signing key is `config.adminSessionSecretBase64`
 * (or a dev fallback when unset).
 */
object Auth:

  val CookieName = "myapp-admin-session"
  private val DevSecret = "myapp-dev-session-secret"

  private def signingKey(config: Config): String =
    if config.adminSessionSecretBase64.trim.nonEmpty then config.adminSessionSecretBase64
    else DevSecret

  def loginValid(config: Config, username: String, password: String): Boolean =
    username == config.adminUsername && password == config.adminPassword

  /** Issue a signed session token for an authenticated admin. */
  def issue(config: Config): String =
    Jwt.encode(
      JwtClaim(content = """{"admin":true}"""),
      signingKey(config),
      JwtAlgorithm.HS256
    )

  /**
   * True when the token is a valid, untampered session signed by this server.
   */
  def verify(config: Config, token: String): Boolean =
    Jwt.decode(token, signingKey(config), Seq(JwtAlgorithm.HS256)).isSuccess
