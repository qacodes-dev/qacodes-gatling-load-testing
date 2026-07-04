package feeders

import io.gatling.core.Predef._

/**
 * JSON feeder over `resources/data/products.json` (an array of product records).
 *
 * The `random` strategy hands each iteration a randomly chosen product, so
 * browse and checkout flows exercise varied catalogue items rather than
 * hammering a single SKU. Each record's keys (productId, productName, price)
 * become session attributes usable in EL, e.g. `${productId}`.
 */
object ProductFeeder {

  val feeder = jsonFile("data/products.json").random
}
