package myapp.repl

import kyo.*
import myapp.core.Config

/**
 * Helpers for running Kyo effects interactively — from the REPL (`scala repl .`) or a Metals
 * worksheet (`*.worksheet.sc`). Kyo programs are descriptions (`A < Effects`); these execute one to
 * its value, blocking, so you can see real results without writing a `KyoApp`.
 *
 * Examples (REPL or worksheet):
 * {{{
 * import myapp.repl.Repl.*
 * import kyo.*
 *
 * run(direct(21 * 2))                       // 42
 * run(Console.printLine("hi"))              // prints, returns ()
 * runEnv(myapp.storage.Migrations.run)      // loads Config from .env, runs Flyway
 * runEnv(direct(myapp.storage.Repos.live.now.listItems.now))
 * }}}
 */
object Repl:

  /**
   * Run an effect to its value, blocking. Handles Sync/Async, scoped resources and Abort.
   */
  def run[A](effect: A < (Async & Abort[Throwable] & Scope)): A =
    import AllowUnsafe.embrace.danger
    KyoApp.Unsafe.runAndBlock(Duration.Infinity)(Scope.run(effect)).getOrThrow

  /** Run an effect that reads `Env[Config]`, supplying the given config. */
  def runWith[A](config: Config)(
      effect: A < (Async & Abort[Throwable] & Scope & Env[Config])
  ): A =
    run(Env.run(config)(effect))

  /**
   * Load `Config` from `.env` + the environment, then run an effect that needs it.
   */
  def runEnv[A](
      effect: A < (Async & Abort[Throwable] & Scope & Env[Config])
  ): A =
    runWith(run(Config.load))(effect)
