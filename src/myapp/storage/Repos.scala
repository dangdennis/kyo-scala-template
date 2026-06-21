package myapp.storage

import com.augustnagro.magnum.*
import kyo.*
import myapp.core.*

import java.util.UUID

/**
 * Insert shape (Magnum "entity creator") for the `items` table. It lists only the caller-supplied
 * columns; the database fills in id, status and timestamps.
 */
@SqlName("items")
@Table(PostgresDbType, SqlNameMapper.CamelToSnakeCase)
final case class ItemCreator(
    title: String,
    body: Option[String]
) derives DbCodec

/**
 * Magnum-backed repository for `items`, lifted into Kyo's `Sync` effect via [[Db]]. Reads run on an
 * auto-commit connection (`db.query`); writes run in a transaction (`db.transact`). Add methods
 * here rather than embedding SQL in handlers.
 */
final class Repos(db: Db):
  import Repos.*

  /** DB-connectivity probe (`select 1`). */
  def check: Int < Sync = db.query(sql"select 1".query[Int].run().head)

  def insertItem(creator: ItemCreator): Item < Sync =
    db.transact(itemRepo.insertReturning(creator))

  def listItems: Vector[Item] < Sync =
    db.query(
      itemRepo.findAll(Spec[Item].orderBy("created_at", SortOrder.Desc))
    )

  def findItem(id: UUID): Option[Item] < Sync =
    db.query(itemRepo.findById(id))

  def updateItemStatus(id: UUID, status: String): Unit < Sync =
    db.transact {
      sql"update items set status = $status, updated_at = now() where id = $id".update
        .run()
      ()
    }

object Repos:
  val itemRepo: Repo[ItemCreator, Item, UUID] = Repo[ItemCreator, Item, UUID]

  /** Build a `Repos` from the scoped [[Db]] resource. */
  val live: Repos < (Sync & Env[Config] & Scope) =
    direct(Repos(Db.live.now))
