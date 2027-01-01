![](https://img.shields.io/maven-central/v/org.jhardware/jHardware.svg)
[![CI](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml)
[![Javadoc](https://javadoc.io/badge2/org.jhardware/jHardware/javadoc.svg)](https://javadoc.io/doc/org.jhardware/jHardware)
![](https://img.shields.io/badge/Java-8%2B-orange)
![](https://img.shields.io/github/license/profesorfalken/jHardware.svg)

# jHardware

Hardware information and live metrics for Java applications. jHardware exposes typed models for
the CPU, memory, BIOS, motherboard, operating system, network interfaces,
displays, graphics cards, battery and storage devices.

## Status

Actively maintained. Latest release: 1.4.0 (December 2026). Java 8+; Linux and
Windows. macOS is not supported in 1.x. See
[Releases](https://github.com/profesorfalken/jHardware/releases).

## Guides

- [Hardware information and live metrics in Java: jHardware vs OSHI](https://profesorfalken.github.io/guides/hardware-info-java-jhardware-vs-oshi/)
  — runnable example in [`examples/hardware-info-java-jhardware-vs-oshi`](examples/hardware-info-java-jhardware-vs-oshi).

## Installation

Maven:

```xml
<dependency>
    <groupId>org.jhardware</groupId>
    <artifactId>jHardware</artifactId>
    <version>1.4.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'org.jhardware:jHardware:1.4.0'
```

## Quick start

```java
import org.jutils.jhardware.HardwareInfo;
import org.jutils.jhardware.model.ProcessorInfo;

ProcessorInfo cpu = HardwareInfo.getProcessorInfo();

System.out.println("Model: " + cpu.getModelName());
System.out.println("Physical cores: " + cpu.getPhysicalCores());
System.out.println("Logical cores: " + cpu.getLogicalCores());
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
HardwareInfo.getBatteryInfo();
HardwareInfo.getStorageInfo();
```

Calls return Java objects, not formatted text. Fields that the platform cannot
provide are `null` (or an empty collection), and the component’s `getWarnings()`
explains non-fatal omissions.

## What you can read

- **CPU:** vendor, model, stepping, physical/logical cores, socket, cache,
  current/max MHz, feature flags and virtualization state.
- **Memory:** total/free/available memory, normalized byte values, swap/buffers/
  cached memory where available, and memory modules where available.
- **BIOS and motherboard:** identity, version, date, firmware type, Secure Boot,
  chassis type and board/system identifiers where exposed.
- **Operating system:** name, version, build, architecture, boot/install time,
  uptime, hostname and locale where available.
- **Network:** interfaces, IPv4/IPv6, MAC, link speed, MTU, state, gateway and
  traffic/error counters where available.
- **Displays:** resolution, refresh rate and supported modes, plus EDID identity,
  diagonal size, connector, primary flag and brightness where available.
- **Graphics cards:** name, chipset, driver version/date, PCI id, VRAM, current
  mode and status where available.
- **Battery:** presence, charge, capacity, health, cycles, voltage and power/time
  values where available.
- **Storage:** disks, type (SSD/HDD/NVMe/eMMC/optical/removable), size, serial,
  partitions, filesystem, mount point and free space where available.

All fields are nullable. Some data is platform-specific; see
[Data availability](#data-availability).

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
System.out.println(snapshot.getBattery().getChargePercent());
System.out.println(snapshot.getStorage().getDisks().size());
```

The snapshot contains all ten components and can also be queried by type:

```java
ComponentInfo cpu = snapshot.get(InfoType.PROCESSOR);
Map<InfoType, ComponentInfo> all = snapshot.getAll(); // unmodifiable
```

Components are read sequentially, so a snapshot is not an atomic view of the
machine. `HardwareInfo.getSnapshot()` does not use the opt-in cache.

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
are shared and must be treated as read-only. Display/GPU data may also be cached
until `invalidateAll()`.

## Optional: live metrics

Inventory snapshots describe the machine. For CPU load, I/O rates or network
throughput, use the opt-in live-metrics reader:

```java
import org.jutils.jhardware.HardwareInfo;
import org.jutils.jhardware.metrics.DiskCounters;
import org.jutils.jhardware.metrics.HardwareMetrics;
import org.jutils.jhardware.metrics.MetricsSample;
import org.jutils.jhardware.metrics.NetworkCounters;

HardwareMetrics metrics = HardwareInfo.getMetrics();

MetricsSample first = metrics.sample();
Thread.sleep(2000);
MetricsSample second = metrics.sampleSince(first);

if (second.getCpu() != null) {
    System.out.println("CPU load: " + second.getCpu().getLoadPercent());
}
for (NetworkCounters network : second.getNetwork()) {
    System.out.println(network.getInterfaceName() + " RX bytes/s: "
            + network.getRxBytesPerSecond());
}
for (DiskCounters disk : second.getDisks()) {
    System.out.println(disk.getDevice() + " read bytes/s: "
            + disk.getReadBytesPerSecond());
}
```

- `sample()` returns cumulative counters and no computed rates. Windows can
  also populate CPU load directly from its performance counters.
- `sampleSince(previous)` computes CPU load and per-second rates from the
  previous sample. Use an interval of at least a few hundred milliseconds;
  faster samples may not see any counter advance and return a `null` load with
  a warning instead of a fake reset.
- A counter that decreases is treated as a reset: its rate is `null` and a
  warning is added; it is never reported as a negative rate.
- Fields the platform does not expose stay `null`; computed rates and CPU load
  are `null` when counters cannot be compared. Some CPU time slots are zero on
  Windows because they are not meaningful in its counter model.
- Metrics are separate from the inventory cache and do not change
  `HardwareSnapshot`.
- CPU, memory, disk and network metrics are available on Linux and Windows;
  platform-specific gaps stay `null` (for example, disk busy time and swap are
  not reported on Windows, and per-core raw CPU times may be `null` there).
- CPU times are in platform-specific units; compare them through
  `sampleSince()`, not as absolute values.
- A device or interface without a matching previous sample has `null` rates;
  a device that disappears is omitted from the next sample.
- Windows metric reads can take longer than Linux because they query several
  system counters through WMI/JNA; an unavailable counter degrades to `null`
  and a warning instead of aborting the sample.
- Live process metrics are outside jHardware's scope.

`HardwareMetrics` is also available from `HardwareInfoService.metrics()`.

## Typed accessors

String getters are always available. Common values also have parsed accessors:

| Type | Accessor | Return |
|---|---|---|
| `ProcessorInfo` | `getMhzValue()` | `Double` MHz |
| `ProcessorInfo` | `getNumCoresValue()` | `Integer` cores |
| `ProcessorInfo` | `getPhysicalCoresValue()` / `getLogicalCoresValue()` | `Integer` cores |
| `ProcessorInfo` | `getTemperatureCelsius()` | `Double` °C |
| `Display` | `getWidth()` / `getHeight()` | `Integer` pixels |
| `OSInfo` | `getLastBootInstant()` / `getInstallInstant()` | `Instant` |
| `GraphicsCard` | `getDriverDateInstant()` | `Instant` |

They return `null` when the value is missing or cannot be parsed.

## Data semantics

- Typed getters return `null` when a value is unavailable; collections are empty,
  never `null`.
- `getWarnings()` explains non-fatal omissions. Some fields can be unavailable
  without a warning when the platform does not expose them at all.
- `getFullInfo()` exposes the raw key/value payload for the component.
- Memory, storage and battery capacities use bytes, Wh or percentages as
  documented by each getter.
- Temperatures are Celsius, or `NOT DETECTED`.
- Display modes use `WIDTHxHEIGHT@REFRESH` when a refresh rate is available,
  otherwise `WIDTHxHEIGHT`.
- Network types are `ethernet`, `wireless`, `bridge`, `loopback`,
  `point-to-point` or `virtual`.
- Network byte/packet counters are cumulative since boot or last reset, include
  link framing where the platform reports it, and are not rates; compare them
  with care across operating systems.
- Some strings are platform-specific: OS architecture/locale, display model, GPU
  status/PCI id and battery status.
- Serial numbers, UUIDs, asset tags, hostnames, MAC/IP addresses and raw payloads
  are hardware identifiers; treat them as sensitive data.

## Data availability

| Component | Linux | Windows |
|---|---|---|
| CPU | Yes | Yes; L2/L3 cache is Windows-only |
| Memory | Yes; swap/buffers/cached | Yes; modules are Windows-only |
| BIOS / motherboard | Yes; firmware/Secure Boot when readable | Yes; SMBIOS version available |
| Operating system | Yes | Yes; install date available |
| Network | Yes; errors/dropped counters | Yes; traffic/error counters when matched |
| Displays | Yes; EDID and brightness where readable | Yes; identity when uniquely matched |
| Graphics cards | Yes; fields depend on available data | Yes; driver/VRAM when reliable |
| Battery | Yes | Yes; estimated runtime when available |
| Storage | Yes; LUKS/LVM/btrfs mount mapping | Yes; logical-volume mapping |

Linux and Windows may require readable system data or normal permissions for
some fields. No provider escalates privileges. macOS is not supported in 1.x.

On Windows, temperature sensing requires .NET Framework 4.7.2 or later
(Windows 10 1803+) and may require administrator rights. When sensing is
unavailable, temperature stays `NOT DETECTED` and optional sensor values stay
`null`.

On JDK 24 or later, startup may print a JNA restricted-method warning. Launch
with `--enable-native-access=ALL-UNNAMED` if you want to silence it.

## Error handling

- An unsupported OS throws `UnsupportedOperatingSystemException`.
- Unavailable optional data produces a `null` value or empty collection and,
  where meaningful, a warning.
- A failed system query degrades the affected component instead of aborting the
  whole snapshot.
- jHardware does not write to logging frameworks or stdout on its own.

## Compatibility

The public and protected API is binary and source compatible with 1.3.0.
1.4.0 is additive: existing calls to `HardwareInfo`, the component models and
the 1.0/1.1 constructors keep working.

Since 1.3.0, transitive dependencies use SLF4J 2.x. Applications that carry an
SLF4J 1.7 binding (for example Logback 1.2) must move to a 2.x binding;
otherwise SLF4J 2.x ignores the old binding and transitive log output is
silently dropped (jHardware itself does not log). Applications remain
responsible for providing their own SLF4J 2.x binding when they want log output
from transitive dependencies.

Serialized snapshots are not stable across versions. `HardwareSnapshot` changed
its serialized form starting with 1.2.0; do not rely on cross-version snapshot
deserialization.

## Release notes

Release notes are published in
[GitHub Releases](https://github.com/profesorfalken/jHardware/releases).

## Used by

- [Cisco AppDynamics On-Premise Enterprise Console](https://www.cisco.com/c/dam/en_us/about/doing_business/open_source/docs/CiscoAppDynamicsOn-PremiseEnterpriseConsole-2570-1755149054.pdf)
  — its open-source attribution lists jHardware 0.8.6.
- [Nastel gocypher-cybench](https://github.com/Nastel/gocypher-cybench-java/blob/master/gocypher-cybench-client/gocypher-cybench-runner/pom.xml)
  — depends on jHardware 0.8.6.
- [PC-Details](https://github.com/MattFLying/PC-Details) — a hardware and
  software information library built on OSHI and jHardware.

## Similar projects

- [OSHI](https://github.com/oshi/oshi) provides broader native coverage through
  JNA, including macOS. jHardware targets Linux and Windows only and reports
  typed snapshots with explicit warnings when data is unavailable.
- Java's `OperatingSystemMXBean` exposes OS load, memory and uptime, but no
  hardware inventory.

## License

Apache License 2.0. See [LICENSE](LICENSE).
