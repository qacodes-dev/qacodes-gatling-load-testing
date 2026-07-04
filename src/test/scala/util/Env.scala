package util

/**
 * Runtime configuration for the suite, resolved once at simulation build time.
 *
 * Every value is read from a System property first (`-DBASE_URL=...`) then the
 * environment (`BASE_URL=...`), then falls back to a light-profile default.
 * This is what lets the *same* simulation class serve a local smoke run, a CI
 * light run, and a full load run — nothing is hard-coded.
 *
 * Only BASE_URL is conceptually required; it defaults to the demo shop API so a
 * bare `sbt Gatling/test` still resolves to a valid target.
 */
object Env {

  /** System property wins over env var; blank values are treated as unset. */
  private def read(key: String): Option[String] =
    sys.props.get(key).orElse(sys.env.get(key)).map(_.trim).filter(_.nonEmpty)

  private def readInt(key: String, default: Int): Int =
    read(key).map(_.toInt).getOrElse(default)

  /** Root URL of the API under test, applied to the http protocol builder. */
  val baseUrl: String = read("BASE_URL").getOrElse("https://api.demo-shop.dev")

  /** Target virtual users: concurrent users (closed) or arrival count (open). */
  val users: Int = readInt("USERS", 5)

  /** Ramp-up period (seconds) before the steady-state hold. */
  val ramp: Int = readInt("RAMP", 10)

  /** Steady-state hold duration (seconds) for constant-load / constant-rate. */
  val duration: Int = readInt("DURATION", 30)

  /** One-line banner printed by simulations so runs are self-documenting. */
  def summary: String =
    s"BASE_URL=$baseUrl USERS=$users RAMP=${ramp}s DURATION=${duration}s"
}
