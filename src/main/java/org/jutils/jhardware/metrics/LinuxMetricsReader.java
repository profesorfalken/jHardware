/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jutils.jhardware.metrics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Linux metrics from procfs and sysfs.
 */
final class LinuxMetricsReader implements MetricsReader {

    private static final Path PROC_STAT = Paths.get("/proc/stat");
    private static final Path MEMINFO = Paths.get("/proc/meminfo");
    private static final Path NET_DEV = Paths.get("/proc/net/dev");
    private static final Path BLOCK_ROOT = Paths.get("/sys/block");
    private static final Pattern CPU_CORE = Pattern.compile("cpu(\\d+)");

    private final Path procStat;
    private final Path meminfo;
    private final Path netDev;
    private final Path blockRoot;

    LinuxMetricsReader() {
        this(PROC_STAT, MEMINFO, NET_DEV, BLOCK_ROOT);
    }

    LinuxMetricsReader(Path procStat, Path meminfo, Path netDev, Path blockRoot) {
        this.procStat = procStat;
        this.meminfo = meminfo;
        this.netDev = netDev;
        this.blockRoot = blockRoot;
    }

    @Override
    public CpuSample readCpu(Instant timestamp, List<String> warnings) {
        List<CpuCoreSample> cores = new ArrayList<>();
        CpuTimes total = null;
        try {
            for (String line : Files.readAllLines(procStat, StandardCharsets.UTF_8)) {
                if (!line.startsWith("cpu")) {
                    continue;
                }
                String[] parts = line.trim().split("\\s+");
                if (parts.length < 2) {
                    continue;
                }
                CpuTimes times = parseCpuTimes(parts);
                if (times == null) {
                    warnings.add("Skipped malformed CPU line for " + parts[0]);
                    continue;
                }
                if ("cpu".equals(parts[0])) {
                    total = times;
                } else {
                    Matcher matcher = CPU_CORE.matcher(parts[0]);
                    if (matcher.matches()) {
                        int index = HardwareInfoUtils.parseInt(
                                matcher.group(1), -1);
                        if (index >= 0) {
                            cores.add(new CpuCoreSample(index, times, null));
                        }
                    }
                }
            }
        } catch (IOException | SecurityException ex) {
            warnings.add("Cannot read " + procStat + ": " + ex.getMessage());
        }
        cores.sort(Comparator.comparingInt(CpuCoreSample::getIndex));
        if (total == null) {
            warnings.add("CPU times are not available in " + procStat);
        }
        return new CpuSample(timestamp, total, null, cpuMhz(warnings), cores);
    }

    private static CpuTimes parseCpuTimes(String[] parts) {
        if (parts.length < 5) {
            return null;
        }
        long[] values = new long[8];
        for (int i = 0; i < values.length; i++) {
            int index = i + 1;
            if (index >= parts.length) {
                values[i] = 0L;
                continue;
            }
            long value = HardwareInfoUtils.parseLong(parts[index], -1L);
            if (value < 0L) {
                return null;
            }
            values[i] = value;
        }
        return new CpuTimes(values[0], values[1], values[2], values[3],
                values[4], values[5], values[6], values[7]);
    }

    private static Double cpuMhz(List<String> warnings) {
        for (String path : new String[] {
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"}) {
            try {
                Path file = Paths.get(path);
                if (Files.isReadable(file)) {
                    long khz = HardwareInfoUtils.parseLong(
                            new String(Files.readAllBytes(file),
                                    StandardCharsets.UTF_8).trim(), -1L);
                    if (khz > 0L) {
                        return khz / 1000.0;
                    }
                }
            } catch (IOException | SecurityException ex) {
                // Try the next source.
            }
        }
        return null;
    }

    @Override
    public MemorySample readMemory(Instant timestamp, List<String> warnings) {
        Map<String, Long> values = new HashMap<>();
        try {
            for (String line : Files.readAllLines(meminfo, StandardCharsets.UTF_8)) {
                int colon = line.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String key = line.substring(0, colon).trim();
                String[] parts = line.substring(colon + 1).trim().split("\\s+");
                if (parts.length == 0) {
                    continue;
                }
                long value = HardwareInfoUtils.parseLong(parts[0], -1L);
                if (value >= 0L) {
                    values.put(key, multiply(value, 1024L));
                }
            }
        } catch (IOException | SecurityException ex) {
            warnings.add("Cannot read " + meminfo + ": " + ex.getMessage());
        }
        if (!values.containsKey("MemTotal")) {
            warnings.add("Memory information is not available in " + meminfo);
        }
        return new MemorySample(timestamp, values.get("MemTotal"),
                values.get("MemFree"), values.get("MemAvailable"),
                values.get("SwapTotal"), values.get("SwapFree"),
                values.get("Buffers"), values.get("Cached"));
    }

    @Override
    public List<DiskCounters> readDisks(Instant timestamp, List<String> warnings) {
        List<DiskCounters> disks = new ArrayList<>();
        if (!Files.isDirectory(blockRoot)) {
            warnings.add("Cannot read " + blockRoot);
            return disks;
        }
        try (Stream<Path> paths = Files.list(blockRoot)) {
            List<Path> devices = new ArrayList<>();
            paths.filter(Files::isDirectory).forEach(devices::add);
            devices.sort(Comparator.comparing(path ->
                    HardwareInfoUtils.fileName(path)));
            for (Path device : devices) {
                String name = HardwareInfoUtils.fileName(device);
                if (isPseudoDevice(name)) {
                    continue;
                }
                try {
                    Path stat = device.resolve("stat");
                    if (!Files.isReadable(stat)) {
                        continue;
                    }
                    String content = new String(Files.readAllBytes(stat),
                            StandardCharsets.UTF_8).trim();
                    String[] fields = content.split("\\s+");
                    if (fields.length < 11) {
                        continue;
                    }
                    Long reads = parseNullable(fields[0]);
                    Long sectorsRead = parseNullable(fields[2]);
                    Long writes = parseNullable(fields[4]);
                    Long sectorsWritten = parseNullable(fields[6]);
                    Long busyMillis = parseNullable(fields[9]);
                    if (reads == null || writes == null || sectorsRead == null
                            || sectorsWritten == null) {
                        continue;
                    }
                    disks.add(new DiskCounters(name, timestamp,
                            multiply(sectorsRead, 512L),
                            multiply(sectorsWritten, 512L), reads, writes,
                            busyMillis, null, null, null, null, null));
                } catch (IOException | SecurityException ex) {
                    warnings.add("Cannot read disk " + name + ": "
                            + ex.getMessage());
                }
            }
        } catch (IOException | SecurityException | UncheckedIOException ex) {
            warnings.add("Cannot read block devices: " + ex.getMessage());
        }
        if (disks.isEmpty()) {
            warnings.add("No block-device counters were found in " + blockRoot);
        }
        return disks;
    }

    private static boolean isPseudoDevice(String name) {
        return name.startsWith("loop") || name.startsWith("ram")
                || name.startsWith("zram") || name.startsWith("fd");
    }

    @Override
    public List<NetworkCounters> readNetwork(Instant timestamp,
            List<String> warnings) {
        List<NetworkCounters> interfaces = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(netDev, StandardCharsets.UTF_8)) {
                int colon = line.indexOf(':');
                if (colon <= 0 || line.contains("|")) {
                    continue;
                }
                String name = line.substring(0, colon).trim();
                String[] fields = line.substring(colon + 1).trim().split("\\s+");
                if (fields.length < 12) {
                    continue;
                }
                interfaces.add(new NetworkCounters(name, timestamp,
                        parseNullable(fields[0]), parseNullable(fields[8]),
                        parseNullable(fields[1]), parseNullable(fields[9]),
                        parseNullable(fields[2]), parseNullable(fields[10]),
                        parseNullable(fields[3]), parseNullable(fields[11]),
                        null, null, null, null));
            }
        } catch (IOException | SecurityException ex) {
            warnings.add("Cannot read " + netDev + ": " + ex.getMessage());
        }
        interfaces.sort(Comparator.comparing(NetworkCounters::getInterfaceName));
        if (interfaces.isEmpty()) {
            warnings.add("No network interfaces were found in " + netDev);
        }
        return interfaces;
    }

    private static Long parseNullable(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }

    private static long multiply(long value, long factor) {
        if (value > Long.MAX_VALUE / factor) {
            return Long.MAX_VALUE;
        }
        return value * factor;
    }
}
