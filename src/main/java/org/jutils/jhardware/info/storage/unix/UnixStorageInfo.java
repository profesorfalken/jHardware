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
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.storage.AbstractStorageInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Storage information from Linux sysfs and mountinfo.
 */
public final class UnixStorageInfo extends AbstractStorageInfo {

    private static final Path DEFAULT_BLOCK_ROOT = Paths.get("/sys/block");
    private static final Path DEFAULT_MOUNTINFO = Paths.get("/proc/self/mountinfo");
    private static final Path DEFAULT_SYS_DEV_BLOCK = Paths.get("/sys/dev/block");

    private final Path blockRoot;
    private final Path mountInfoPath;
    private final Path sysDevBlock;

    public UnixStorageInfo() {
        this(DEFAULT_BLOCK_ROOT, DEFAULT_MOUNTINFO, DEFAULT_SYS_DEV_BLOCK);
    }

    UnixStorageInfo(Path blockRoot, Path mountInfoPath) {
        this(blockRoot, mountInfoPath, DEFAULT_SYS_DEV_BLOCK);
    }

    UnixStorageInfo(Path blockRoot, Path mountInfoPath, Path sysDevBlock) {
        this.blockRoot = blockRoot == null ? DEFAULT_BLOCK_ROOT : blockRoot;
        this.mountInfoPath = mountInfoPath == null
                ? DEFAULT_MOUNTINFO : mountInfoPath;
        this.sysDevBlock = sysDevBlock == null
                ? DEFAULT_SYS_DEV_BLOCK : sysDevBlock;
    }

    @Override
    protected ParsedData parseInfoData() {
        return parseBlockDevices(blockRoot, mountInfoPath, sysDevBlock);
    }

    static ParsedData parseBlockDevices(Path blockRoot, Path mountsPath) {
        return parseBlockDevices(blockRoot, mountsPath, DEFAULT_SYS_DEV_BLOCK);
    }

    /**
     * @param blockRoot    sysfs block directory
     * @param mountsPath   mountinfo/mount table
     * @param sysDevBlock  sysfs device-by-major-minor directory
     * @return parsed storage data
     */
    static ParsedData parseBlockDevices(Path blockRoot, Path mountsPath,
            Path sysDevBlock) {
        ParsedData data = ParsedData.empty();
        if (blockRoot == null || !Files.isDirectory(blockRoot)) {
            return data.warn("The block-device sysfs directory is not available");
        }
        Map<String, List<Mount>> mounts = mounts(mountsPath, sysDevBlock, blockRoot);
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
            String rotational = read(disk.resolve("queue/rotational"));
            String mmcType = read(disk.resolve("device/type"));
            data.put(prefix + "type", type(name, rotational, removable, mmcType));
            put(data, prefix + "interface_type", interfaceType(name));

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
            Mount wholeDiskMount = partitions.isEmpty()
                    ? chooseMount(mounts.get(name)) : null;
            data.put(prefix + "partition_count", String.valueOf(
                    partitions.size() + (wholeDiskMount == null ? 0 : 1)));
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
                Mount mount = chooseMount(mounts.get(partitionName));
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
            if (wholeDiskMount != null) {
                String partitionPrefix = prefix + "partition_" + partitionIndex + "_";
                data.put(partitionPrefix + "name", name);
                if (size != null) {
                    data.put(partitionPrefix + "size_bytes", String.valueOf(size));
                }
                data.put(partitionPrefix + "filesystem", wholeDiskMount.filesystem);
                data.put(partitionPrefix + "mount_point", wholeDiskMount.mountPoint);
                Long free = freeBytes(wholeDiskMount.mountPoint);
                if (free != null) {
                    data.put(partitionPrefix + "free_bytes", String.valueOf(free));
                }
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

    private static String type(String name, String rotational, Boolean removable,
            String mmcType) {
        if (name.startsWith("sr")) {
            return "Optical";
        }
        if (name.startsWith("mmc")) {
            if ("SD".equalsIgnoreCase(mmcType)) {
                return "Removable";
            }
            if ("MMC".equalsIgnoreCase(mmcType)
                    || "EMMC".equalsIgnoreCase(mmcType)) {
                return "eMMC";
            }
            return Boolean.TRUE.equals(removable) ? "Removable" : "Unknown";
        }
        if (Boolean.TRUE.equals(removable)) {
            return "Removable";
        }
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

    private static String interfaceType(String name) {
        if (name.startsWith("nvme")) {
            return "NVMe";
        }
        if (name.startsWith("mmc")) {
            return "MMC";
        }
        if (name.startsWith("sr")) {
            return "Optical";
        }
        return null;
    }

    private static Long sectorsToBytes(String raw) {
        Long sectors = longOrNull(raw);
        return sectors == null ? null : sectors * 512L;
    }

    private static Map<String, List<Mount>> mounts(Path mountInfoPath,
            Path sysDevBlock, Path blockRoot) {
        Map<String, List<Mount>> mounts = new LinkedHashMap<>();
        for (String line : HardwareInfoUtils.readLines(
                mountInfoPath == null ? null : mountInfoPath.toString())) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int separator = trimmed.indexOf(" - ");
            if (separator > 0) {
                String[] fields = trimmed.substring(0, separator).trim().split("\\s+");
                String[] after = trimmed.substring(separator + 3).trim().split("\\s+");
                if (fields.length < 5 || after.length < 2) {
                    continue;
                }
                String majorMinor = fields[2];
                String mountPoint = unescape(fields[4]);
                String filesystem = after[0];
                String source = after[1].split("\\[", 2)[0];
                Mount mount = new Mount(mountPoint, filesystem);
                addMount(mounts, source, mount);
                String mapper = mapperDevice(blockRoot, source);
                if (mapper != null) {
                    addMount(mounts, mapper, mount);
                    addSlavesRecursive(mounts, blockRoot, mapper, mount,
                            new HashSet<String>());
                }
                String resolved = resolvedDeviceName(sysDevBlock, majorMinor);
                if (resolved != null) {
                    addMount(mounts, resolved, mount);
                    addSlavesRecursive(mounts, blockRoot, resolved, mount,
                            new HashSet<String>());
                }
            } else {
                String[] fields = trimmed.split("\\s+");
                if (fields.length >= 3 && fields[0].startsWith("/dev/")) {
                    addMount(mounts, fields[0], new Mount(
                            unescape(fields[1]), fields[2]));
                }
            }
        }
        return mounts;
    }

    private static void addMount(Map<String, List<Mount>> mounts, String device,
            Mount mount) {
        if (device == null || device.trim().isEmpty()) {
            return;
        }
        String name = device.startsWith("/dev/")
                ? HardwareInfoUtils.fileName(Paths.get(device)) : device;
        mounts.computeIfAbsent(name, key -> new ArrayList<>()).add(mount);
    }

    private static String resolvedDeviceName(Path sysDevBlock, String majorMinor) {
        if (sysDevBlock == null || majorMinor == null) {
            return null;
        }
        try {
            Path resolved = sysDevBlock.resolve(majorMinor).toRealPath();
            return HardwareInfoUtils.fileName(resolved);
        } catch (IOException | SecurityException ex) {
            return null;
        }
    }

    private static String mapperDevice(Path blockRoot, String source) {
        if (blockRoot == null || source == null
                || !source.startsWith("/dev/mapper/")) {
            return null;
        }
        String name = source.substring("/dev/mapper/".length());
        try (Stream<Path> paths = Files.list(blockRoot)) {
            for (Path path : paths.filter(Files::isDirectory)
                    .filter(p -> HardwareInfoUtils.fileName(p).startsWith("dm-"))
                    .collect(Collectors.toList())) {
                String mapped = read(path.resolve("dm/name"));
                if (name.equals(mapped)) {
                    return HardwareInfoUtils.fileName(path);
                }
            }
        } catch (IOException | SecurityException ex) {
            return null;
        }
        return null;
    }

    private static void addSlavesRecursive(Map<String, List<Mount>> mounts,
            Path blockRoot, String device, Mount mount, Set<String> visited) {
        if (blockRoot == null || device == null || !visited.add(device)) {
            return;
        }
        Path directory = blockRoot.resolve(device).resolve("slaves");
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.list(directory)) {
            for (String slave : paths.map(HardwareInfoUtils::fileName)
                    .collect(Collectors.toList())) {
                addMount(mounts, slave, mount);
                addSlavesRecursive(mounts, blockRoot, slave, mount, visited);
            }
        } catch (IOException | SecurityException ex) {
            // No slaves available.
        }
    }

    private static String unescape(String value) {
        if (value == null) {
            return null;
        }
        return value.replace("\\040", " ")
                .replace("\\011", "\t")
                .replace("\\012", "\n")
                .replace("\\134", "\\");
    }

    private static Mount chooseMount(List<Mount> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        for (Mount mount : candidates) {
            if ("/".equals(mount.mountPoint)) {
                return mount;
            }
        }
        return candidates.get(0);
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
