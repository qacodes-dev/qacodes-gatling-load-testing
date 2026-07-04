package simulations

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

import protocols.HttpProtocol
import feeders.ProductFeeder
import util.Env

/**
 * Stress test: push the arrival rate upward in steps to find the capacity
 * ceiling — the point where response-time or error-rate assertions break.
 *
 * Open-model, and deliberately more aggressive than BrowseSimulation: it climbs
 * from USERS/sec to 4x USERS/sec across a series of steady levels. Under a light
 * profile (small USERS) the assertions hold and the run is green; raise USERS
 * and the same class becomes a real stress run that surfaces where the SUT
 * saturates. Same class, different intent — driven purely by parameters.
 */
class StressSimulation extends Simulation {

  before(println(s"[StressSimulation] open-model ramp-to-break | ${Env.summary}"))

  private val browse = scenario("Stress browsing")
    .feed(ProductFeeder.feeder)
    .exec(
      http("List products")
        .get("/products")
        .check(status.is(200))
    )
    .exec(
      http("Product detail")
        .get("/products/${productId}")
        .check(status.in(200, 404))
    )

  private val base = math.max(1, Env.users)

  setUp(
    browse.inject(
      incrementUsersPerSec(base.toDouble)
        .times(4)
        .eachLevelLasting(math.max(5, Env.duration / 4).seconds)
        .separatedByRampsLasting(math.max(2, Env.ramp / 4).seconds)
        .startingFrom(base.toDouble)
    )
  ).protocols(HttpProtocol.httpProtocol)
    .assertions(
      global.responseTime.percentile(99).lt(3000),
      global.failedRequests.percent.lt(5.0)
    )
}
