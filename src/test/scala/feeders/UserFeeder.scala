package feeders

import io.gatling.core.Predef._

/**
 * CSV feeder over `resources/data/users.csv` (username,password rows).
 *
 * The `circular` strategy wraps back to the first row once exhausted, so a run
 * with more virtual users than credential rows keeps going instead of dying
 * with "no more records". Each user is fed one distinct credential per feed().
 */
object UserFeeder {

  val feeder = csv("data/users.csv").circular
}
