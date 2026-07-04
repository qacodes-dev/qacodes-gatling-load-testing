# qacodes-gatling-load-testing

[![Gatling load test](https://github.com/qacodes-dev/qacodes-gatling-load-testing/actions/workflows/gatling.yml/badge.svg)](https://github.com/qacodes-dev/qacodes-gatling-load-testing/actions/workflows/gatling.yml)

A production-style **[Gatling](https://gatling.io) load-testing suite in Scala, driven through sbt**, demonstrating the full performance-testing lifecycle against a demo REST API: modelling user journeys as scenarios, feeding realistic data through CSV and JSON feeders, shaping traffic with open- and closed-model injection profiles, enforcing latency and error-rate thresholds via assertions, and publishing the Gatling HTML report.

The point is to show what a maintainable, CI-integrated performance suite looks like — not a one-off script, but a reusable framework where **injection profiles, thresholds, and environments are all parameterised**, so the *same* simulations run as a smoke check locally and a full load test in the pipeline.

> Sample project for **[qa.codes → Project Samples → Gatling load testing](https://qa.codes/practice/project-samples/gatling-load-testing)**.

## Overview

The target system under test is a **demo shop / e-commerce REST API**, addressed via `BASE_URL` (default example `https://api.demo-shop.dev`). The suite is fully data-driven and parameterised, so the target can be repointed entirely through `BASE_URL` with no code changes.

The suite models a realistic journey — **login → browse → add-to-cart → checkout** — and ships two-to-three runnable simulations plus shared building blocks:

- **`CheckoutSimulation`** — end-to-end checkout under a **closed-model** profile (concurrent users).
- **`BrowseSimulation`** — read-heavy catalogue browsing under an **open-model** profile (arrival rate).
- **`StressSimulation`** *(optional)* — ramps arrival rate upward to surface the capacity ceiling.

Because a live public endpoint is not guaranteed stable for CI, the workflow starts a tiny standard-library **[stub](ci/stub_server.py)** and points `BASE_URL` at it. Local and full runs target the demo shop API via `BASE_URL`.

## Prerequisites

- **JDK 17 or later** (Temurin/OpenJDK) on the `PATH` — check with `java -version`.
- **sbt 1.9 or later** — check with `sbt --version`. (**Maven 3.9+** is a supported alternative entry point.)
- Basic Scala (`val`/`def`, method chaining); deep Scala is not required.
- Git, and a GitHub account for CI.
- A reachable target API (the demo API URL, or your own via `BASE_URL`).

## Install

```bash
# 1. Clone
git clone https://github.com/qacodes-dev/qacodes-gatling-load-testing.git
cd qacodes-gatling-load-testing

# 2. Confirm the JDK (expect 17+)
java -version

# 3. Confirm sbt
sbt --version

# 4. Resolve the Gatling plugin and dependencies
sbt update

# 5. Copy environment config
cp .env.example .env      # or export the variables in your shell

# 6. Set BASE_URL to your target API in .env, then load it into the shell.
#    (sbt reads the process environment, not the .env file itself.)
set -a; source .env; set +a

# 7. Verify with a short smoke run
USERS=1 DURATION=10 sbt Gatling/test
```

A smoke run completes in well under a minute and writes an HTML report under `target/gatling/`.

> **No live demo-shop API to hand?** The example `https://api.demo-shop.dev`
> is illustrative. To get a green smoke run locally, start the bundled stub
> (standard-library Python, no install) and point `BASE_URL` at it — this is the
> exact same stub CI uses:
>
> ```bash
> python3 ci/stub_server.py 8080 &
> BASE_URL=http://127.0.0.1:8080 USERS=1 DURATION=10 sbt Gatling/test
> ```

### Maven alternative

A [`pom.xml`](pom.xml) mirrors the sbt build for the documented Maven entry point,
so the same simulations under `src/test/scala` also run with:

```bash
BASE_URL=http://127.0.0.1:8080 mvn gatling:test -Dgatling.simulationClass=simulations.CheckoutSimulation
```

## Run commands

| Purpose | Command |
| --- | --- |
| Run all simulations | `sbt Gatling/test` |
| Run a single simulation | `sbt "Gatling/testOnly simulations.CheckoutSimulation"` |
| Run a smoke-sized load locally | `USERS=5 RAMP=10 DURATION=30 sbt "Gatling/testOnly simulations.CheckoutSimulation"` |
| Run a full load profile | `USERS=500 RAMP=60 DURATION=300 sbt Gatling/test` |
| Open the generated HTML report | `open target/gatling/*/index.html` |
| Run via Maven instead of sbt | `mvn gatling:test -Dgatling.simulationClass=simulations.CheckoutSimulation` |

- **`sbt Gatling/test`** — compiles and executes every `Simulation` on the classpath, then writes the HTML report.
- **`Gatling/testOnly <FQN>`** — targets one `Simulation` class by its fully qualified name; the usual dev inner loop.
- **Smoke run** — overrides injection parameters via env / System properties for a fast sanity check.
- **Full load** — ramps to the target concurrency/rate and holds for the configured duration.
- Gatling writes a **timestamped report folder per run** under `target/gatling`.

## Environment configuration

All four values are read from **System properties / environment at simulation build time — never hard-coded** (see [`util/Env.scala`](src/test/scala/util/Env.scala)). Only `BASE_URL` is required; the rest have sane defaults so a bare `sbt Gatling/test` still runs a light profile.

| Variable | Required | Description | Example |
| --- | --- | --- | --- |
| `BASE_URL` | yes | Root URL of the API under test, applied to the http protocol builder | `https://api.demo-shop.dev` |
| `USERS` | no | Target virtual users (concurrent users for the closed model, or arrival count for the open model) | `500` |
| `RAMP` | no | Ramp-up period in seconds before the steady-state hold | `60` |
| `DURATION` | no | Steady-state hold duration in seconds | `300` |

A System property wins over an environment variable of the same name, e.g. `sbt -DUSERS=50 Gatling/test`. Defaults: `USERS=5`, `RAMP=10`, `DURATION=30`.

## Folder structure

```
build.sbt                                             sbt build: Gatling plugin, Scala version, dependencies
pom.xml                                               Maven build mirroring build.sbt (alternative entry point)
project/plugins.sbt                                   registers the gatling-sbt plugin
project/build.properties                              pins the sbt version
.env.example                                          template for BASE_URL, USERS, RAMP, DURATION — copy to .env
src/test/scala/simulations/                           Simulation classes — one per performance test entry point
  CheckoutSimulation.scala                            end-to-end checkout, closed-model injection + assertions
  BrowseSimulation.scala                              read-heavy browsing, open-model arrival-rate profile
  StressSimulation.scala                              (optional) ramp arrival rate to find the capacity ceiling
src/test/scala/scenarios/                             reusable ScenarioBuilder chains shared across simulations
  CheckoutScenario.scala                              login → browse → add-to-cart → checkout request chain
src/test/scala/feeders/                               feeder definitions wrapping data files with feed strategies
  UserFeeder.scala                                    CSV feeder of credentials using a circular strategy
  ProductFeeder.scala                                 JSON feeder of products using a random strategy
src/test/scala/protocols/HttpProtocol.scala           shared http protocol: baseUrl, headers, content type, keep-alive
src/test/scala/util/Env.scala                         reads BASE_URL/USERS/RAMP/DURATION from props/env with defaults
src/test/resources/data/                              CSV and JSON data files consumed by feeders
  users.csv                                           username/password rows fed one-per-user into scenarios
  products.json                                       product catalogue records fed at random into browse/checkout
src/test/resources/bodies/order.json                  templated checkout payload filled from session values (Gatling EL)
src/test/resources/gatling.conf                       Gatling engine settings: timeouts, pooling, charset
ci/stub_server.py                                     stdlib demo-shop stub used as the SUT in CI
.github/workflows/gatling.yml                         CI: JDK setup, run simulations, upload HTML report
```

## Architecture

**Simulation → Scenario → Feeder, layered over an HTTP protocol.** A Gatling test is a `Simulation` that wires together an HTTP protocol (base URL, shared headers), one or more `Scenario`s (the chained steps a virtual user performs), `Feeder`s (data sources injecting unique values per user), and an **injection profile** defining how virtual users arrive over time. Assertions on the `setUp` block turn the run into a pass/fail gate; the HTML report is written on completion.

- **`simulations/`** — each `Simulation` defines protocol + `setUp` with injection and assertions.
- **`scenarios/`** — reusable `ScenarioBuilder` chains composed into simulations; capture the auth token and cart id into the session and chain them into later requests, with **think-time** `pause`s between steps.
- **`feeders/`** — CSV credentials via a **circular** strategy (distinct account per user, wraps around) and product data via a **random** strategy (varied items each iteration).
- **`protocols/`** — the shared `http` builder: baseUrl, common headers, content type, connection reuse.
- **`resources/bodies/`** — JSON request-body templates resolved with Gatling EL (`${sessionKey}`) from feeder and captured session values.

**Open vs closed model.** Prefer **open-model** profiles (`rampUsersPerSec` / `constantUsersPerSec`) for API throughput goals — a slowing server doesn't throttle the offered load, so you actually observe saturation. Use **closed-model** (`rampConcurrentUsers` / `constantConcurrentUsers`) for fixed concurrent-user simulations. This suite demonstrates both.

**One class, many intents.** Because users/ramp/duration are all parameters, the *same* `CheckoutSimulation` serves a smoke check (`USERS=1`), a load run (`USERS=500`), and everything in between — split by intent (smoke, load, stress) purely through parameters.

## Assertions (SLA gate)

Assertions are attached to each `setUp` so a run is pass/fail, not a chart to eyeball. They appear as pass/fail rows in the HTML report and set the process exit code (so CI fails when SLAs are breached). Example budgets (illustrative, kept CI-friendly):

```scala
global.responseTime.percentile(95).lt(2000)   // p95 latency budget (ms)
global.responseTime.max.lt(15000)             // worst-case ceiling (ms)
global.failedRequests.percent.lt(1.0)         // overall error-rate budget
forAll.failedRequests.percent.lt(5.0)         // per-request error-rate budget
```

## Reporting

- Gatling writes a **self-contained HTML report** per run to `target/gatling/<simulation>-<timestamp>/index.html` with response-time distributions, percentiles, throughput, and error breakdowns over time.
- The report charts active users, requests per second, and response-time percentiles (p50/p95/p99) so bottlenecks and saturation points are visible at a glance.
- Assertions declared in `setUp` appear as pass/fail rows and set the exit code — turning a run into a CI gate.
- The console prints a live summary during the run and a final aggregate (requests, KO count, mean/percentile response times) on completion.
- In CI, the whole `target/gatling` directory is uploaded as an artifact (`if: always()`), so results are inspectable without a local run.

Open the latest report locally with:

```bash
open target/gatling/*/index.html
```

## Continuous integration

[`.github/workflows/gatling.yml`](.github/workflows/gatling.yml):

- Triggers on `push`, `pull_request`, and `workflow_dispatch` (for on-demand load runs).
- Uses `actions/setup-java@v4` with the **Temurin** distribution pinned to **JDK 17**, plus sbt dependency caching.
- Passes `USERS` / `RAMP` / `DURATION` as env so **PR/push runs use a light smoke profile**; `workflow_dispatch` inputs let a manual run dial up a full load profile.
- Starts the demo-shop **stub** and points `BASE_URL` at it (or at the `BASE_URL` repository secret when set), so the job is hermetic and green.
- Runs `sbt Gatling/test` — assertion failures propagate a non-zero exit code and fail the job when SLAs are breached.
- Uploads the `target/gatling` report directory with `actions/upload-artifact@v4` on **every** run, including failures (`if: always()`).

`BASE_URL` and any auth secrets should be provided as **GitHub Actions repository secrets** rather than committed.

## License

[MIT](LICENSE) © qa.codes
