# Changelog

All notable changes to jHardware are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.2.0] - 2026-12-07

Hardware inventory release. Java 8 remains the minimum; the public/protected API
is additive and source/binary compatible with 1.1.0.

### Added

- CPU inventory: physical/logical cores, socket, L2/L3 cache bytes, feature flags
  and virtualization state.
- Memory inventory: swap, buffers, cached memory and Windows memory modules.
- BIOS inventory: SMBIOS version (Windows), firmware type and Secure Boot state
  when available.
- Motherboard inventory: serial number, asset tag, chassis type and system UUID.
- OS inventory: build number, architecture, install date (Windows), uptime,
  hostname and locale.
- Network inventory: speed, MTU, state, gateway, errors and dropped packets
  (Linux; Windows keeps a counters warning).
- Display inventory: manufacturer/model/serial EDID fields, diagonal size,
  connector, primary flag and brightness. Linux merges EDID/DRM data even when
  xrandr is available.
- Graphics-card inventory: VRAM when reliable, driver version/date, PCI id,
  current mode and status.
- Storage mount information for Linux LUKS/LVM/btrfs plus Windows logical-volume
  mapping.
- `BatteryInfo` with charge, capacity, health, cycles and voltage; Linux also
  reports power draw and time remaining, Windows reports estimated runtime when
  available.
- `StorageInfo`, `DiskInfo` and `PartitionInfo` with disks, partitions, sizes and
  mount information.
- `InfoType.BATTERY` and `InfoType.STORAGE`, plus factory, service, facade and
  snapshot support for the new components.
- Tests for the new models, parsers, EDID, battery, storage and serialization;
  176 platform-independent tests plus three Windows CI smoke tests for real WMI,
  storage, battery and snapshot behavior.

### Changed

- `HardwareSnapshot` now contains ten components. The 1.1 eight-argument
  constructor is retained and creates empty battery/storage components.
- `HardwareSnapshot.getAll()` includes `BATTERY` and `STORAGE`.
- The serialized form changed because model and snapshot fields were added; do
  not deserialize 1.1 snapshots into 1.2.
- Memory modules are Windows-only in 1.2.0; L2/L3 are Windows-only and Linux
  reports CPU virtualization capability while Windows reports firmware state.
- Serial numbers, UUIDs, asset tags and full raw payloads are hardware
  identifiers; treat them as sensitive data.
- Version bumped to 1.2.0 and SCM tag to `v1.2.0`.

### Fixed

- Windows disk type uses physical media/bus data when present and safely falls
  back to HDD for fixed media; missing MediaType no longer throws; USB/optical
  devices are classified and removable state is normalized.
- Linux storage resolves LUKS/LVM/md/btrfs mounts through mountinfo and
  recursive sysfs slaves, including mapper names and escaped mount points.
- Linux display enrichment no longer hides EDID, diagonal or brightness when
  xrandr is present, and no longer overwrites the connector name with the EDID
  monitor name.
- Battery presence is `null` when it cannot be determined; zero capacities are
  treated as unknown; Linux falls back to `current_now`; Windows maps
  `EstimatedRunTime`. Time remaining is only reported while discharging and
  health is clamped to 0–100.
- Windows VRAM no longer exposes uint32 `AdapterRAM` sentinels near 4 GiB; WMI
  fields are merged when dxdiag is available.
- Cache invalidation uses per-component generations, so invalidating DISPLAY
  does not force CPU/memory reloads; DISPLAY and GRAPHICSCARD are invalidated
  together because they share dxdiag. dxdiag failures are not cached
  permanently and invalidation clears the dxdiag cache.
- Windows monitor identity is only assigned to a uniquely matched friendly
  name; duplicate or unmatched entries are left null with a warning instead of
  being assigned by index.
- eMMC and SD/MMC are distinguished on Linux; eMMC is reported as `eMMC` and
  SD as `Removable`. Optical models such as BD-RE are recognized.
- Virtual network prefixes (`veth`, `tun`, `tap`, `docker`, `br-`) are classified
  as `virtual`; Windows SMBIOS memory types are mapped correctly; Linux and
  Windows chassis types are decoded; RAM speed falls back when configured clock
  is zero.

## [1.1.0] - 2026-12-02

API and performance release. Java 8 remains the minimum, and the public/protected
API is binary and source compatible with 1.0.0.

### Added

- `CachePolicy` with opt-in time-to-live caching for `HardwareInfoService`.
- `HardwareSnapshot`, `HardwareInfoService.getSnapshot()` and
  `HardwareInfo.getSnapshot()` for reading every component in one call.
- `HardwareInfoService.invalidate(InfoType)` and `invalidateAll()`.
- Typed accessors: `ProcessorInfo.getMhzValue()`, `getNumCoresValue()` and
  `getTemperatureCelsius()`; `Display.getWidth()`/`getHeight()`; and
  `OSInfo.getLastBootInstant()`.
- Cache, snapshot and typed-accessor tests; the suite now contains 134 tests.

### Changed

- Caching is disabled by default, preserving the one-shot behavior of 1.0.x.
- Cache misses are serialized per component, so unrelated components can load concurrently.
- `HardwareInfoService` accepts an optional `CachePolicy` in a new constructor.
- Cached components are shared mutable model objects and are documented as read-only.
- Documentation covers caching, aggregate snapshots and typed accessors.
- Version bumped to 1.1.0 and SCM tag to `v1.1.0`.

### Fixed

- `OSInfo.getLastBootInstant()` now accepts Windows CIM offsets and offset-less values on Java 8.
- `Display.getWidth()`/`getHeight()` require both resolution dimensions to be valid.
- `CachePolicy.ttl` rejects durations that overflow nanoseconds with `IllegalArgumentException`.
- `HardwareInfoService.getInfo(null)` keeps the 1.0.0 `IllegalArgumentException` contract.

## [1.0.0] - 2026-11-12

First stable release. Java 8 or newer is required. The public/protected API is
binary and source compatible with 0.8.6; serialized snapshots are not. The
built-in providers never escalate privileges.

### Added

- `HardwareInfoService`, a configurable entry point that accepts an `OsFamily`
  and a `CommandRunner`.
- `CommandRunner`, `CommandResult` and `SystemCommandRunner` with a default
  10-second timeout, separate stdout/stderr, UTF-8 decoding and exit codes.
- `getWarnings()` on every component snapshot, with an unmodifiable list of
  non-fatal problems.
- `getFullInfo()` on every component snapshot, including network, display and
  graphics-card models.
- Normalized memory accessors in bytes (`getTotalMemoryBytes`, etc.) while
  keeping the legacy platform strings.
- `UnsupportedOperatingSystemException` with an actionable message.
- MAC address and coarse interface type in `NetworkInterfaceInfo`.
- Serialization support for `Display` and `GraphicsCard`, plus
  `serialVersionUID` in every model.
- JUnit 5 test suite (110 tests) with Linux and Windows parser fixtures,
  serialization coverage and command-runner timeout tests.
- GitHub Actions CI for Linux and Windows on JDK 8, 11, 17 and 21.
- Source and Javadoc jars attached to the Maven build.

### Changed

- Minimum Java version is 8; compilation targets 1.8 source and bytecode.
- Linux network enumeration uses the JDK and `/sys/class/net`, removing the
  `ifconfig` dependency.
- Linux display enumeration falls back to DRM sysfs when `xrandr` is absent.
- Linux graphics-card enumeration falls back from `lshw` to `lspci` to DRM
  sysfs.
- Linux OS information reads `/etc/os-release` first and uses `/proc/stat`
  `btime` for the boot time instead of `last -x`.
- BIOS and motherboard information read the DMI sysfs files first and only try
  `dmidecode` as an unprivileged fallback.
- Windows BIOS uses `Win32_BIOS` (with `CIM_BIOSElement` fallback) and formats
  its release date.
- Windows memory uses `Win32_ComputerSystem.TotalPhysicalMemory`, with
  `Win32_PhysicalMemory` and `TotalVisibleMemorySize` fallbacks.
- Windows OS boot time is parsed from the CIM datetime format, including its
  signed minute offset.
- Windows display and graphics-card parsers handle multiple monitors, deduplicate
  cards and tolerate missing fields.
- `DirectXInfoLoader` is lazy, cached, bounded by a deadline and parses XML
  with DTDs and external entities disabled.
- `HardwareInfoUtils` no longer logs to `java.util.logging`; failures are
  returned as empty values or warnings.
- The Maven build pins plugin versions, enforces Java 8+ and Maven 3.8+ and
  uses Surefire 3.5.x.
- Dependencies updated to WMI4Java 1.6.3, jSensors 3.1.0, jPowerShell 3.2.0 and
  JUnit 5.

### Fixed

- `NullPointerException` in `UnixDisplayInfo` when `xrandr` was missing.
- `NullPointerException` in `AbstractDisplayInfo` when a display had no
  `available_res` entry.
- `NullPointerException` when `available_res` was missing on Windows
  multi-monitor systems.
- `IllegalStateException` in `HardwareInfoUtils.extractText` when a regex did
  not match.
- `NoSuchElementException` in `getSingleValueFromFile` for missing files.
- `NullPointerException` in `isSudo` when `sudo` was not installed (the method
  is deprecated and no longer used internally).
- Off-by-one error that skipped the last GPU in the Linux implementation.
- The `last` output parser could throw `StringIndexOutOfBoundsException`; it was
  replaced by `/proc/stat`.
- `null` keys and null `Manufacturer`/`Name`/`Version` from `lsb_release` when
  the command was absent.
- Windows month off-by-one and 12-hour parsing in `LastBootUpTime`.
- `ArrayIndexOutOfBoundsException` when parsing unknown CPU descriptions.
- `NumberFormatException`/`NullPointerException` from missing count keys in the
  display, graphics-card and network assemblers.
- `NotSerializableException` for `DisplayInfo` and `GraphicsCardInfo`.
- Infinite dxdiag polling loop and XML parser NPEs.
- Boot-time and thermal-zone selection now prefers the CPU package sensor over
  the generic ACPI zone.
- jSensors failures (including JNA `LinkageError`) degrade gracefully instead
  of breaking CPU/GPU snapshots.

### Removed

- `.travis.yml`; CI now uses GitHub Actions.
- Internal use of `sudo`, `ifconfig`, `xrandr`, `lshw`, `lsb_release` and
  `last -x` as hard requirements.
- Direct `java.util.logging` output from the library.
- JUnit 4.10.

### Deprecated

- `HardwareInfoUtils.readFile`, `getSingleValueFromFile` and `executeCommand`.
  Use `readLines`, `readFirstLine` and `CommandRunner` instead.
- `HardwareInfoUtils.isSudo`, retained only for 0.8.x compatibility. The
  built-in providers never escalate privileges.

## [0.8.6] - 2018-03-31

Last release of the 0.x series. See the Git history for details.
