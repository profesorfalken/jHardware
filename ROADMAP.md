# jHardware roadmap

This roadmap records the planned evolution of jHardware after the 1.2.0
release (tag `v1.2.0`). It is a maintainer document; integrators should follow
the README and the GitHub Releases notes.

## Guiding principles

- **Inventory first.** jHardware returns hardware inventory and diagnostics
  snapshots. Live metrics are opt-in and must not change inventory semantics.
- **Stay a complement, not an OSHI clone.** OSHI remains the better backend for
  full system-wide live metrics and processes. jHardware should not absorb
  process management; that belongs to jProcesses/OSHI.
- **Java 8 through 1.x.** No `record`, sealed types or newer language features
  in 1.x. Modern language/API breaks belong to 2.0.0.
- **Never invent a zero.** If a platform cannot provide a value, return `null`
  (or an empty collection) plus a warning where meaningful.
- **Compatibility by default.** 1.x releases are additive and binary/source
  compatible. Serialized snapshots are explicitly not a cross-version contract.
- **Validated on real runners.** Linux and Windows CI run real-provider smoke
  tests; Windows-only and Linux-only fixtures are marked as such.

## 1.3.0 — dependency refresh and Windows parity (in progress)

- Update runtime/test dependencies: WMI4Java 1.7.1, jSensors 4.0.1,
  jPowerShell 3.3.1, JNA 5.19.1, SLF4J 2.0.20 and JUnit Jupiter 5.14.5.
- Refresh Maven plugins (keeping stable, non-beta lines).
- Bump GitHub Actions to v5 and add Dependabot for Maven and Actions.
- Add Windows per-interface network counters (bytes, packets, errors and
  discards) matched through the WMI adapter, with a warning only when no
  interface receives counters.
- Document the jSensors 4 / .NET Framework prerequisite for Windows temperature
  sensing as an optional, degradable capability.

Exit criteria: `mvn clean verify` green on Java 8 and on the
Linux/Windows CI matrix (JDK 8/11/17/21); `japicmp` against 1.2.0 shows no
incompatible changes.

## 1.4.0 — opt-in live metrics

Add a metrics layer without disturbing the inventory models:

- CPU load globally and per logical core, plus raw ticks
  (user/nice/system/idle/iowait/irq/softirq/steal) with delta helpers.
- Disk I/O counters: bytes and operations read/written, busy time where exposed.
- Unified network counters on both platforms.
- Timestamps on samples and an explicit counter-reset/overflow policy.
- Java 8-compatible immutable sample types (no `record` in 1.x).

Acceptance criteria:

- Two samples 2 s apart produce load/rates consistent with `top` / Task Manager
  within ±10 %.
- A decreasing counter is treated as a reset, never as a negative rate.
- Missing permission/counter yields `null`/`unknown`, never a silent `0`.
- Integration tests run on Linux and Windows CI.

## 1.5.0 — platform depth and hardening

- Multiple batteries.
- Disk health/SMART where the platform exposes it without elevation hacks.
- Linux memory pressure (PSI) where available.
- Bounded filesystem queries so hung NFS/FUSE/autofs mounts cannot block a
  snapshot indefinitely.
- Optional sensor details through jSensors (package/core/fan) with explicit
  availability reasons.
- Privacy redaction policy for serials, UUIDs, hostnames, MAC/IPs and raw
  payloads (`fullInfo`).
- Windows performance work: collapse repeated WMI/PowerShell calls, negative
  dxdiag caching, and documented latency expectations.

## 2.0.0 — API modernization (breaking, by design)

Only with an explicit major-release decision:

- Immutable models with builders; numeric/enum types instead of `String`.
- Provider registry/SPI instead of duplicated factory switches.
- Split inventory snapshots from live metrics; add capture timestamps.
- Decide the minimum Java version (candidates: 11 or 17). Only then may
  `record` and other modern features be used.
- Decide macOS for real: either supported and CI-validated, or remove the
  `MACOS` family instead of promising it.
- Redaction on by default for identifiers in raw payloads.

## Dependency policy

- Runtime stack is pinned in `pom.xml` properties; Dependabot proposes updates
  weekly, grouped by reviewability rather than merged blindly.
- Major dependency jumps (for example jSensors 4) are released separately from
  minor refreshes and validated on Java 8 plus Windows CI.
- Stay off beta plugin lines for release builds.
- Keep JUnit on the 5.x/Java 8 line through 1.x; JUnit 6 needs Java 17.
