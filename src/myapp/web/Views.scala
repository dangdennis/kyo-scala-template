package myapp.web

import myapp.core.Item
import scalatags.Text.all.*
import scalatags.Text.tags2

/**
 * Server-rendered admin views (ScalaTags). Tailwind is loaded from a CDN for zero-build styling.
 * Form `action`s + field `name`s match the routes in [[Server]] exactly. Each `def` returns a
 * complete HTML document string.
 */
object Views:

  private val tpe = attr("type")
  private val req = attr("required") := "required"

  private def page(titleText: String)(content: Frag*): String =
    "<!DOCTYPE html>" + html(
      head(
        meta(attr("charset") := "utf-8"),
        meta(
          attr("name") := "viewport",
          attr("content") := "width=device-width, initial-scale=1"
        ),
        tags2.title(titleText),
        script(src := "https://cdn.jsdelivr.net/npm/@tailwindcss/browser@4")
      ),
      body(cls := "min-h-screen bg-slate-50 text-slate-950 antialiased")(
        tags2.nav(cls := "border-b border-slate-200 bg-white")(
          div(
            cls := "mx-auto flex max-w-5xl items-center justify-between px-4 py-3"
          )(
            a(href := "/", cls := "font-semibold")("myapp"),
            div(cls := "flex items-center gap-4 text-sm")(
              a(href := "/items", cls := "text-slate-600 hover:text-slate-900")(
                "Items"
              ),
              form(method := "post", action := "/logout")(
                button(
                  tpe := "submit",
                  cls := "text-slate-600 hover:text-slate-900"
                )("Log out")
              )
            )
          )
        ),
        tags2.main(cls := "mx-auto max-w-5xl px-4 py-8")(content)
      )
    ).render

  private def badge(text: String): Frag =
    span(
      cls := "rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700"
    )(text)

  // ── Login ─────────────────────────────────────────────────────────────────

  def login(error: Option[String] = None): String =
    "<!DOCTYPE html>" + html(
      head(
        meta(attr("charset") := "utf-8"),
        tags2.title("myapp · Login"),
        script(src := "https://cdn.jsdelivr.net/npm/@tailwindcss/browser@4")
      ),
      body(cls := "min-h-screen bg-slate-50 text-slate-950")(
        tags2.main(
          cls := "mx-auto mt-24 max-w-md rounded-lg border border-slate-200 bg-white p-6 shadow-sm"
        )(
          h1(cls := "text-2xl font-semibold")("myapp"),
          p(cls := "mt-1 text-sm text-slate-600")("Admin login"),
          error.map(e =>
            p(cls := "mt-4 rounded-md bg-red-50 px-3 py-2 text-sm text-red-700")(
              e
            )
          ),
          form(method := "post", action := "/login", cls := "mt-6 space-y-4")(
            label(cls := "block text-sm font-medium")(
              "Username",
              input(
                tpe := "text",
                name := "username",
                req,
                cls := "mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
              )
            ),
            label(cls := "block text-sm font-medium")(
              "Password",
              input(
                tpe := "password",
                name := "password",
                req,
                cls := "mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
              )
            ),
            button(
              tpe := "submit",
              cls := "w-full rounded-md bg-slate-900 px-3 py-2 text-white"
            )("Log in")
          )
        )
      )
    ).render

  // ── Home ──────────────────────────────────────────────────────────────────

  def home: String =
    page("myapp")(
      h1(cls := "text-2xl font-semibold")("myapp"),
      p(cls := "mt-2 text-slate-600")(
        "A Scala 3 / Kyo + Tapir + Magnum starter. Edit these views and routes."
      ),
      a(href := "/items", cls := "mt-4 inline-block text-blue-700 underline")(
        "View items →"
      )
    )

  // ── Items ─────────────────────────────────────────────────────────────────

  def items(all: Vector[Item]): String =
    page("Items · myapp")(
      h1(cls := "text-2xl font-semibold")("Items"),
      form(
        method := "post",
        action := "/items",
        cls := "mt-6 space-y-3 rounded-lg border border-slate-200 bg-white p-4"
      )(
        input(
          tpe := "text",
          name := "title",
          req,
          attr("placeholder") := "Title",
          cls := "block w-full rounded-md border border-slate-300 px-3 py-2"
        ),
        textarea(
          name := "body",
          attr("placeholder") := "Body (optional)",
          cls := "block w-full rounded-md border border-slate-300 px-3 py-2"
        )(""),
        button(
          tpe := "submit",
          cls := "rounded-md bg-slate-900 px-3 py-2 text-white"
        )("Create item")
      ),
      div(cls := "mt-6 space-y-2")(
        if all.isEmpty then p(cls := "text-slate-500")("No items yet.")
        else
          all.map(item =>
            a(
              href := s"/items/${item.id}",
              cls := "flex items-center justify-between rounded-md border border-slate-200 bg-white px-4 py-3 hover:bg-slate-50"
            )(
              span(cls := "font-medium")(item.title),
              badge(item.status)
            )
          )
      )
    )

  def item(it: Item): String =
    page(s"${it.title} · myapp")(
      a(href := "/items", cls := "text-sm text-slate-600")("← Items"),
      h1(cls := "mt-2 text-2xl font-semibold")(it.title),
      p(cls := "mt-1")(badge(it.status)),
      it.body.map(b => p(cls := "mt-4 whitespace-pre-wrap")(b))
    )
