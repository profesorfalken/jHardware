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
package org.jutils.jhardware.info.memory.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.List;
import java.util.Map;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.memory.AbstractMemoryInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Memory information from WMI.
 */
public final class WindowsMemoryInfo extends AbstractMemoryInfo {

    @Override
    protected ParsedData parseInfoData() {
        Map<String, String> os = WmiSupport.object(WMIClass.WIN32_OPERATINGSYSTEM);
        Map<String, String> perf = WmiSupport.object(
                WMIClass.WIN32_PERFFORMATTEDDATA_PERFOS_MEMORY);
        Map<String, String> computer = WmiSupport.object(WMIClass.WIN32_COMPUTERSYSTEM);
        List<Map<String, String>> modules = WmiSupport.list(WMIClass.WIN32_PHYSICALMEMORY);
        ParsedData data = parseWmi(os, perf, computer, modules);
        if (data.isEmpty()) {
            data.warn("WMI memory classes returned no data");
        }
        return data;
    }

    /**
     * @param os        {@code Win32_OperatingSystem}
     * @param perf      {@code Win32_PerfFormattedData_PerfOS_Memory}
     * @param computer  {@code Win32_ComputerSystem}
     * @param modules   {@code Win32_PhysicalMemory} instances
     * @return parsed data
     */
    static ParsedData parseWmi(Map<String, String> os, Map<String, String> perf,
            Map<String, String> computer, List<Map<String, String>> modules) {
        ParsedData data = ParsedData.empty();
        data.putAll(os);
        data.putAll(perf);
        data.putAll(computer);

        long totalBytes = HardwareInfoUtils.parseLong(
                computer == null ? null : computer.get("TotalPhysicalMemory"), -1L);
        if (totalBytes < 0L && modules != null) {
            long sum = 0L;
            for (Map<String, String> module : modules) {
                long capacity = HardwareInfoUtils.parseLong(
                        module.get("Capacity"), -1L);
                if (capacity > 0L) {
                    sum += capacity;
                }
            }
            totalBytes = sum > 0L ? sum : -1L;
        }
        if (totalBytes < 0L && os != null) {
            long totalKb = HardwareInfoUtils.parseLong(
                    os.get("TotalVisibleMemorySize"), -1L);
            totalBytes = totalKb < 0L ? -1L : totalKb * 1024L;
        }

        long freeBytes = kilobytesToBytes(os == null
                ? null : os.get("FreePhysicalMemory"));
        long availableBytes = kilobytesToBytes(perf == null
                ? null : perf.get("AvailableKBytes"));
        if (availableBytes < 0L) {
            availableBytes = freeBytes;
        }

        put(data, "MemTotal", "MemTotalBytes", totalBytes);
        put(data, "MemFree", "MemFreeBytes", freeBytes);
        put(data, "MemAvailable", "MemAvailableBytes", availableBytes);

        if (modules != null && !modules.isEmpty()) {
            data.put("module_count", String.valueOf(modules.size()));
            for (int i = 0; i < modules.size(); i++) {
                Map<String, String> module = modules.get(i);
                String prefix = "module_" + i + "_";
                putValue(data, prefix + "slot", HardwareInfoUtils.firstNonBlank(
                        module.get("DeviceLocator"), module.get("BankLabel")));
                putValue(data, prefix + "size_bytes", module.get("Capacity"));
                putValue(data, prefix + "speed_mhz",
                        speed(module.get("ConfiguredClockSpeed"), module.get("Speed")));
                putValue(data, prefix + "type", memoryType(
                        module.get("SMBIOSMemoryType"), module.get("MemoryType")));
                putValue(data, prefix + "manufacturer", module.get("Manufacturer"));
                putValue(data, prefix + "part_number", module.get("PartNumber"));
            }
        }

        if (totalBytes < 0L) {
            data.warn("Total physical memory could not be determined");
        }
        return data;
    }

    private static String speed(String configured, String speed) {
        int configuredValue = HardwareInfoUtils.parseInt(configured, -1);
        if (configuredValue > 0) {
            return String.valueOf(configuredValue);
        }
        int speedValue = HardwareInfoUtils.parseInt(speed, -1);
        return speedValue > 0 ? String.valueOf(speedValue) : null;
    }

    private static String memoryType(String smbiosCode, String cimCode) {
        int smbios = HardwareInfoUtils.parseInt(smbiosCode, -1);
        switch (smbios) {
            case 18:
                return "DDR";
            case 19:
                return "DDR2";
            case 20:
                return "DDR2 FB-DIMM";
            case 24:
                return "DDR3";
            case 26:
                return "DDR4";
            case 27:
                return "LPDDR";
            case 28:
                return "LPDDR2";
            case 29:
                return "LPDDR3";
            case 30:
                return "LPDDR4";
            case 34:
                return "DDR5";
            case 35:
                return "LPDDR5";
            default:
                break;
        }
        int cim = HardwareInfoUtils.parseInt(cimCode, -1);
        switch (cim) {
            case 20:
                return "DDR";
            case 21:
                return "DDR2";
            case 22:
                return "DDR2 FB-DIMM";
            case 24:
                return "DDR3";
            case 26:
                return "DDR4";
            case 34:
                return "DDR5";
            default:
                return smbiosCode == null && cimCode == null ? null : "Unknown";
        }
    }

    private static long kilobytesToBytes(String raw) {
        long kilobytes = HardwareInfoUtils.parseLong(raw, -1L);
        return kilobytes < 0L ? -1L : kilobytes * 1024L;
    }

    private static void putValue(ParsedData data, String key, String value) {
        if (value != null) {
            data.put(key, value);
        }
    }

    private static void put(ParsedData data, String stringKey, String bytesKey, long bytes) {
        if (bytes >= 0L) {
            data.put(stringKey, bytes + " bytes");
            data.put(bytesKey, String.valueOf(bytes));
        }
    }
    @Override
    @Deprecated
    protected java.util.Map<String, String> parseInfo() {
        return parseInfoData().values();
    }

}
