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
package org.jutils.jhardware.info.storage.unix;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.storage.AbstractStorageInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Storage information from Linux sysfs.
 */
public final class UnixStorageInfo extends AbstractStorageInfo {

    private static final Path DEFAULT_BLOCK_ROOT = Paths.get("/sys/block");
    private static final Path DEFAULT_MOUNTS = Paths.get("/proc/mounts");

    private final Path blockRoot;
    private final Path mountsPath;

    public UnixStorageInfo() {
        this(DEFAULT_BLOCK_ROOT, DEFAULT_MOUNTS);
    }

    UnixStorageInfo(Path blockRoot, Path mountsPath) {
        this.blockRoot = blockRoot == null ? DEFAULT_BLOCK_ROOT : blockRoot;
        this.mountsPath = mountsPath == null ? DEFAULT_MOUNTS : mountsPath;
    }

    @Override
    protected ParsedData parseInfoData() {
        return parseBlockDevices(blockRoot, mountsPath);
    }

    /**
     * @param blockRoot  sysfs block directory
     * @param mountsPath mount table
     * @return parsed storage data
     */
    static ParsedData parseBlockDevices(Path blockRoot, Path mountsPath) {
        ParsedData data = ParsedData.empty();
        if (blockRoot == null || !Files.isDirectory(blockRoot)) {
            return data.warn("The block-device sysfs directory is not available");
        }
        Map<String, Mount> mounts = mounts(mountsPath);
        List<Path> disks;
        try (Stream<Path> paths = Files.list(blockRoot)) {
            disks = paths.filter(Files::isDirectory)
                    .filter(UnixStorageInfo::isDisk)
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException | SecurityException ex) {
            return data.warn("Could not list block devices: " + ex.getMessage());
        }

        int count = 0;
        for (Path disk : disks) {
            String name = HardwareInfoUtils.fileName(disk);
            String prefix = "disk_" + count + "_";
            data.put(prefix + "name", name);
            put(data, prefix + "model", read(disk.resolve("device/model")));
            put(data, prefix + "serial", HardwareInfoUtils.firstNonBlank(
                    read(disk.resolve("device/serial")),
                    read(disk.resolve("serial"))));
            Long size = sectorsToBytes(read(disk.resolve("size")));
            if (size != null) {
                data.put(prefix + "size_bytes", String.valueOf(size));
            }
            Boolean removable = HardwareInfoUtils.parseBoolean(
                    read(disk.resolve("removable")));
            if (removable != null) {
                data.put(prefix + "removable", String.valueOf(removable));
            }
            data.put(prefix + "type", type(name, read(disk.resolve("queue/rotational"))));

            List<Path> partitions;
            try (Stream<Path> paths = Files.list(disk)) {
                partitions = paths.filter(Files::isDirectory)
                        .filter(path -> isPartition(disk, path))
                        .sorted()
                        .collect(Collectors.toList());
            } catch (IOException | SecurityException ex) {
                partitions = new ArrayList<>();
                data.warn("Could not list partitions for " + name);
            }
            data.put(prefix + "partition_count", String.valueOf(partitions.size()));
            int partitionIndex = 0;
            for (Path partition : partitions) {
                String partitionName = HardwareInfoUtils.fileName(partition);
                String partitionPrefix = prefix + "partition_" + partitionIndex + "_";
                data.put(partitionPrefix + "name", partitionName);
                Long partitionSize = sectorsToBytes(read(partition.resolve("size")));
                if (partitionSize != null) {
                    data.put(partitionPrefix + "size_bytes",
                            String.valueOf(partitionSize));
                }
                Mount mount = mounts.get(partitionName);
                if (mount != null) {
                    data.put(partitionPrefix + "filesystem", mount.filesystem);
                    data.put(partitionPrefix + "mount_point", mount.mountPoint);
                    Long free = freeBytes(mount.mountPoint);
                    if (free != null) {
                        data.put(partitionPrefix + "free_bytes", String.valueOf(free));
                    }
                }
                partitionIndex++;
            }
            count++;
        }
        data.put("disk_count", String.valueOf(count));
        if (count == 0) {
            data.warn("No physical disks were found in sysfs");
        }
        return data;
    }

    private static boolean isDisk(Path path) {
        String name = HardwareInfoUtils.fileName(path);
        if (name.startsWith("loop") || name.startsWith("ram")
                || name.startsWith("zram") || name.startsWith("dm-")
                || name.startsWith("md")) {
            return false;
        }
        return Files.isDirectory(path.resolve("device"))
                && !Files.exists(path.resolve("partition"));
    }

    private static boolean isPartition(Path disk, Path path) {
        String diskName = HardwareInfoUtils.fileName(disk);
        String name = HardwareInfoUtils.fileName(path);
        return name.startsWith(diskName)
                && name.length() > diskName.length()
                && Files.exists(path.resolve("partition"));
    }

    private static String type(String name, String rotational) {
        if (name.startsWith("nvme")) {
            return "NVMe";
        }
        if ("0".equals(rotational)) {
            return "SSD";
        }
        if ("1".equals(rotational)) {
            return "HDD";
        }
        return "Unknown";
    }

    private static Long sectorsToBytes(String raw) {
        Long sectors = longOrNull(raw);
        return sectors == null ? null : sectors * 512L;
    }

    private static Map<String, Mount> mounts(Path mountsPath) {
        Map<String, Mount> mounts = new LinkedHashMap<>();
        for (String line : HardwareInfoUtils.readLines(
                mountsPath == null ? null : mountsPath.toString())) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length >= 3 && parts[0].startsWith("/dev/")) {
                mounts.put(HardwareInfoUtils.fileName(Paths.get(parts[0])),
                        new Mount(parts[1], parts[2]));
            }
        }
        return mounts;
    }

    private static Long freeBytes(String mountPoint) {
        if (mountPoint == null) {
            return null;
        }
        try {
            FileStore store = Files.getFileStore(Paths.get(mountPoint));
            return store.getUsableSpace();
        } catch (IOException | SecurityException ex) {
            return null;
        }
    }

    private static String read(Path path) {
        return HardwareInfoUtils.readValue(path).orElse(null);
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

    private static final class Mount {

        private final String mountPoint;
        private final String filesystem;

        Mount(String mountPoint, String filesystem) {
            this.mountPoint = mountPoint;
            this.filesystem = filesystem;
        }
    }
}
