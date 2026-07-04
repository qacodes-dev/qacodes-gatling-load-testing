package scenarios

import io.gatling.core.Predef._
import io.gatling.core.structure.{ChainBuilder, ScenarioBuilder}
import io.gatling.http.Predef._
import scala.concurrent.duration._

import feeders.{ProductFeeder, UserFeeder}

/**
 * Reusable checkout journey: login -> browse -> add-to-cart -> checkout.
 *
 * This is the composable building block simulations wire into an injection
 * profile. It captures the auth token and cart id into the session and chains
 * them into later requests, and includes think-time pauses so a virtual user
 * resembles a real one rather than a tight loop.
 *
 * Response contract assumed of the demo shop API (repointable via BASE_URL):
 *   POST /auth/login  {username,password}      -> 200 {token, userId}
 *   GET  /products                              -> 200 [ ... ]
 *   GET  /products/{id}                         -> 200 {..}
 *   POST /cart        {productId,quantity}      -> 200/201 {cartId}
 *   POST /orders      (order.json template)     -> 200/201 {orderId}
 */
object CheckoutScenario {

  /** The chained steps, exposed separately so simulations can reuse the chain. */
  val chain: ChainBuilder =
    feed(UserFeeder.feeder)
      .exec(
        http("Login")
          .post("/auth/login")
          .body(StringBody("""{ "username": "${username}", "password": "${password}" }"""))
          .asJson
          .check(status.is(200))
          .check(jsonPath("$.token").saveAs("authToken"))
          .check(jsonPath("$.userId").optional.saveAs("userId"))
      )
      // Normalise optionally-captured values and seed derived ones so the
      // downstream EL templates always resolve, whatever the API returns.
      .exec { session =>
        session
          .set("userId", session.attributes.getOrElse("userId", "guest"))
          .set("quantity", 1)
      }
      .pause(1, 3) // think time: user lands on the dashboard

      .feed(ProductFeeder.feeder)
      .exec(
        http("Browse catalogue")
          .get("/products")
          .check(status.is(200))
      )
      .pause(1, 2) // think time: scanning the listing

      .exec(
        http("View product")
          .get("/products/${productId}")
          .check(status.in(200, 404))
      )
      .pause(1) // think time: reading the product page

      .exec(
        http("Add to cart")
          .post("/cart")
          .header("Authorization", "Bearer ${authToken}")
          .body(StringBody("""{ "productId": "${productId}", "quantity": ${quantity} }"""))
          .asJson
          .check(status.in(200, 201))
          .check(jsonPath("$.cartId").optional.saveAs("cartId"))
      )
      // Fallback cart id if the API didn't return one, so checkout still fires.
      .exec { session =>
        session.set("cartId", session.attributes.getOrElse("cartId", "cart-pending"))
      }
      .pause(1, 2) // think time: reviewing the cart

      .exec(
        http("Checkout")
          .post("/orders")
          .header("Authorization", "Bearer ${authToken}")
          .body(ElFileBody("bodies/order.json"))
          .asJson
          .check(status.in(200, 201))
          .check(jsonPath("$.orderId").optional.saveAs("orderId"))
      )

  /** Full scenario ready to inject. */
  val scn: ScenarioBuilder = scenario("Checkout journey").exec(chain)
}
