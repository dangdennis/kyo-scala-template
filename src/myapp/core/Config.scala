package myapp.core

import io.github.cdimascio.dotenv.Dotenv
import kyo.*

import scala.jdk.CollectionConverters.*

/**
 * Typed application configuration, sourced from `.env` + process environment (shell wins). Bind
 * into Kyo's `Env` at startup so services read it with `Env.get[Config]`.
 *
 * Database settings are required to boot; outbound provider settings are optional (the relevant
 * path fails only if used without them). Base URLs have trailing slashes stripped.
 */
final case class Config(
    port: Int,
    databaseUrl: String,
    databaseUser: String,
    databasePassword: String,
    adminUsername: String,
    adminPassword: String,
    adminSessionSecretBase64: String,
    outboundApiBaseUrl: String = "https://example.com",
    outboundApiToken: Option[String] = None
)

object Config:

  /**
   * Build Config from an environment map. Pure — unit-testable without touching the real env.
   */
  def from(env: Map[String, String]): Config =
    def get(key: String): Option[String] =
      env.get(key).map(_.trim).filter(_.nonEmpty)
    def first(names: String*): Option[String] =
      names.iterator.flatMap(get).nextOption()
    def required(label: String, names: String*): String =
      first(names*).getOrElse(
        throw new IllegalStateException(
          s"Missing $label: ${names.mkString(" / ")}"
        )
      )
    def stripSlash(url: String): String = url.replaceAll("/+$", "")
    def intOr(key: String, default: Int): Int =
      get(key).map(_.toInt).getOrElse(default)

    Config(
      port = intOr("PORT", 3000),
      databaseUrl = required("DATABASE_URL", "DATABASE_URL"),
      databaseUser = required("DATABASE_USER", "DATABASE_USER"),
      databasePassword = required("DATABASE_PASSWORD", "DATABASE_PASSWORD"),
      adminUsername = get("ADMIN_USERNAME").getOrElse("admin"),
      adminPassword = get("ADMIN_PASSWORD").getOrElse("changeme1234"),
      adminSessionSecretBase64 = first(
        "ADMIN_SESSION_SECRET_BASE64",
        "ADMIN_SESSION_SECRET",
        "SESSION_SECRET"
      ).getOrElse(""),
      outboundApiBaseUrl = stripSlash(
        get("OUTBOUND_API_BASE_URL").getOrElse("https://example.com")
      ),
      outboundApiToken = get("OUTBOUND_API_TOKEN")
    )

  /**
   * Load `.env` (if present) overlaid with the process environment (shell wins), then build Config.
   */
  val load: Config < Sync = Sync.defer {
    val dotenv = Dotenv.configure().ignoreIfMissing().load()
    val fileValues =
      dotenv.entries().asScala.map(e => e.getKey -> e.getValue).toMap
    from(fileValues ++ sys.env)
  }
