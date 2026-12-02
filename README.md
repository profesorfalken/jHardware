# jHardware

![](https://img.shields.io/maven-central/v/org.jhardware/jHardware.svg)
[![CI](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml)
[![Javadoc](https://javadoc.io/badge2/org.jhardware/jHardware/javadoc.svg)](https://javadoc.io/doc/org.jhardware/jHardware)
![](https://img.shields.io/badge/Java-8%2B-orange)
![](https://img.shields.io/github/license/profesorfalken/jHardware.svg)

Cross-platform hardware information for Java. jHardware returns typed snapshots
for the CPU, memory, BIOS, motherboard, operating system, network interfaces,
displays and graphics cards, plus the raw data when you need it.

**Version 1.1.0 supports Java 8+ on Linux and Windows.** macOS is not supported
in 1.x.

## Installation

Maven:

```xml
<dependency>
    <groupId>org.jhardware</groupId>
    <artifactId>jHardware</artifactId>
    <version>1.1.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'org.jhardware:jHardware:1.1.0'
```

## Quick start

```java
import org.jutils.jhardware.HardwareInfo;
import org.jutils.jhardware.model.ProcessorInfo;

ProcessorInfo cpu = HardwareInfo.getProcessorInfo();

System.out.println("Model: " + cpu.getModelName());
System.out.println("Cores: " + cpu.getNumCores());
System.out.println("Temperature: " + cpu.getTemperature());

for (String warning : cpu.getWarnings()) {
    System.out.println("Warning: " + warning);
}
```

Every component uses the same pattern:

```java
HardwareInfo.getMemoryInfo();
HardwareInfo.getBiosInfo();
HardwareInfo.getMotherboardInfo();
HardwareInfo.getOSInfo();
HardwareInfo.getNetworkInfo();
HardwareInfo.getDisplayInfo();
HardwareInfo.getGraphicsCardInfo();
```

By default each call performs a fresh read. No cache is needed for one-shot
checks.

## Optional: aggregate snapshot

If you need several components at once, use a snapshot:

```java
import java.util.Map;
import org.jutils.jhardware.HardwareInfo;
import org.jutils.jhardware.HardwareSnapshot;
import org.jutils.jhardware.info.InfoType;
import org.jutils.jhardware.model.ComponentInfo;

HardwareSnapshot snapshot = HardwareInfo.getSnapshot();

System.out.println(snapshot.getProcessor().getModelName());
System.out.println(snapshot.getMemory().getTotalMemoryBytes());
System.out.println(snapshot.getOs().getLastBootInstant());
```

The snapshot contains all eight components and can also be queried by type:

```java
ComponentInfo cpu = snapshot.get(InfoType.PROCESSOR);
Map<InfoType, ComponentInfo> all = snapshot.getAll(); // unmodifiable
```

Components are read sequentially, so a snapshot is not an atomic view of the
machine. `HardwareInfo.getSnapshot()` uses the non-caching static service.

## Optional: TTL cache

For dashboards or repeated polling, enable a time-to-live cache explicitly:

```java
import java.time.Duration;
import org.jutils.jhardware.CachePolicy;
import org.jutils.jhardware.HardwareInfoService;
import org.jutils.jhardware.HardwareSnapshot;
import org.jutils.jhardware.model.ProcessorInfo;
import org.jutils.jhardware.util.OsFamily;
import org.jutils.jhardware.util.SystemCommandRunner;

HardwareInfoService service = new HardwareInfoService(
        OsFamily.current(),
        new SystemCommandRunner(),
        CachePolicy.ttl(Duration.ofSeconds(30)));

ProcessorInfo cpu = service.getProcessorInfo();
HardwareSnapshot snapshot = service.getSnapshot();

// Force fresh values when needed
service.invalidateAll();
```

Caching is disabled by default. `CachePolicy.ttl(Duration)` enables it;
`CachePolicy.disabled()` keeps the one-shot behavior. Cached component objects
are shared and must be treated as read-only.

## Typed accessors

Raw string getters remain available. Common values also have parsed accessors:

| Type | Accessor | Return |
|---|---|---|
| `ProcessorInfo` | `getMhzValue()` | `Double` MHz |
| `ProcessorInfo` | `getNumCoresValue()` | `Integer` cores |
| `ProcessorInfo` | `getTemperatureCelsius()` | `Double` °C |
| `Display` | `getWidth()` / `getHeight()` | `Integer` pixels |
| `OSInfo` | `getLastBootInstant()` | `Instant` |

They return `null` when the value is missing or cannot be parsed.

## Data semantics

- Typed getters return `null` when a value is unavailable; collections are empty,
  never `null`.
- `getWarnings()` explains non-fatal omissions.
- `getFullInfo()` exposes every raw key/value pair for the component.
- Memory provides both the platform string and normalized `*Bytes` values.
- Temperatures are Celsius, or `NOT DETECTED`.
- Display modes use `WIDTHxHEIGHT@REFRESH`, for example `1920x1080@60.00`.
- Network types are `ethernet`, `wireless`, `bridge`, `loopback`,
  `point-to-point` or `virtual`.

Missing optional tools produce empty values and warnings instead of exceptions.

## Platform support

| Component | Linux | Windows |
|---|---|---|
| CPU | Yes | Yes |
| Memory | Yes | Yes |
| BIOS | Yes | Yes |
| Motherboard | Yes | Yes |
| Operating system | Yes | Yes |
| Network interfaces | Yes | Yes |
| Displays | Yes | Yes |
| Graphics cards | Yes | Yes |

Linux reads `/proc` and `/sys`. Optional tools improve the result when present:

- `xrandr` for refresh rates.
- `lshw` or `lspci` for graphics-card names.
- `dmidecode` for BIOS/motherboard details.
- `lsb_release` when `/etc/os-release` is missing.

No provider invokes `sudo`.

Windows uses WMI, PowerShell and `dxdiag`. JNA may print a native-access warning
on JDK 24+; the `jar-with-dependencies` manifest enables native access for
standalone runs. Per-interface traffic counters are not available through the
JDK, so Windows network snapshots include a warning.

macOS is not supported in 1.x.

## Error handling

- An unsupported OS throws `UnsupportedOperatingSystemException`.
- A missing optional command produces a warning and a `null` typed value.
- Commands have a timeout and are terminated when exceeded; the component
  degrades gracefully.
- jHardware does not write to logging frameworks or stdout on its own. The
  `main` method and the `jar-with-dependencies` are the only CLI-style
  exceptions.

## Compatibility

The public and protected API is binary and source compatible with 0.8.6.
1.1.0 is additive: existing calls to `HardwareInfo` and the component models keep
working, and caching/snapshots are optional.

The serialized form is not compatible with 0.8.6: do not deserialize old
snapshots into 1.x.

Behavioral differences from 0.8.6 are intentional:

- Lists returned by the models are unmodifiable.
- Every component exposes `getWarnings()` and `getFullInfo()`.
- Missing optional tools return empty values and warnings instead of throwing.
- `getSingleValueFromFile` returns `null` instead of throwing; `extractText`
  returns `NOT_FOUND` instead of throwing.
- Built-in providers never escalate privileges.

## Building

```bash
mvn verify
mvn -Pwith-dependencies package
java -jar target/jHardware-1.1.0-jar-with-dependencies.jar
```

`mvn -Pcoverage verify` generates the JaCoCo report.

## Similar projects

- [OSHI](https://github.com/oshi/oshi) provides broader native coverage through
  JNA.

## License

Apache License 2.0. See [LICENSE](LICENSE).
