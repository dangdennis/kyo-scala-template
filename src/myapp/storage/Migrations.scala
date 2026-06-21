package myapp.storage

import kyo.*
import myapp.core.Config
import org.flywaydb.core.Flyway

/**
 * Schema migrations via Flyway, running the SQL in `resources/migrations`. Add new migrations as
 * `V2__description.sql`, `V3__...`, etc.
 */
object Migrations:

  def run(config: Config): Int < Sync = Sync.defer {
    val flyway = Flyway
      .configure()
      .dataSource(
        config.databaseUrl,
        config.databaseUser,
        config.databasePassword
      )
      .locations("classpath:migrations")
      .load()
    flyway.migrate().migrationsExecuted
  }
