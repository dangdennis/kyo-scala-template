package myapp.web

import kyo.*
import myapp.core.Config
import myapp.storage.ItemCreator
import myapp.storage.Repos
import sttp.model.StatusCode
import sttp.model.headers.CookieValueWithMeta
import sttp.tapir.*
import sttp.tapir.server.netty.NettyKyoServer

import java.util.UUID

/**
 * Admin web UI + API over Tapir on kyo-tapir's Netty backend. Protected routes 303 -> `/login`
 * unless a valid signed session cookie ([[Auth]]) is present. HTML is rendered by [[Views]]; data
 * access goes through [[Repos]].
 *
 * This is intentionally small — add endpoints to `endpoints(...)` and register them in the final
 * `List(...)`.
 */
object Server:

  private type HtmlResp = (StatusCode, Option[String], String)

  private val htmlOut =
    statusCode.and(header[Option[String]]("Location")).and(htmlBodyUtf8)
  private val cookieOut =
    statusCode
      .and(header[Option[String]]("Location"))
      .and(setCookieOpt(Auth.CookieName))
      .and(htmlBodyUtf8)
  private val cookieIn = cookie[Option[String]](Auth.CookieName)

  private def render(html: String): HtmlResp = (StatusCode.Ok, None, html)
  private def redirect(to: String): HtmlResp =
    (StatusCode.SeeOther, Some(to), "")
  private def notFound(msg: String): HtmlResp = (StatusCode.NotFound, None, msg)
  private def sessionCookie(token: String): CookieValueWithMeta =
    CookieValueWithMeta.unsafeApply(token, path = Some("/"), httpOnly = true)

  private def authed(config: Config, c: Option[String]): Boolean =
    c.exists(Auth.verify(config, _))

  private def gateHtml(config: Config, c: Option[String])(
      body: => HtmlResp < Async
  ): HtmlResp < Async =
    if authed(config, c) then body else Sync.defer(redirect("/login"))

  private def endpoints(config: Config, repos: Repos) =

    val health =
      endpoint.get
        .in("health")
        .out(stringBody)
        .serverLogicSuccess[[A] =>> A < Async](_ => "ok")

    val loginGet =
      endpoint.get
        .in("login")
        .out(htmlOut)
        .serverLogicSuccess[[A] =>> A < Async] { _ =>
          Sync.defer(render(Views.login()))
        }

    val loginPost =
      endpoint.post
        .in("login")
        .in(formBody[Map[String, String]])
        .out(cookieOut)
        .serverLogicSuccess[[A] =>> A < Async] { form =>
          Sync.defer {
            val user = form.getOrElse("username", "")
            val pass = form.getOrElse("password", "")
            if Auth.loginValid(config, user, pass) then
              (
                StatusCode.SeeOther,
                Some("/"),
                Some(sessionCookie(Auth.issue(config))),
                ""
              )
            else
              (
                StatusCode.Ok,
                None,
                None,
                Views.login(Some("Invalid username or password"))
              )
          }
        }

    val logout =
      endpoint.post
        .in("logout")
        .out(cookieOut)
        .serverLogicSuccess[[A] =>> A < Async] { _ =>
          Sync.defer(
            (
              StatusCode.SeeOther,
              Some("/login"),
              Some(
                CookieValueWithMeta
                  .unsafeApply("", path = Some("/"), maxAge = Some(0))
              ),
              ""
            )
          )
        }

    val home =
      endpoint.get
        .in("")
        .in(cookieIn)
        .out(htmlOut)
        .serverLogicSuccess[[A] =>> A < Async] { c =>
          gateHtml(config, c)(Sync.defer(render(Views.home)))
        }

    val itemsPage =
      endpoint.get
        .in("items")
        .in(cookieIn)
        .out(htmlOut)
        .serverLogicSuccess[[A] =>> A < Async] { c =>
          gateHtml(config, c)(repos.listItems.map(xs => render(Views.items(xs))))
        }

    val itemPage =
      endpoint.get
        .in("items" / path[String]("id"))
        .in(cookieIn)
        .out(htmlOut)
        .serverLogicSuccess[[A] =>> A < Async] { case (id, c) =>
          gateHtml(config, c)(
            repos.findItem(UUID.fromString(id)).map {
              case None => notFound("Item not found")
              case Some(it) => render(Views.item(it))
            }
          )
        }

    val createItem =
      endpoint.post
        .in("items")
        .in(cookieIn)
        .in(formBody[Map[String, String]])
        .out(htmlOut)
        .serverLogicSuccess[[A] =>> A < Async] { case (c, form) =>
          gateHtml(config, c) {
            val title = form.getOrElse("title", "").trim
            val body = form.get("body").map(_.trim).filter(_.nonEmpty)
            if title.isEmpty then Sync.defer(redirect("/items"))
            else repos.insertItem(ItemCreator(title, body)).map(_ => redirect("/items"))
          }
        }

    List(
      health,
      loginGet,
      loginPost,
      logout,
      home,
      itemsPage,
      itemPage,
      createItem
    )

  /**
   * Build services and start the HTTP server, bound until the enclosing Scope releases.
   */
  def serve: Unit < (Async & Env[Config] & Scope) =
    direct {
      val config = Env.get[Config].now
      val repos = Repos.live.now
      val _ = NettyKyoServer()
        .port(config.port)
        .addEndpoints(endpoints(config, repos))
        .start()
        .now
      ()
    }
