# Quality Forge Selenium

An original, production-style UI automation framework for the public SauceDemo application. It uses Java 17,
Selenium 4, TestNG, Maven, Selenium Grid, GitHub Actions, Allure, JUnit XML, PDF reporting, SMTP notification,
screenshots, Grid video, browser logs, framework logs, and per-test WebDriver command traces.

This is a clean-room design. It is not a clone of the reference repository; see
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) for the limited reference inputs and attribution.

## Design goals

- One WebDriver per thread with guaranteed cleanup
- Explicit waits and behavior-oriented page/component APIs
- Local Chrome, Firefox, or Edge execution through Selenium Manager
- Remote Chrome and Firefox execution on a Docker Selenium Grid
- Parallel TestNG methods and parallel data providers with a configurable worker count
- JSON test data represented by immutable Java records
- Failure screenshots and page source, browser console logs, framework logs, and command traces
- Allure results/report, Maven Surefire JUnit XML, and a compact PDF summary
- Optional authenticated SMTP summary email with the PDF attached
- CI artifacts retained even when tests fail

## Architecture

```mermaid
flowchart TD
    T[TestNG tests] --> P[Page and component APIs]
    P --> D[Thread-local driver context]
    D --> L[Local browser]
    D --> G[Selenium Grid]
    T --> A[Artifact lifecycle]
    A --> R[Allure, JUnit XML, PDF]
    A --> X[Screenshots, logs, traces, video]
    R --> E[Optional SMTP email]
```

Framework code intentionally lives under `src/test/java`: it is test infrastructure, not production application code.
For the reasoning behind the layers and a test's journey through them, read
[`docs/FRAMEWORK_WALKTHROUGH.md`](docs/FRAMEWORK_WALKTHROUGH.md).

## Prerequisites

- JDK 17 or newer
- Maven 3.9 or newer
- Chrome, Firefox, or Edge for a local run
- Docker Engine with Compose v2 for Grid and video recording

## Run locally

Run the smoke tests in headless Chrome:

```bash
mvn clean test -Dgroups=smoke -Dbrowser=chrome -Dheadless=true
```

Run regression tests in Firefox with six workers:

```bash
mvn clean test -Dgroups=regression -Dbrowser=firefox -Dthreads=6
```

Supported browser values are `chrome`, `firefox`, and `edge`. Selenium Manager resolves the compatible local
driver automatically.

## Run on Selenium Grid with video

The helper starts a hub, one Chrome node, one Firefox node, and a video sidecar for each node. It always tears
the environment down when the run finishes.

```bash
chmod +x scripts/*.sh
TEST_GROUPS=regression THREADS=4 scripts/run-grid.sh
```

Equivalent manual execution:

```bash
mkdir -p artifacts/videos artifacts/grid-logs
chmod a+rwx artifacts/videos
docker compose -f docker-compose.grid.yml up -d
bash scripts/wait-for-grid.sh
mvn clean test -DsuiteXmlFile=grid.xml -Drun.mode=grid -Dheadless=false
docker compose -f docker-compose.grid.yml stop -t 30 chrome-video firefox-video
docker compose -f docker-compose.grid.yml logs --no-color > artifacts/grid-logs/selenium-grid.log
docker compose -f docker-compose.grid.yml down --remove-orphans
```

The provided Grid limits each browser node to one simultaneous session so every video maps cleanly to a browser
screen. Add node/video pairs or scale the topology when higher concurrency is more important than one-video-per-node.

## Reports and diagnostics

| Output | Location | Behavior |
| --- | --- | --- |
| JUnit-compatible XML | `target/reports/junit/` | Produced by Maven Surefire for every run |
| Allure raw results | `target/allure-results/` | Includes steps and diagnostic attachments |
| Allure HTML | `target/reports/allure/` | Generated with `mvn allure:report` |
| PDF summary | `target/reports/execution-summary.pdf` | Generated at the end of the TestNG suite |
| Failure screenshots | `target/artifacts/screenshots/` | PNG, captured only for failed/skipped tests |
| Failure page source | `target/artifacts/page-source/` | HTML snapshot for DOM-level diagnosis |
| Browser console | `target/artifacts/browser-logs/` | Per-test when the driver exposes browser logs |
| Framework log | `target/artifacts/logs/framework.log` | Rolling, thread-labelled Logback output |
| WebDriver trace | `target/artifacts/traces/` | Per-test Selenium command/event timeline |
| Grid recordings | `artifacts/videos/` | MP4, finalized by Selenium video sidecars before Grid shutdown |
| Grid container logs | `artifacts/grid-logs/selenium-grid.log` | Hub, node, and video-sidecar diagnostics |

Generate or open Allure after a test run:

```bash
mvn allure:report
mvn allure:serve
```

The trace is a Selenium command trace for debugging action order and failures. It is not a Playwright-style browser
state archive. Sensitive password-like arguments are redacted before trace storage.

## Email configuration

Email is disabled by default. Copy `.env.example` values into environment variables or configure equivalent GitHub
repository secrets. Never commit SMTP credentials.

```bash
export EMAIL_ENABLED=true
export SMTP_HOST=smtp.example.com
export SMTP_PORT=587
export SMTP_USERNAME=automation@example.com
export SMTP_PASSWORD='secret-from-a-vault'
export EMAIL_FROM=automation@example.com
export EMAIL_TO='qa-team@example.com,lead@example.com'
mvn clean test
```

The end-of-suite reporter sends counts, pass rate, the CI run link when available, and the PDF attachment. Required
GitHub secrets are documented directly in `.github/workflows/ui-automation.yml`; use repository variable
`EMAIL_ENABLED=true` to activate delivery.

## Configuration precedence

Runtime settings resolve in this order:

1. Java system property, such as `-Dbase.url=https://...`
2. Environment variable, such as `BASE_URL=https://...`
3. `src/test/resources/framework.properties`

Common settings:

| Property | Environment | Default |
| --- | --- | --- |
| `base.url` | `BASE_URL` | `https://www.saucedemo.com/` |
| `browser` | `BROWSER` | `chrome` |
| `headless` | `HEADLESS` | `true` |
| `run.mode` | `RUN_MODE` | `local` |
| `grid.url` | `GRID_URL` | `http://localhost:4444/wd/hub` |
| `threads` | `THREADS` | `4` |
| `retry.count` | `RETRY_COUNT` | `0` |
| `email.enabled` | `EMAIL_ENABLED` | `false` |

Retries are off by default because automatic retries can hide instability. Enable them deliberately, for example
with `-Dretry.count=1`, and track the retried result in Allure/JUnit output.

## Test suites and groups

- `src/test/resources/suites/local.xml`: method/data parallelism in one local browser family
- `src/test/resources/suites/grid.xml`: Chrome and Firefox tests dispatched to Grid
- `smoke`: critical authentication and logout coverage
- `validation`: invalid-login coverage
- `regression`: all implemented user flows

## GitHub Actions

`ui-automation.yml` provides:

- a Chrome smoke gate for pull requests and `main`
- a Chrome/Firefox Grid regression run on `main` and manual dispatch
- Grid video recording
- cached Maven and Allure dependencies
- report/diagnostic uploads even when the test step fails
- a final explicit failure after artifacts have been preserved
- optional SMTP email through encrypted repository secrets

## Adding a test

1. Put selectors and user actions in a page or reusable component; do not expose raw elements to tests.
2. Add immutable data under `src/test/resources/testdata` when the scenario is data-driven.
3. Use AssertJ assertions in the test and attach Allure metadata that helps triage.
4. Assign the appropriate TestNG groups.
5. Confirm the test passes locally and on Grid when it is browser-sensitive.

## Security and maintenance

- CI and local credentials come only from environment variables or GitHub secrets.
- The repository stores no email password, application secret, or access token.
- Docker image and Maven dependency versions are pinned for repeatability; update them through reviewed dependency PRs.
- Public demo credentials are test-only values published by SauceDemo.
