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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.storage.AbstractStorageInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Storage information from Windows WMI.
 */
public final class WindowsStorageInfo extends AbstractStorageInfo {

    @Override
    protected ParsedData parseInfoData() {
        List<Map<String, String>> drives = WmiSupport.list(WMIClass.WIN32_DISKDRIVE);
        List<Map<String, String>> partitions = WmiSupport.list(
                WMIClass.WIN32_DISKPARTITION);
        ParsedData data = parseWmi(drives, partitions);
        if (drives.isEmpty()) {
            data.warn("WMI class Win32_DiskDrive returned no data");
        }
        return data;
    }

    /**
     * @param drives     {@code Win32_DiskDrive} instances
     * @param partitions {@code Win32_DiskPartition} instances
     * @return parsed data
     */
    static ParsedData parseWmi(List<Map<String, String>> drives,
            List<Map<String, String>> partitions) {
        ParsedData data = ParsedData.empty();
        if (drives == null) {
            return data;
        }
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
            data.put(prefix + "type", type(model, drive.get("MediaType"),
                    drive.get("InterfaceType")));
            data.put(prefix + "removable", String.valueOf(
                    "Removable".equalsIgnoreCase(drive.get("MediaType"))));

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
                    partitionCount++;
                }
            }
            data.put(prefix + "partition_count", String.valueOf(partitionCount));
            count++;
        }
        data.put("disk_count", String.valueOf(count));
        return data;
    }

    private static String type(String model, String mediaType, String interfaceType) {
        String text = (model == null ? "" : model).toUpperCase(Locale.ROOT)
                + " " + (mediaType == null ? "" : mediaType).toUpperCase(Locale.ROOT);
        if (text.contains("NVME")) {
            return "NVMe";
        }
        if (text.contains("SSD")) {
            return "SSD";
        }
        if (text.contains("REMOVABLE")) {
            return "Removable";
        }
        if (text.contains("FIXED")) {
            return "HDD";
        }
        return interfaceType == null ? "Unknown" : interfaceType;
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
