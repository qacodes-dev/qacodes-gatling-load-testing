// Gatling load-testing suite — sbt build definition.
//
// The `gatling-sbt` plugin (registered in project/plugins.sbt) adds the
// `Gatling` configuration. Simulations live under src/test/scala and are run
// with `sbt Gatling/test` or `sbt "Gatling/testOnly <fqn>"`.
//
// Maven 3.9+ is a supported alternative entry point via the gatling-maven-plugin;
// see README. The canonical runner is sbt.

ThisBuild / scalaVersion := "2.13.14"

// Gatling artifact versions. gatling-sbt 4.18.x aligns with Gatling 3.13.x.
val gatlingVersion = "3.13.5"

lazy val root = (project in file("."))
  .enablePlugins(GatlingPlugin)
  .settings(
    name         := "qacodes-gatling-load-testing",
    organization := "codes.qa",
    version      := "1.0.0",

    // Gatling test framework + Highcharts report renderer live in the Test scope;
    // the Gatling configuration extends Test, so these are on the simulation classpath.
    libraryDependencies ++= Seq(
      "io.gatling.highcharts" % "gatling-charts-highcharts" % gatlingVersion % Test,
      "io.gatling"            % "gatling-test-framework"     % gatlingVersion % Test
    ),

    // Keep compiler output tidy but strict enough to catch real mistakes.
    scalacOptions ++= Seq(
      "-encoding", "UTF-8",
      "-deprecation",
      "-feature"
    )
  )
