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
package org.jutils.jhardware.info.storage.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.storage.AbstractStorageInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Storage information from Windows WMI.
 */
public final class WindowsStorageInfo extends AbstractStorageInfo {

    private static final Pattern DEVICE_ID = Pattern.compile(
            "DeviceID=\\\"([^\\\"]+)\\\"");

    @Override
    protected ParsedData parseInfoData() {
        List<Map<String, String>> drives = WmiSupport.list(WMIClass.WIN32_DISKDRIVE);
        List<Map<String, String>> partitions = WmiSupport.list(
                WMIClass.WIN32_DISKPARTITION);
        List<Map<String, String>> physical = WmiSupport.list(
                "root/Microsoft/Windows/Storage", "MSFT_PhysicalDisk");
        List<Map<String, String>> associations = WmiSupport.list(
                "root/cimv2", "Win32_LogicalDiskToPartition");
        List<Map<String, String>> logical = WmiSupport.list(WMIClass.WIN32_LOGICALDISK);
        ParsedData data = parseWmi(drives, partitions, physical, associations, logical);
        if (drives.isEmpty()) {
            data.warn("WMI class Win32_DiskDrive returned no data");
        }
        return data;
    }

    static ParsedData parseWmi(List<Map<String, String>> drives,
            List<Map<String, String>> partitions) {
        return parseWmi(drives, partitions, null, null, null);
    }

    static ParsedData parseWmi(List<Map<String, String>> drives,
            List<Map<String, String>> partitions,
            List<Map<String, String>> physical) {
        return parseWmi(drives, partitions, physical, null, null);
    }

    /**
     * @param drives       {@code Win32_DiskDrive} instances
     * @param partitions   {@code Win32_DiskPartition} instances
     * @param physical     {@code MSFT_PhysicalDisk} instances
     * @param associations {@code Win32_LogicalDiskToPartition} instances
     * @param logical      {@code Win32_LogicalDisk} instances
     * @return parsed data
     */
    static ParsedData parseWmi(List<Map<String, String>> drives,
            List<Map<String, String>> partitions,
            List<Map<String, String>> physical,
            List<Map<String, String>> associations,
            List<Map<String, String>> logical) {
        ParsedData data = ParsedData.empty();
        if (drives == null) {
            return data;
        }
        Map<String, Map<String, String>> logicalByPartition = logicalByPartition(
                associations, logical);
        int count = 0;
        for (Map<String, String> drive : drives) {
            String prefix = "disk_" + count + "_";
            String model = HardwareInfoUtils.firstNonBlank(
                    drive.get("Model"), drive.get("Caption"));
            data.put(prefix + "name", HardwareInfoUtils.firstNonBlank(
                    drive.get("DeviceID"), drive.get("Caption")));
            put(data, prefix + "model", model);
            put(data, prefix + "serial", drive.get("SerialNumber"));
            Long size = longOrNull(drive.get("Size"));
            if (size != null) {
                data.put(prefix + "size_bytes", String.valueOf(size));
            }
            Map<String, String> physicalDisk = findPhysical(drive, physical);
            String type = type(model, drive.get("MediaType"),
                    drive.get("InterfaceType"), physicalDisk);
            data.put(prefix + "type", type);
            data.put(prefix + "interface_type", interfaceType(
                    drive.get("InterfaceType"), physicalDisk));
            Boolean removable = removable(drive.get("MediaType"),
                    drive.get("InterfaceType"), type, physicalDisk);
            if (removable != null) {
                data.put(prefix + "removable", String.valueOf(removable));
            }

            String diskIndex = drive.get("Index");
            int partitionCount = 0;
            if (partitions != null && diskIndex != null) {
                for (Map<String, String> partition : partitions) {
                    if (!diskIndex.equals(partition.get("DiskIndex"))) {
                        continue;
                    }
                    String partitionPrefix = prefix + "partition_"
                            + partitionCount + "_";
                    data.put(partitionPrefix + "name", partition.get("Name"));
                    Long partitionSize = longOrNull(partition.get("Size"));
                    if (partitionSize != null) {
                        data.put(partitionPrefix + "size_bytes",
                                String.valueOf(partitionSize));
                    }
                    Map<String, String> volume = logicalByPartition.get(
                            partition.get("DeviceID"));
                    if (volume != null) {
                        put(data, partitionPrefix + "filesystem",
                                volume.get("FileSystem"));
                        put(data, partitionPrefix + "mount_point",
                                volume.get("DeviceID"));
                        put(data, partitionPrefix + "free_bytes",
                                volume.get("FreeSpace"));
                    }
                    partitionCount++;
                }
            }
            data.put(prefix + "partition_count", String.valueOf(partitionCount));
            count++;
        }
        data.put("disk_count", String.valueOf(count));
        return data;
    }

    private static Map<String, Map<String, String>> logicalByPartition(
            List<Map<String, String>> associations, List<Map<String, String>> logical) {
        Map<String, Map<String, String>> volumes = new LinkedHashMap<>();
        if (logical == null) {
            return volumes;
        }
        Map<String, Map<String, String>> byDevice = new LinkedHashMap<>();
        for (Map<String, String> volume : logical) {
            if (volume.get("DeviceID") != null) {
                byDevice.put(volume.get("DeviceID"), volume);
            }
        }
        if (associations != null) {
            for (Map<String, String> association : associations) {
                String partition = deviceId(association.get("Antecedent"));
                String volume = deviceId(association.get("Dependent"));
                if (partition != null && volume != null && byDevice.containsKey(volume)) {
                    volumes.put(partition, byDevice.get(volume));
                }
            }
        }
        return volumes;
    }

    private static String deviceId(String value) {
        if (value == null) {
            return null;
        }
        Matcher matcher = DEVICE_ID.matcher(value);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static Map<String, String> findPhysical(Map<String, String> drive,
            List<Map<String, String>> physical) {
        if (physical == null) {
            return null;
        }
        String serial = normalize(drive.get("SerialNumber"));
        String model = normalize(drive.get("Model"));
        String index = drive.get("Index");
        for (Map<String, String> disk : physical) {
            if (serial != null && serial.equals(normalize(disk.get("SerialNumber")))) {
                return disk;
            }
            if (index != null && index.equals(disk.get("DeviceId"))) {
                return disk;
            }
        }
        for (Map<String, String> disk : physical) {
            if (model != null && model.equals(normalize(disk.get("FriendlyName")))) {
                return disk;
            }
        }
        return null;
    }

    private static String type(String model, String mediaType,
            String interfaceType, Map<String, String> physical) {
        if (physical != null) {
            String busType = physical.get("BusType");
            String media = physical.get("MediaType");
            if ("7".equals(busType)) {
                return "Removable";
            }
            if ("17".equals(busType)) {
                return "NVMe";
            }
            if ("4".equals(media)) {
                return "SSD";
            }
            if ("3".equals(media)) {
                return "HDD";
            }
            if ("5".equals(media)) {
                return "SCM";
            }
        }
        String text = (normalize(model) == null ? "" : normalize(model))
                + " " + (normalize(mediaType) == null ? "" : normalize(mediaType));
        if (text.contains("NVME")) {
            return "NVMe";
        }
        if (text.contains("SSD")) {
            return "SSD";
        }
        if (text.contains("OPTICAL") || text.contains("CD-ROM")
                || text.contains("CD ROM") || text.contains("DVD")
                || text.contains("BLU-RAY") || text.contains("BD-RE")
                || text.contains("BD-ROM")) {
            return "Optical";
        }
        if (text.contains("REMOVABLE") || text.contains("EXTERNAL")
                || "USB".equalsIgnoreCase(interfaceType)) {
            return "Removable";
        }
        if (text.contains("FIXED") || text.contains("HDD")) {
            return "HDD";
        }
        return "Unknown";
    }

    private static String interfaceType(String raw, Map<String, String> physical) {
        if (physical != null) {
            String bus = physical.get("BusType");
            if ("17".equals(bus)) {
                return "NVMe";
            }
            if ("11".equals(bus)) {
                return "SATA";
            }
            if ("10".equals(bus)) {
                return "SAS";
            }
            if ("7".equals(bus)) {
                return "USB";
            }
            if ("8".equals(bus)) {
                return "RAID";
            }
        }
        return raw == null ? null : raw.toUpperCase(Locale.ROOT);
    }

    private static Boolean removable(String mediaType, String interfaceType,
            String diskType, Map<String, String> physical) {
        if ("Removable".equals(diskType) || "Optical".equals(diskType)) {
            return Boolean.TRUE;
        }
        if (physical != null && "7".equals(physical.get("BusType"))) {
            return Boolean.TRUE;
        }
        if ("USB".equalsIgnoreCase(interfaceType)) {
            return Boolean.TRUE;
        }
        String media = normalize(mediaType);
        if (media == null) {
            return null;
        }
        if (media.contains("REMOVABLE") || media.contains("EXTERNAL")) {
            return Boolean.TRUE;
        }
        if (media.contains("FIXED") || media.contains("HARD DISK")) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static Long longOrNull(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }

    private static void put(ParsedData data, String key, String value) {
        if (value != null) {
            data.put(key, value);
        }
    }
}
