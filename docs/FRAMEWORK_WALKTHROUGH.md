# Walking Through Quality Forge

Quality Forge is easier to understand as a sequence of responsibilities than as a collection of folders. A test
describes intent, page objects translate that intent into browser behavior, the driver layer decides where the
browser lives, and the artifact layer preserves enough evidence to explain the result afterward.

## A test enters the framework

Take `LoginTest.validUserCanLogin`. The test knows the scenario and the assertion, but it does not know how to find
the username field or how a browser session is created. Its `LoginCase` arrives from JSON as an immutable record,
and its TestNG groups decide whether it belongs in smoke, validation, or regression coverage.

`BaseUiTest` surrounds that method with the session lifecycle. Before the test, it creates a unique artifact identity,
starts command tracing, obtains a driver, and opens the application. After the test, it gathers diagnostics while the
browser is still alive and then guarantees `quit()` through a `finally` block. That ordering matters: a screenshot or
page source cannot be collected from a browser that has already been closed.

```mermaid
sequenceDiagram
    participant N as TestNG
    participant B as BaseUiTest
    participant D as Driver layer
    participant P as Page API
    participant A as Artifacts
    N->>B: Begin test method
    B->>D: Create thread-bound session
    N->>P: Express user behavior
    P->>D: Execute Selenium commands
    B->>A: Collect evidence
    B->>D: Quit and remove session
```

## Pages form the behavioral boundary

The page and component classes are the framework's boundary around Selenium details. `LoginPage` owns login
locators and behavior; `InventoryPage` represents the post-login state; `AppHeader` owns navigation shared across
pages. Tests consume those behaviors instead of raw `WebElement` instances.

`BasePage` centralizes explicit waits and the small browser operations used by those objects. The framework keeps the
implicit wait at zero, so timing remains visible and predictable. When a locator or wait strategy changes, the change
stays near the UI behavior it supports rather than spreading through test methods.

## One driver belongs to one worker

Parallel execution is built around `DriverContext`, which stores WebDriver in a `ThreadLocal`. Each TestNG worker gets
its own session, and another worker cannot accidentally reuse it. `ParallelSuiteConfigurer` applies the requested
thread count to both ordinary methods and data providers, while the suite XML determines the broader shape of the run.

The driver factory is the fork in the execution path:

- In local mode it creates Chrome, Firefox, or Edge directly. Selenium Manager resolves the local driver binary.
- In Grid mode it creates a `RemoteWebDriver`, names the session with the test identity, and requests video recording.

Both paths return an event-decorated driver. `CommandTraceListener` therefore observes the same WebDriver activity
without requiring tests or page objects to care where the browser is running.

## Grid is an execution environment, not a second framework

The Grid suite declares Chrome and Firefox as TestNG tests. Docker Compose supplies a hub, one node for each browser,
and one FFmpeg video sidecar for each node. The Java architecture above the driver factory remains unchanged.

Each node permits one active session. That constraint is deliberate: the sidecar records a single browser display,
so limiting the node keeps the relationship between a session and its video understandable. Test methods can still
run concurrently because Chrome and Firefox provide separate capacity; additional node/video pairs are the scaling
unit when more parallelism is required.

Video lives in `artifacts/videos`, outside Maven's `target` tree. `mvn clean` is allowed to rebuild all Java-generated
output without deleting an active Docker bind mount. At shutdown the workflow first saves container logs, gives FFmpeg
time to finalize MP4 metadata, and verifies that at least one non-empty recording exists. Only then does it remove the
Grid. Missing video is treated as an observable CI failure rather than a silent omission.

## Evidence is part of the test lifecycle

The framework produces two kinds of evidence. Java-owned evidence follows the individual test: WebDriver traces,
browser console output, failure screenshots, and failure page source. Suite-owned evidence summarizes the run: JUnit
XML from Surefire, Allure results and HTML, the PDF execution summary, framework logs, and optional email.

Grid-owned evidence is kept separately because it outlives the Maven build directory:

| Producer | Evidence | Location |
| --- | --- | --- |
| Test lifecycle | screenshots, page source, console, command traces | `target/artifacts/` |
| Maven and TestNG | JUnit XML, Allure, PDF | `target/reports/`, `target/allure-results/` |
| Docker Grid | recordings and container logs | `artifacts/videos/`, `artifacts/grid-logs/` |

Allure is the investigative view, JUnit XML is the CI-compatible result contract, and the PDF is the compact human
summary. They represent the same execution for different audiences rather than competing report systems.

## Configuration has one direction

`FrameworkSettings` resolves each value from a Java system property, then an environment variable, then the checked-in
defaults. This lets a developer, CI job, or container override behavior without editing source. The rest of the code
asks the settings object for typed concepts such as the Grid URL, timeout, thread count, or artifact directory.

Email follows the same boundary. It is disabled by default; when enabled, secrets come from the environment and the
suite reporter sends the already-generated PDF. Reporting remains useful even when no mail server is configured.

## Where the framework can grow

A new user journey normally adds or extends a page/component API, adds scenario data when variation belongs outside
the code, and introduces a focused TestNG test with meaningful groups. A new browser execution environment belongs in
the driver/Grid layer. A new diagnostic format belongs in the artifact or reporting layer.

Those seams are intentional. They keep product behavior, browser infrastructure, concurrency, and evidence generation
independent enough to evolve without turning every test change into a framework change.
