package protocols

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import util.Env

/**
 * Shared HTTP protocol reused by every simulation.
 *
 * Centralising the protocol keeps simulations thin: base URL, common headers,
 * content type and connection behaviour live here once. `baseUrl` comes from
 * the BASE_URL env/property so the target can be repointed without code changes.
 */
object HttpProtocol {

  val httpProtocol = http
    .baseUrl(Env.baseUrl)
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")
    .acceptEncodingHeader("gzip, deflate")
    .userAgentHeader("qacodes-gatling-load-testing/1.0")
    // Reuse connections (keep-alive) across a virtual user's request chain
    // rather than opening a fresh socket per request.
    .shareConnections
    // Don't fire the default external warm-up request; keeps runs hermetic.
    .disableWarmUp
}
