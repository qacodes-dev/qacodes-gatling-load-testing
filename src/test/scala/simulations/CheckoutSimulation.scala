package simulations

import io.gatling.core.Predef._
import scala.concurrent.duration._

import protocols.HttpProtocol
import scenarios.CheckoutScenario
import util.Env

/**
 * End-to-end checkout journey under a CLOSED-model injection profile.
 *
 * Closed model = a fixed population of concurrent users (as in a load test that
 * mirrors "N users on the site at once"). We ramp concurrency up to USERS over
 * RAMP seconds, then hold it for DURATION seconds. All three knobs come from the
 * environment, so this one class serves a smoke run and a full load run.
 *
 * Assertions on setUp turn the run into a pass/fail SLA gate — a breach sets a
 * non-zero exit code and fails CI.
 */
class CheckoutSimulation extends Simulation {

  before(println(s"[CheckoutSimulation] closed-model | ${Env.summary}"))

  setUp(
    CheckoutScenario.scn.inject(
      rampConcurrentUsers(1).to(Env.users).during(Env.ramp.seconds),
      constantConcurrentUsers(Env.users).during(Env.duration.seconds)
    )
  ).protocols(HttpProtocol.httpProtocol)
    .assertions(
      // Loose, CI-friendly budgets — illustrative SLAs, not tuned targets.
      global.responseTime.percentile(95).lt(2000),
      global.responseTime.max.lt(15000),
      global.failedRequests.percent.lt(1.0),
      forAll.failedRequests.percent.lt(5.0)
    )
}
