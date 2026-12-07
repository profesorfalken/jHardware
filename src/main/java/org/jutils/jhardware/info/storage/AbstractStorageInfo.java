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
package org.jutils.jhardware.info.storage;

import java.util.ArrayList;
import java.util.List;
import org.jutils.jhardware.info.HardwareInfo;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.model.DiskInfo;
import org.jutils.jhardware.model.PartitionInfo;
import org.jutils.jhardware.model.StorageInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Base class for storage providers.
 */
public abstract class AbstractStorageInfo implements HardwareInfo {

    @Override
    public StorageInfo getInfo() {
        return build(parseInfoData());
    }

    /**
     * @return parsed storage data
     */
    protected abstract ParsedData parseInfoData();

    protected StorageInfo build(ParsedData data) {
        ParsedData safe = data == null ? ParsedData.empty() : data;
        StorageInfo info = new StorageInfo();
        info.setFullInfo(safe.values());
        info.setWarnings(safe.warnings());

        int count = safe.getInt("disk_count", 0);
        List<DiskInfo> disks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            DiskInfo disk = new DiskInfo();
            disk.setName(safe.get("disk_" + i + "_name"));
            disk.setModel(safe.get("disk_" + i + "_model"));
            disk.setSerialNumber(safe.get("disk_" + i + "_serial"));
            disk.setSizeBytes(longOrNull(safe.get("disk_" + i + "_size_bytes")));
            disk.setType(safe.get("disk_" + i + "_type"));
            disk.setInterfaceType(safe.get("disk_" + i + "_interface_type"));
            disk.setRemovable(HardwareInfoUtils.parseBoolean(
                    safe.get("disk_" + i + "_removable")));
            int partitionCount = safe.getInt("disk_" + i + "_partition_count", 0);
            List<PartitionInfo> partitions = new ArrayList<>();
            for (int j = 0; j < partitionCount; j++) {
                PartitionInfo partition = new PartitionInfo();
                String prefix = "disk_" + i + "_partition_" + j + "_";
                partition.setName(safe.get(prefix + "name"));
                partition.setSizeBytes(longOrNull(safe.get(prefix + "size_bytes")));
                partition.setFilesystem(safe.get(prefix + "filesystem"));
                partition.setMountPoint(safe.get(prefix + "mount_point"));
                partition.setFreeBytes(longOrNull(safe.get(prefix + "free_bytes")));
                partitions.add(partition);
            }
            disk.setPartitions(partitions);
            disks.add(disk);
        }
        info.setDisks(disks);
        return info;
    }

    private static Long longOrNull(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }
}
