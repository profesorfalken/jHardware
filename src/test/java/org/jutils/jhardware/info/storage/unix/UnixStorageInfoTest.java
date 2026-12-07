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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.model.StorageInfo;

@EnabledOnOs(OS.LINUX)
class UnixStorageInfoTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesDisksAndPartitions() throws Exception {
        Path disk = Files.createDirectories(tempDir.resolve("sda"));
        Files.createDirectories(disk.resolve("device"));
        Files.createDirectories(disk.resolve("queue"));
        TestData.write(disk.resolve("device/model"), "Test SSD\n");
        TestData.write(disk.resolve("device/serial"), "SN123\n");
        TestData.write(disk.resolve("size"), "100000000\n");
        TestData.write(disk.resolve("removable"), "0\n");
        TestData.write(disk.resolve("queue/rotational"), "0\n");

        Path partition = Files.createDirectories(disk.resolve("sda1"));
        TestData.write(partition.resolve("size"), "50000000\n");
        TestData.write(partition.resolve("partition"), "1\n");

        Path mounts = tempDir.resolve("mounts");
        TestData.write(mounts, "/dev/sda1 / ext4 rw 0 0\n");

        ParsedData data = UnixStorageInfo.parseBlockDevices(tempDir, mounts);

        assertEquals("1", data.get("disk_count"));
        assertEquals("sda", data.get("disk_0_name"));
        assertEquals("Test SSD", data.get("disk_0_model"));
        assertEquals("SN123", data.get("disk_0_serial"));
        assertEquals(String.valueOf(100000000L * 512L), data.get("disk_0_size_bytes"));
        assertEquals("SSD", data.get("disk_0_type"));
        assertEquals("false", data.get("disk_0_removable"));
        assertEquals("1", data.get("disk_0_partition_count"));
        assertEquals("sda1", data.get("disk_0_partition_0_name"));
        assertEquals("ext4", data.get("disk_0_partition_0_filesystem"));
        assertEquals("/", data.get("disk_0_partition_0_mount_point"));
    }

    @Test
    void buildsTheTypedStorageModel() throws Exception {
        Path disk = Files.createDirectories(tempDir.resolve("sda"));
        Files.createDirectories(disk.resolve("device"));
        Files.createDirectories(disk.resolve("queue"));
        TestData.write(disk.resolve("size"), "1000\n");
        TestData.write(disk.resolve("queue/rotational"), "0\n");
        Path partition = Files.createDirectories(disk.resolve("sda1"));
        TestData.write(partition.resolve("size"), "500\n");
        TestData.write(partition.resolve("partition"), "1\n");
        Path mounts = tempDir.resolve("mounts");
        TestData.write(mounts, "/dev/sda1 / ext4 rw 0 0\n");

        StorageInfo info = new UnixStorageInfo(tempDir, mounts, tempDir).getInfo();

        assertEquals(1, info.getDisks().size());
        assertEquals("SSD", info.getDisks().get(0).getType());
        assertEquals("sda1", info.getDisks().get(0).getPartitions().get(0).getName());
        assertEquals("/", info.getDisks().get(0).getPartitions().get(0).getMountPoint());
    }

    @Test
    void noDisksProducesWarning() throws Exception {
        Path mounts = tempDir.resolve("mounts");
        Files.write(mounts, new byte[0]);

        ParsedData data = UnixStorageInfo.parseBlockDevices(tempDir, mounts);

        assertEquals("0", data.get("disk_count"));
        assertFalse(data.warnings().isEmpty());
    }

    @Test
    void resolvesLvmMountsThroughSlaves() throws Exception {
        Path block = tempDir.resolve("block");
        Path disk = Files.createDirectories(block.resolve("nvme0n1"));
        Files.createDirectories(disk.resolve("device"));
        Files.createDirectories(disk.resolve("queue"));
        TestData.write(disk.resolve("device/model"), "NVMe Disk\n");
        TestData.write(disk.resolve("size"), "100000000\n");
        TestData.write(disk.resolve("removable"), "0\n");
        TestData.write(disk.resolve("queue/rotational"), "0\n");
        Path partition = Files.createDirectories(disk.resolve("nvme0n1p2"));
        TestData.write(partition.resolve("size"), "50000000\n");
        TestData.write(partition.resolve("partition"), "2\n");

        Path dm = Files.createDirectories(block.resolve("dm-0"));
        Files.createDirectories(dm.resolve("slaves/nvme0n1p2"));
        Path sysDev = Files.createDirectories(tempDir.resolve("sys/dev/block"));
        Files.createSymbolicLink(sysDev.resolve("253:0"), dm);
        Path mountInfo = tempDir.resolve("mountinfo");
        TestData.write(mountInfo,
                "36 35 253:0 / / btrfs rw,relatime - btrfs /dev/mapper/root rw,relatime\n");

        ParsedData data = UnixStorageInfo.parseBlockDevices(block, mountInfo, sysDev);

        assertEquals("1", data.get("disk_count"));
        assertEquals("1", data.get("disk_0_partition_count"));
        assertEquals("btrfs", data.get("disk_0_partition_0_filesystem"));
        assertEquals("/", data.get("disk_0_partition_0_mount_point"));
    }

    @Test
    void resolvesChainedLvmOverLuks() throws Exception {
        Path block = tempDir.resolve("block");
        Path disk = Files.createDirectories(block.resolve("nvme0n1"));
        Files.createDirectories(disk.resolve("device"));
        Files.createDirectories(disk.resolve("queue"));
        TestData.write(disk.resolve("size"), "100000000\n");
        TestData.write(disk.resolve("queue/rotational"), "0\n");
        Path partition = Files.createDirectories(disk.resolve("nvme0n1p3"));
        TestData.write(partition.resolve("size"), "50000000\n");
        TestData.write(partition.resolve("partition"), "3\n");
        Path luks = Files.createDirectories(block.resolve("dm-0"));
        Files.createDirectories(luks.resolve("slaves/nvme0n1p3"));
        Path lvm = Files.createDirectories(block.resolve("dm-1"));
        Files.createDirectories(lvm.resolve("slaves/dm-0"));
        Files.createDirectories(lvm.resolve("dm"));
        TestData.write(lvm.resolve("dm/name"), "vg-root\n");
        Path mountInfo = tempDir.resolve("mountinfo");
        TestData.write(mountInfo,
                "36 35 0:29 / / btrfs rw - btrfs /dev/mapper/vg-root rw\n");

        ParsedData data = UnixStorageInfo.parseBlockDevices(block, mountInfo,
                tempDir.resolve("missing-sys-dev"));

        assertEquals("/", data.get("disk_0_partition_0_mount_point"));
        assertEquals("btrfs", data.get("disk_0_partition_0_filesystem"));
    }

    @Test
    void distinguishesEmmcFromSdCards() throws Exception {
        Path emmc = Files.createDirectories(tempDir.resolve("mmcblk0"));
        Files.createDirectories(emmc.resolve("device"));
        Files.createDirectories(emmc.resolve("queue"));
        TestData.write(emmc.resolve("device/type"), "MMC\n");
        TestData.write(emmc.resolve("size"), "1000\n");
        TestData.write(emmc.resolve("removable"), "0\n");
        TestData.write(emmc.resolve("queue/rotational"), "0\n");
        Path sd = Files.createDirectories(tempDir.resolve("mmcblk1"));
        Files.createDirectories(sd.resolve("device"));
        Files.createDirectories(sd.resolve("queue"));
        TestData.write(sd.resolve("device/type"), "SD\n");
        TestData.write(sd.resolve("size"), "1000\n");
        TestData.write(sd.resolve("removable"), "0\n");
        TestData.write(sd.resolve("queue/rotational"), "0\n");
        Path mounts = tempDir.resolve("mounts");
        Files.write(mounts, new byte[0]);

        ParsedData data = UnixStorageInfo.parseBlockDevices(tempDir, mounts);

        assertEquals("eMMC", data.get("disk_0_type"));
        assertEquals("Removable", data.get("disk_1_type"));
    }

    @Test
    void missingBlockDirectoryProducesWarning() {
        ParsedData data = UnixStorageInfo.parseBlockDevices(
                tempDir.resolve("missing"), tempDir.resolve("mounts"));

        assertTrue(data.warnings().stream()
                .anyMatch(warning -> warning.contains("not available")));
    }
}
