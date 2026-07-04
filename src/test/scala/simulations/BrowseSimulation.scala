package simulations

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

import protocols.HttpProtocol
import feeders.ProductFeeder
import util.Env

/**
 * Read-heavy catalogue browsing under an OPEN-model injection profile.
 *
 * Open model = an arrival rate (users per second) independent of how fast the
 * server responds — the right shape for an API throughput goal, because a
 * slowing server does not throttle the offered load (so you actually observe
 * saturation). We ramp the arrival rate up to USERS/sec over RAMP seconds, then
 * hold it for DURATION seconds.
 */
class BrowseSimulation extends Simulation {

  before(println(s"[BrowseSimulation] open-model | ${Env.summary}"))

  private val browse = scenario("Catalogue browsing")
    .feed(ProductFeeder.feeder)
    .exec(
      http("List products")
        .get("/products")
        .check(status.is(200))
    )
    .pause(1, 2)
    .exec(
      http("Product detail")
        .get("/products/${productId}")
        .check(status.in(200, 404))
    )

  setUp(
    browse.inject(
      rampUsersPerSec(1).to(Env.users).during(Env.ramp.seconds),
      constantUsersPerSec(Env.users).during(Env.duration.seconds)
    )
  ).protocols(HttpProtocol.httpProtocol)
    .assertions(
      global.responseTime.percentile(95).lt(1500),
      global.responseTime.max.lt(10000),
      global.failedRequests.percent.lt(1.0)
    )
}
