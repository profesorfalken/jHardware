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

import com.profesorfalken.wmi4java.WMIClass;
import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.jutils.jhardware.info.network.windows.WindowsNetworkInfo;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.NetworkInterfaceInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Windows metrics from performance counters and the JDK network interfaces.
 */
final class WindowsMetricsReader implements MetricsReader {

    private static final String PERF_CPU =
            "Win32_PerfFormattedData_PerfOS_Processor";
    private static final String PERF_DISK =
            "Win32_PerfRawData_PerfDisk_PhysicalDisk";

    @Override
    public CpuSample readCpu(Instant timestamp, List<String> warnings) {
        List<Map<String, String>> rows = WmiSupport.list("root/cimv2", PERF_CPU,
                Arrays.asList("Name", "PercentProcessorTime"));
        CpuTimes times = systemTimes(warnings);
        return parseCpu(timestamp, rows, times, cpuMhz(), warnings);
    }

    static CpuSample parseCpu(Instant timestamp,
            List<Map<String, String>> rows, CpuTimes times, Double mhz,
            List<String> warnings) {
        List<CpuCoreSample> cores = new ArrayList<>();
        Double totalLoad = null;
        if (rows != null) {
            for (Map<String, String> row : rows) {
                String name = row == null ? null : row.get("Name");
                Double load = row == null ? null
                        : percentage(row.get("PercentProcessorTime"));
                if (name == null || load == null) {
                    continue;
                }
                if ("_Total".equalsIgnoreCase(name)) {
                    totalLoad = load;
                } else {
                    Integer index = integer(name);
                    if (index != null) {
                        cores.add(new CpuCoreSample(index, null, load));
                    }
                }
            }
        }
        cores.sort((left, right) ->
                Integer.compare(left.getIndex(), right.getIndex()));
        if (times == null && totalLoad == null) {
            warnings.add("Windows CPU counters are not available");
        }
        return new CpuSample(timestamp, times, totalLoad, mhz, cores);
    }

    private static CpuTimes systemTimes(List<String> warnings) {
        try {
            FILETIME idle = new FILETIME();
            FILETIME kernel = new FILETIME();
            FILETIME user = new FILETIME();
            if (!Kernel32.INSTANCE.GetSystemTimes(idle, kernel, user)) {
                warnings.add("GetSystemTimes failed; using performance counters");
                return null;
            }
            idle.read();
            kernel.read();
            user.read();
            long idleTicks = idle.value();
            long kernelTicks = kernel.value();
            long userTicks = user.value();
            long systemTicks = Math.max(0L, kernelTicks - idleTicks);
            return new CpuTimes(userTicks, 0L, systemTicks, idleTicks,
                    0L, 0L, 0L, 0L);
        } catch (RuntimeException | LinkageError ex) {
            warnings.add("GetSystemTimes is unavailable: " + ex.getMessage());
            return null;
        }
    }

    private static Double cpuMhz() {
        Map<String, String> cpu = WmiSupport.object(WMIClass.WIN32_PROCESSOR,
                Arrays.asList("CurrentClockSpeed", "MaxClockSpeed"));
        Integer current = integer(cpu.get("CurrentClockSpeed"));
        if (current != null && current > 0) {
            return current.doubleValue();
        }
        Integer max = integer(cpu.get("MaxClockSpeed"));
        return max == null || max <= 0 ? null : max.doubleValue();
    }

    @Override
    public MemorySample readMemory(Instant timestamp, List<String> warnings) {
        return parseMemory(timestamp,
                WmiSupport.object(WMIClass.WIN32_OPERATINGSYSTEM,
                        Arrays.asList("TotalVisibleMemorySize",
                                "FreePhysicalMemory")),
                WmiSupport.object(WMIClass.WIN32_PERFFORMATTEDDATA_PERFOS_MEMORY,
                        Arrays.asList("AvailableKBytes")),
                warnings);
    }

    static MemorySample parseMemory(Instant timestamp, Map<String, String> os,
            Map<String, String> perf, List<String> warnings) {
        Long total = os == null ? null
                : kilobytesToBytes(os.get("TotalVisibleMemorySize"));
        Long free = os == null ? null
                : kilobytesToBytes(os.get("FreePhysicalMemory"));
        Long available = perf == null ? null
                : kilobytesToBytes(perf.get("AvailableKBytes"));
        if (available == null) {
            available = free;
        }
        if (total == null) {
            warnings.add("Windows memory counters are not available");
        }
        return new MemorySample(timestamp, total, free, available,
                null, null, null, null);
    }

    @Override
    public List<DiskCounters> readDisks(Instant timestamp, List<String> warnings) {
        return parseDisks(timestamp,
                WmiSupport.list("root/cimv2", PERF_DISK, Arrays.asList(
                        "Name", "InstanceName", "DiskReadBytesPersec",
                        "DiskWriteBytesPersec", "DiskReadsPersec",
                        "DiskWritesPersec")), warnings);
    }

    static List<DiskCounters> parseDisks(Instant timestamp,
            List<Map<String, String>> rows, List<String> warnings) {
        List<DiskCounters> disks = new ArrayList<>();
        if (rows != null) {
            for (Map<String, String> row : rows) {
                if (row == null) {
                    continue;
                }
                String name = HardwareInfoUtils.firstNonBlank(
                        row.get("Name"), row.get("InstanceName"));
                if (name == null || name.startsWith("_Total")) {
                    continue;
                }
                Long read = parseLong(row.get("DiskReadBytesPersec"));
                Long write = parseLong(row.get("DiskWriteBytesPersec"));
                Long reads = parseLong(row.get("DiskReadsPersec"));
                Long writes = parseLong(row.get("DiskWritesPersec"));
                if (read == null && write == null && reads == null
                        && writes == null) {
                    continue;
                }
                disks.add(new DiskCounters(name, timestamp, read, write, reads,
                        writes, null, null, null, null, null, null));
            }
        }
        if (disks.isEmpty()) {
            warnings.add("Windows disk performance counters are not available");
        }
        disks.sort((left, right) ->
                left.getDevice().compareTo(right.getDevice()));
        return disks;
    }

    @Override
    public List<NetworkCounters> readNetwork(Instant timestamp,
            List<String> warnings) {
        NetworkInfo info = new WindowsNetworkInfo(false).getInfo();
        warnings.addAll(info.getWarnings());
        return parseNetwork(timestamp, info.getNetworkInterfaces(), warnings);
    }

    static List<NetworkCounters> parseNetwork(Instant timestamp,
            List<NetworkInterfaceInfo> interfaces, List<String> warnings) {
        List<NetworkCounters> result = new ArrayList<>();
        if (interfaces != null) {
            for (NetworkInterfaceInfo iface : interfaces) {
                if (iface == null) {
                    continue;
                }
                result.add(new NetworkCounters(iface.getName(), timestamp,
                        parseLong(iface.getReceivedBytes()),
                        parseLong(iface.getTransmittedBytes()),
                        parseLong(iface.getReceivedPackets()),
                        parseLong(iface.getTransmittedPackets()),
                        iface.getRxErrors(), iface.getTxErrors(),
                        iface.getRxDropped(), iface.getTxDropped(),
                        null, null, null, null));
            }
        }
        if (result.isEmpty()) {
            warnings.add("Windows network interfaces are not available");
        }
        result.sort((left, right) ->
                left.getInterfaceName().compareTo(right.getInterfaceName()));
        return result;
    }

    private static Double percentage(String raw) {
        Long parsed = parseLong(raw);
        if (parsed == null) {
            return null;
        }
        return Math.max(0.0, Math.min(100.0, parsed.doubleValue()));
    }

    private static Integer integer(String raw) {
        return raw == null || raw.trim().isEmpty() ? null
                : HardwareInfoUtils.parseInt(raw, -1) < 0 ? null
                        : HardwareInfoUtils.parseInt(raw, -1);
    }

    private static Long parseLong(String raw) {
        long parsed = HardwareInfoUtils.parseLong(raw, -1L);
        return parsed < 0L ? null : parsed;
    }

    private static Long kilobytesToBytes(String raw) {
        Long kilobytes = parseLong(raw);
        if (kilobytes == null) {
            return null;
        }
        return kilobytes > Long.MAX_VALUE / 1024L ? Long.MAX_VALUE
                : kilobytes * 1024L;
    }

    public interface Kernel32 extends StdCallLibrary {
        Kernel32 INSTANCE = Native.load("kernel32", Kernel32.class);

        boolean GetSystemTimes(FILETIME idle, FILETIME kernel, FILETIME user);
    }

    public static final class FILETIME extends Structure {
        public int dwLowDateTime;
        public int dwHighDateTime;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwLowDateTime", "dwHighDateTime");
        }

        long value() {
            return (Integer.toUnsignedLong(dwHighDateTime) << 32)
                    | Integer.toUnsignedLong(dwLowDateTime);
        }
    }
}
