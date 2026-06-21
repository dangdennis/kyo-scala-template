package myapp.storage

import com.dimafeng.testcontainers.PostgreSQLContainer
import kyo.*
import myapp.core.Config
import org.testcontainers.DockerClientFactory
import org.testcontainers.utility.DockerImageName

/**
 * End-to-end persistence test: runs the Flyway migrations against a real Postgres (via
 * Testcontainers) and exercises the Magnum-backed repository through the Kyo `Db`. Skipped
 * automatically when Docker is unavailable (e.g. local sandboxes); runs in CI.
 */
class StorageIT extends munit.FunSuite:

  private def testConfig(container: PostgreSQLContainer): Config =
    Config.from(
      Map(
        "DATABASE_URL" -> container.jdbcUrl,
        "DATABASE_USER" -> container.username,
        "DATABASE_PASSWORD" -> container.password
      )
    )

  private def runEffect[A](config: Config)(
      effect: A < (Async & Abort[Throwable] & Scope & Env[Config])
  ): A =
    import AllowUnsafe.embrace.danger
    KyoApp.Unsafe
      .runAndBlock(Duration.Infinity)(Scope.run(Env.run(config)(effect)))
      .getOrThrow

  test("item insert -> list round-trip against Postgres"):
    assume(
      DockerClientFactory.instance().isDockerAvailable(),
      "Docker not available"
    )

    val container =
      PostgreSQLContainer(dockerImageNameOverride = DockerImageName.parse("postgres:18-alpine"))
    container.start()
    try
      val config = testConfig(container)
      val (created, all) = runEffect(config) {
        direct {
          Migrations.run(config).now
          val repos = Repos.live.now
          val it = repos.insertItem(ItemCreator("Hello", Some("world"))).now
          (it, repos.listItems.now)
        }
      }

      assertEquals(created.title, "Hello")
      assertEquals(created.body, Some("world"))
      assertEquals(created.status, "draft")
      assertEquals(all.map(_.id), Vector(created.id))
    finally container.stop()
