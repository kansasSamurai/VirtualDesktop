# VirtualDesktop: project roadmap

Project-wide direction. Feature-level plans live next to each feature:

- [SmartGrid](features/smartgrid/ROADMAP.md)
- [LayeredDiagramTool](features/layereddiagramtool/ROADMAP.md)
- [AppStage](features/appstage/ROADMAP.md)
- [AI Helper](features/ai_helper/ROADMAP.md)
- [Chess](features/chess/ROADMAP.md)

## Summary

| Item | Status |
|---|---|
| [Dual version strategy (java8 / java9+)](#dual-version-strategy) | Planned |
| [Embedded server and Spring Boot](#embedded-server-and-spring-boot) | Planned |

## Dual version strategy

Two parallel versions are planned:

1. **Java 8 compatible** (`virtualdesktop-java8`): maintains compatibility with legacy dependencies.
2. **Java 9+ compatible** (`virtualdesktop-java9`): uses modern Java features and targets current Java releases.

The java8 project has been the baseline historically, and the two are not currently kept in sync.
The java9 project is expected to become the primary baseline.

First step: overlay the java8 code onto the java9 project.

## Embedded server and Spring Boot

The embedded HTTP server is the communication layer between the desktop JVM and browser-based
tools (see "Tool UI Modes" in `CLAUDE.md`). No browser-based or hybrid tools exist yet.

Intended design:

- **java8:** a lightweight HTTP server (currently Jetty-based; see `SpecJetty`).
- **java9+:** Spring Boot in place of the lightweight server. Spring Boot 3.x requires Java 17, so
  it can only live on this track (Spring Boot 2.7.x is the last line that runs on Java 8).
- **Ideal:** both share the underlying communication code and infrastructure, and only the server
  host differs.
- **Accepted fallback:** if sharing costs too much time, server-backed tool features ship in the
  java9 project only. Design elegance must not block delivery.

Open items:

- Confirm what the java8 server is, since `SpecJetty` is the only server code found there.
- Define the shared communication interface before choosing a host, if sharing is pursued.
