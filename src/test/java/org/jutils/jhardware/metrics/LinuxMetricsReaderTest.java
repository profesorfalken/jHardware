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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jutils.jhardware.TestData;

class LinuxMetricsReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesCpuFilesWithoutSystemPaths() throws Exception {
        Path stat = tempDir.resolve("stat");
        TestData.write(stat,
                "cpu  100 0 20 800 10 5 5 0 0 0\n"
                + "cpu0 50 0 10 400 5 2 2 0 0 0\n"
                + "cpu1 50 0 10 400 5 3 3 0 0 0\n");
        LinuxMetricsReader reader = new LinuxMetricsReader(stat,
                tempDir.resolve("meminfo"), tempDir.resolve("netdev"),
                tempDir.resolve("block"));
        List<String> warnings = new ArrayList<>();

        CpuSample cpu = reader.readCpu(Instant.EPOCH, warnings);

        assertNotNull(cpu.getTotalTimes());
        assertEquals(100L, cpu.getTotalTimes().getUser());
        assertEquals(20L, cpu.getTotalTimes().getSystem());
        assertEquals(2, cpu.getCores().size());
        assertEquals(1, cpu.getCores().get(1).getIndex());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void skipsMalformedCpuAndShortDiskRowsWithWarnings() throws Exception {
        Path stat = tempDir.resolve("stat");
        TestData.write(stat,
                "cpu  100 0 20 800 10 5 5 0\n"
                + "cpu0 50 bad 10 400 5 2 2 0\n");
        Path block = Files.createDirectories(tempDir.resolve("block"));
        Path sda = Files.createDirectories(block.resolve("sda"));
        TestData.write(sda.resolve("stat"), "1 2 3 4 5\n");
        LinuxMetricsReader reader = new LinuxMetricsReader(stat,
                tempDir.resolve("meminfo"), tempDir.resolve("netdev"), block);
        List<String> warnings = new ArrayList<>();

        CpuSample cpu = reader.readCpu(Instant.EPOCH, warnings);
        List<DiskCounters> disks = reader.readDisks(Instant.EPOCH, warnings);

        assertNotNull(cpu.getTotalTimes());
        assertTrue(cpu.getCores().isEmpty());
        assertTrue(disks.isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("malformed CPU line")));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("No block-device")));
    }

    @Test
    void parsesMemoryAndNetworkFiles() throws Exception {
        Path meminfo = tempDir.resolve("meminfo");
        TestData.write(meminfo,
                "MemTotal: 1000 kB\n"
                + "MemFree: 200 kB\n"
                + "MemAvailable: 300 kB\n"
                + "SwapTotal: 500 kB\n"
                + "SwapFree: 100 kB\n"
                + "Buffers: 50 kB\n"
                + "Cached: 70 kB\n");
        Path netdev = tempDir.resolve("netdev");
        TestData.write(netdev,
                "Inter-|   Receive |  Transmit\n"
                + " face |bytes packets errs drop fifo frame compressed multicast|bytes packets errs drop fifo colls carrier compressed\n"
                + "  eth0: 1000 10 2 3 0 0 0 0 2000 20 4 5 0 0 0 0\n");
        LinuxMetricsReader reader = new LinuxMetricsReader(
                tempDir.resolve("stat"), meminfo, netdev,
                tempDir.resolve("block"));
        List<String> warnings = new ArrayList<>();

        MemorySample memory = reader.readMemory(Instant.EPOCH, warnings);
        List<NetworkCounters> network = reader.readNetwork(Instant.EPOCH, warnings);

        assertEquals(Long.valueOf(1000L * 1024), memory.getTotalBytes());
        assertEquals(Long.valueOf(300L * 1024), memory.getAvailableBytes());
        assertEquals(Long.valueOf(400L * 1024), memory.getSwapUsedBytes());
        assertEquals(1, network.size());
        assertEquals("eth0", network.get(0).getInterfaceName());
        assertEquals(Long.valueOf(1000L), network.get(0).getRxBytes());
        assertEquals(Long.valueOf(2000L), network.get(0).getTxBytes());
        assertEquals(Long.valueOf(2L), network.get(0).getRxErrors());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void parsesBlockStatAndSkipsPseudoDevices() throws Exception {
        Path block = Files.createDirectories(tempDir.resolve("block"));
        Path sda = Files.createDirectories(block.resolve("sda"));
        TestData.write(sda.resolve("stat"),
                "100 0 20 30 200 0 40 50 0 60 70\n");
        Path loop = Files.createDirectories(block.resolve("loop0"));
        TestData.write(loop.resolve("stat"),
                "1 0 1 1 1 0 1 1 0 1 1\n");
        LinuxMetricsReader reader = new LinuxMetricsReader(
                tempDir.resolve("stat"), tempDir.resolve("meminfo"),
                tempDir.resolve("netdev"), block);
        List<String> warnings = new ArrayList<>();

        List<DiskCounters> disks = reader.readDisks(Instant.EPOCH, warnings);

        assertEquals(1, disks.size());
        DiskCounters disk = disks.get(0);
        assertEquals("sda", disk.getDevice());
        assertEquals(Long.valueOf(20L * 512L), disk.getReadBytes());
        assertEquals(Long.valueOf(40L * 512L), disk.getWriteBytes());
        assertEquals(Long.valueOf(100L), disk.getReadOperations());
        assertEquals(Long.valueOf(200L), disk.getWriteOperations());
        assertEquals(Long.valueOf(60L), disk.getBusyMillis());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void missingSourcesProduceWarningsInsteadOfExceptions() {
        LinuxMetricsReader reader = new LinuxMetricsReader(
                tempDir.resolve("missing-stat"), tempDir.resolve("missing-meminfo"),
                tempDir.resolve("missing-netdev"), tempDir.resolve("missing-block"));
        List<String> warnings = new ArrayList<>();

        CpuSample cpu = reader.readCpu(Instant.EPOCH, warnings);
        MemorySample memory = reader.readMemory(Instant.EPOCH, warnings);
        List<DiskCounters> disks = reader.readDisks(Instant.EPOCH, warnings);
        List<NetworkCounters> network = reader.readNetwork(Instant.EPOCH, warnings);

        assertNull(cpu.getTotalTimes());
        assertNull(memory.getTotalBytes());
        assertFalse(disks.iterator().hasNext());
        assertFalse(network.iterator().hasNext());
        assertTrue(warnings.size() >= 4);
    }
}
