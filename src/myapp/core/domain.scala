package myapp.core

import com.augustnagro.magnum.DbCodec
import com.augustnagro.magnum.Id
import com.augustnagro.magnum.PostgresDbType
import com.augustnagro.magnum.SqlName
import com.augustnagro.magnum.SqlNameMapper
import com.augustnagro.magnum.Table
import upickle.default.*

import java.time.Instant
import java.util.UUID

/**
 * Core domain models, doubling as Magnum persistence rows.
 *
 * `@Table` + `derives DbCodec` map each case class to its Postgres table (camelCase fields ->
 * snake_case columns), and `derives ReadWriter` gives the uPickle JSON codecs. Status columns are
 * free-text `String`s for open-ended states.
 *
 * This `Item` is a placeholder — reshape it (and `resources/migrations`) for your domain.
 */

// uPickle 4.x already provides a UUID codec; only Instant needs one.
given ReadWriter[Instant] =
  readwriter[String].bimap[Instant](_.toString, Instant.parse)

@SqlName("items")
@Table(PostgresDbType, SqlNameMapper.CamelToSnakeCase)
final case class Item(
    @Id id: UUID,
    title: String,
    body: Option[String],
    status: String,
    createdAt: Instant,
    updatedAt: Instant
) derives DbCodec,
      ReadWriter
