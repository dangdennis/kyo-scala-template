package myapp.storage

import com.augustnagro.magnum.*
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kyo.*
import myapp.core.Config

import javax.sql.DataSource

/**
 * Thin Kyo wrapper over a Magnum-backed Postgres connection pool.
 *
 * Magnum's `transact(ds) { ... }` runs a block with a `DbCon`/`DbTx` in scope; we lift that into
 * Kyo's `Sync` so callers stay inside the effect system. Repositories define `Repo[EC, E, ID]` /
 * `sql"..."` queries against this pool.
 */
final class Db(dataSource: DataSource):

  /** Run a read query block inside a Magnum connection. */
  def query[A](block: DbCon ?=> A): A < Sync =
    Sync.defer(connect(dataSource)(block))

  /**
   * Run a block inside a Magnum transaction (commit on success, rollback on error).
   */
  def transact[A](block: DbTx ?=> A): A < Sync =
    Sync.defer(com.augustnagro.magnum.transact(dataSource)(block))

object Db:

  /**
   * Build a pooled `Db` as a scoped resource that closes the pool on release.
   */
  val live: Db < (Sync & Env[Config] & Scope) =
    direct {
      val config = Env.get[Config].now
      val ds = Scope
        .acquireRelease(Sync.defer(pool(config)))(ds => Sync.defer(ds.close()))
        .now
      Db(ds)
    }

  private def pool(config: Config): HikariDataSource =
    val hc = new HikariConfig()
    hc.setJdbcUrl(config.databaseUrl)
    hc.setUsername(config.databaseUser)
    hc.setPassword(config.databasePassword)
    hc.setMaximumPoolSize(10)
    new HikariDataSource(hc)
