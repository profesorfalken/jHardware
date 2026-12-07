# jHardware

![](https://img.shields.io/maven-central/v/org.jhardware/jHardware.svg)
[![CI](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/profesorfalken/jHardware/actions/workflows/ci.yml)
[![Javadoc](https://javadoc.io/badge2/org.jhardware/jHardware/javadoc.svg)](https://javadoc.io/doc/org.jhardware/jHardware)
![](https://img.shields.io/badge/Java-8%2B-orange)
![](https://img.shields.io/github/license/profesorfalken/jHardware.svg)

Cross-platform hardware information for Java. jHardware returns typed snapshots
for the CPU, memory, BIOS, motherboard, operating system, network interfaces,
displays, graphics cards, battery and storage devices, plus the raw data when you
need it.

**Version 1.2.0 supports Java 8+ on Linux and Windows.** macOS is not supported
in 1.x.

## Installation

Maven:

```xml
<dependency>
    <groupId>org.jhardware</groupId>
    <artifactId>jHardware</artifactId>
    <version>1.2.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'org.jhardware:jHardware:1.2.0'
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

By default each call performs a fresh read, except dxdiag-backed display/GPU
data, which is cached until cache invalidation. No explicit cache is needed for
one-shot checks.

## New in 1.2.0

The existing models gained optional fields for inventory and diagnostics:

- **CPU:** physical/logical cores, socket, L2/L3 cache bytes and feature flags.
  L2/L3 are currently Windows-only. `virtualization` means CPU capability on
  Linux and firmware-enabled virtualization on Windows.
- **Memory:** swap, buffers and cached memory on Linux; Windows exposes total/
  free/available memory and memory modules. Modules are Windows-only in 1.2.0.
- **BIOS:** firmware type and Secure Boot when available on both platforms;
  SMBIOS version is Windows-only.
- **Motherboard:** serial number, asset tag, chassis type and system UUID when
  exposed by the platform.
- **OS:** build number, architecture, uptime, hostname and locale. Install date
  is Windows-only; architecture/locale formats are platform-specific.
- **Network:** speed, MTU, state and gateway; errors/dropped packets are Linux-only
  and Windows keeps a warning because the JDK lacks per-interface counters.
- **Displays:** EDID identity fields, diagonal size and connector on Linux;
  brightness for internal eDP/LVDS/DSI panels; Windows monitor identity is filled
  when it can be matched by name and is null with a warning otherwise.
- **Graphics cards:** driver version/date are Windows-only; Linux fills the
  fields available through lspci/sysfs. VRAM is reported only when the source is
  reliable and is `null` for large Windows GPUs.
- **Storage:** disks and partitions, plus Linux mount information (including
  LUKS/LVM/btrfs) and Windows logical-volume mapping. eMMC and SD/MMC are
  distinguished; btrfs sources exposed only as `/dev/disk/by-uuid/...` and
  multi-device btrfs pools may not be fully resolved in 1.2.0.
- **New components:** `BatteryInfo` (charge, capacity, health, cycles,
  voltage, power/time when the platform exposes it), `StorageInfo`, `DiskInfo`
  and `PartitionInfo`.

All fields are nullable when the platform does not expose them; structural
platform gaps are documented below rather than always producing a warning.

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
| `ProcessorInfo` | `getPhysicalCoresValue()` / `getLogicalCoresValue()` | `Integer` cores |
| `ProcessorInfo` | `getTemperatureCelsius()` | `Double` °C |
| `Display` | `getWidth()` / `getHeight()` | `Integer` pixels |
| `OSInfo` | `getLastBootInstant()` / `getInstallInstant()` | `Instant` |
| `GraphicsCard` | `getDriverDateInstant()` | `Instant` |

They return `null` when the value is missing or cannot be parsed.

## Data semantics

- Typed getters return `null` when a value is unavailable; collections are empty,
  never `null`.
- `getWarnings()` explains non-fatal omissions; some structurally unsupported
  fields are simply `null` (see the platform notes).
- `getFullInfo()` exposes every raw key/value pair for the component.
- Memory, storage and battery capacities use bytes, Wh or percentages as
  documented by each getter.
- Temperatures are Celsius, or `NOT DETECTED`.
- Display modes use `WIDTHxHEIGHT@REFRESH` when a refresh rate is available,
  otherwise `WIDTHxHEIGHT` (for example `1920x1080`).
- Network types are `ethernet`, `wireless`, `bridge`, `loopback`,
  `point-to-point` or `virtual`.
- Some strings are intentionally platform-specific: OS architecture/locale,
  display model (EDID product code on Linux vs friendly name on Windows), GPU
  status/PCI id and battery status. Compare them with care.
- On Windows, monitor identity is matched by a unique friendly name; duplicate
  or unmatched entries are left `null` with a warning rather than being assigned
  by position.
- Serial numbers, UUIDs, asset tags, hostnames, MAC/IP addresses, monitor/disk
  serials and raw WMI/DMI payloads are hardware identifiers; treat them as
  sensitive data. Some DMI serial/UUID values may be unavailable without
  privileges and can be `null` without a warning.

Missing optional tools or permissions produce empty values and warnings instead
of exceptions.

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
| Battery | Yes | Yes |
| Storage | Yes | Yes |

Linux reads `/proc` and `/sys`. Optional tools improve the result when present:

- `xrandr` for refresh rates.
- `lshw` or `lspci` for graphics-card names.
- `dmidecode` for BIOS/motherboard details.
- `lsb_release` when `/etc/os-release` is missing.

No provider invokes `sudo`. Linux memory modules are not implemented in 1.2.0
(Windows-only); some DMI serial numbers may be unavailable without privileges.

Windows uses WMI, PowerShell, `dxdiag` and EDID/WMI monitor data. JNA may print a
native-access warning on JDK 24+; the `jar-with-dependencies` manifest enables
native access for standalone runs. Per-interface traffic counters are not
available through the JDK, so Windows network snapshots include a warning.
Windows storage uses `MSFT_PhysicalDisk`/logical-volume mapping when available;
filesystem/mount/free data may still be missing for some volumes.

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

The public and protected API is binary and source compatible with 1.1.0.
1.2.0 is additive: existing calls to `HardwareInfo`, the component models, and
the 1.0/1.1 constructors keep working. Compatibility with 0.8.6 is inherited
from 1.x but is not re-verified in this release.

`HardwareSnapshot`'s serialized form is not compatible with 1.1 (its UID changed
to 2). Component models keep UID 1; old payloads may load with the new fields
`null`. Do not rely on cross-version snapshot serialization.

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
java -jar target/jHardware-1.2.0-jar-with-dependencies.jar
```

`mvn -Pcoverage verify` generates the JaCoCo report.

## Similar projects

- [OSHI](https://github.com/oshi/oshi) provides broader native coverage through
  JNA.

## License

Apache License 2.0. See [LICENSE](LICENSE).
