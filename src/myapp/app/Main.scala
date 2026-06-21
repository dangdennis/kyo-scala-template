package myapp.app

import kyo.*
import myapp.core.Config
import myapp.storage.Migrations
import myapp.web.Server

/**
 * Application entrypoint: load Config, run Flyway migrations, start the HTTP server, and block.
 */
object Main extends KyoApp:
  run {
    direct {
      val config = Config.load.now
      Env
        .run(config) {
          direct {
            Console
              .printLine(s"myapp starting on http://localhost:${config.port}")
              .now
            Migrations.run(config).now
            Server.serve.now
            // Keep the process alive; the Netty server is bound by the enclosing Scope.
            Async.sleep(Duration.Infinity).now
          }
        }
        .now
    }
  }
