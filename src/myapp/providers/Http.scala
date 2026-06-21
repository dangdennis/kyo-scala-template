package myapp.providers

import kyo.*

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers

/**
 * Minimal outbound HTTP, backed by the JDK's `java.net.http.HttpClient` (synchronous, no extra
 * dependencies), lifted into Kyo's `Sync` effect.
 *
 * Keep provider request-building pure and unit-testable; call these seams at the edge. Parse
 * responses into your own normalized shapes before they reach the rest of the app.
 */
final case class HttpResp(status: Int, body: String)

object Http:

  private lazy val client: HttpClient = HttpClient.newHttpClient()

  /** GET with headers, text response. */
  def get(url: String, headers: Map[String, String] = Map.empty): HttpResp < Sync =
    Sync.defer {
      val builder = HttpRequest.newBuilder(URI.create(url)).GET()
      headers.foreach((k, v) => builder.header(k, v))
      val response = client.send(builder.build(), BodyHandlers.ofString())
      HttpResp(response.statusCode(), response.body())
    }

  /** POST a string body with headers, text response. */
  def post(
      url: String,
      body: String,
      headers: Map[String, String] = Map.empty
  ): HttpResp < Sync =
    Sync.defer {
      val builder = HttpRequest
        .newBuilder(URI.create(url))
        .POST(HttpRequest.BodyPublishers.ofString(body))
      headers.foreach((k, v) => builder.header(k, v))
      val response = client.send(builder.build(), BodyHandlers.ofString())
      HttpResp(response.statusCode(), response.body())
    }
