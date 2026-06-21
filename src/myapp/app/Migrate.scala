package myapp.app

import kyo.*
import myapp.core.Config
import myapp.storage.Migrations

/**
 * Standalone database-migration entrypoint. Loads Config and runs Flyway, then prints the applied
 * count. [[Main]] also migrates on boot; this is for running migrations on their own.
 *
 * Run with: `scala run . --main-class myapp.app.Migrate`.
 */
object Migrate extends KyoApp:
  run {
    direct {
      val config = Config.load.now
      val applied = Migrations.run(config).now
      Console.printLine(s"migrations applied: $applied").now
    }
  }
