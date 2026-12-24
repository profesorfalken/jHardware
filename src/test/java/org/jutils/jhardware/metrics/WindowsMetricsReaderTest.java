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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.jna.win32.StdCallLibrary;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.model.NetworkInterfaceInfo;

class WindowsMetricsReaderTest {

    @Test
    void kernel32UsesWindowsStdCallConvention() {
        assertTrue(StdCallLibrary.class.isAssignableFrom(
                WindowsMetricsReader.Kernel32.class));
    }

    @Test
    void parsesCpuRowsAndTotalLoad() {
        List<Map<String, String>> rows = Arrays.asList(
                TestData.map("Name", "_Total", "PercentProcessorTime", "25"),
                TestData.map("Name", "0", "PercentProcessorTime", "10"),
                TestData.map("Name", "1", "PercentProcessorTime", "40"));
        CpuTimes times = new CpuTimes(100L, 0L, 20L, 300L,
                0L, 0L, 0L, 0L);
        List<String> warnings = new ArrayList<>();

        CpuSample cpu = WindowsMetricsReader.parseCpu(Instant.EPOCH, rows,
                times, 2400.0, warnings);

        assertEquals(25.0, cpu.getLoadPercent(), 0.001);
        assertEquals(2, cpu.getCores().size());
        assertEquals(0, cpu.getCores().get(0).getIndex());
        assertEquals(40.0, cpu.getCores().get(1).getLoadPercent(), 0.001);
        assertEquals(times, cpu.getTotalTimes());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void ignoresInvalidCpuValuesAndClampsPercentages() {
        List<Map<String, String>> rows = Arrays.asList(
                TestData.map("Name", "_Total", "PercentProcessorTime", "150"),
                TestData.map("Name", "0", "PercentProcessorTime", "-3"),
                TestData.map("Name", "1", "PercentProcessorTime", "not-a-number"));
        List<String> warnings = new ArrayList<>();

        CpuSample cpu = WindowsMetricsReader.parseCpu(Instant.EPOCH, rows,
                null, null, warnings);

        assertEquals(100.0, cpu.getLoadPercent(), 0.001);
        assertEquals(0, cpu.getCores().size());
    }

    @Test
    void parsesMemoryAndDiskCounters() {
        List<String> warnings = new ArrayList<>();
        MemorySample memory = WindowsMetricsReader.parseMemory(Instant.EPOCH,
                TestData.map("TotalVisibleMemorySize", "1000",
                        "FreePhysicalMemory", "200"),
                TestData.map("AvailableKBytes", "300"), warnings);
        List<DiskCounters> disks = WindowsMetricsReader.parseDisks(Instant.EPOCH,
                Arrays.asList(
                        TestData.map("Name", "0 C:",
                                "DiskReadBytesPersec", "1000",
                                "DiskWriteBytesPersec", "2000",
                                "DiskReadsPersec", "10",
                                "DiskWritesPersec", "20"),
                        TestData.map("Name", "_Total",
                                "DiskReadBytesPersec", "9999")),
                warnings);

        assertEquals(Long.valueOf(1000L * 1024), memory.getTotalBytes());
        assertEquals(Long.valueOf(300L * 1024), memory.getAvailableBytes());
        assertEquals(1, disks.size());
        assertEquals("0 C:", disks.get(0).getDevice());
        assertEquals(Long.valueOf(1000L), disks.get(0).getReadBytes());
        assertEquals(Long.valueOf(2000L), disks.get(0).getWriteBytes());
        assertEquals(Long.valueOf(10L), disks.get(0).getReadOperations());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void parsesNetworkInterfacesAndWarnsWhenEmpty() {
        NetworkInterfaceInfo iface = new NetworkInterfaceInfo();
        iface.setName("Wi-Fi");
        iface.setReceivedBytes("1000");
        iface.setTransmittedBytes("2000");
        iface.setReceivedPackets("10");
        iface.setTransmittedPackets("20");
        iface.setRxErrors(2L);
        List<String> warnings = new ArrayList<>();

        List<NetworkCounters> network = WindowsMetricsReader.parseNetwork(
                Instant.EPOCH, Collections.singletonList(iface), warnings);

        assertEquals(1, network.size());
        assertEquals("Wi-Fi", network.get(0).getInterfaceName());
        assertEquals(Long.valueOf(1000L), network.get(0).getRxBytes());
        assertEquals(Long.valueOf(2L), network.get(0).getRxErrors());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void missingDataProducesNullsAndWarnings() {
        List<String> warnings = new ArrayList<>();
        CpuSample cpu = WindowsMetricsReader.parseCpu(Instant.EPOCH,
                Collections.<Map<String, String>>emptyList(), null, null, warnings);
        MemorySample memory = WindowsMetricsReader.parseMemory(Instant.EPOCH,
                null, null, warnings);
        List<DiskCounters> disks = WindowsMetricsReader.parseDisks(
                Instant.EPOCH, Collections.<Map<String, String>>emptyList(),
                warnings);
        List<NetworkCounters> network = WindowsMetricsReader.parseNetwork(
                Instant.EPOCH, Collections.<NetworkInterfaceInfo>emptyList(),
                warnings);

        assertNull(cpu.getTotalTimes());
        assertNull(cpu.getLoadPercent());
        assertNull(memory.getTotalBytes());
        assertTrue(disks.isEmpty());
        assertTrue(network.isEmpty());
        assertTrue(warnings.size() >= 3);
    }

    @Test
    void fallsBackToFreeMemoryAndInstanceName() {
        List<String> warnings = new ArrayList<>();
        MemorySample memory = WindowsMetricsReader.parseMemory(Instant.EPOCH,
                TestData.map("TotalVisibleMemorySize", "1000",
                        "FreePhysicalMemory", "200"),
                TestData.map(), warnings);
        List<DiskCounters> disks = WindowsMetricsReader.parseDisks(Instant.EPOCH,
                Collections.singletonList(TestData.map(
                        "InstanceName", "0 C:",
                        "DiskReadBytesPersec", "10")), warnings);

        assertEquals(Long.valueOf(200L * 1024), memory.getAvailableBytes());
        assertEquals(1, disks.size());
        assertEquals("0 C:", disks.get(0).getDevice());
        assertEquals(Long.valueOf(10L), disks.get(0).getReadBytes());
    }

    @Test
    void filetimeCombinesLowAndHighWords() {
        WindowsMetricsReader.FILETIME time = new WindowsMetricsReader.FILETIME();
        time.dwLowDateTime = 0x00000001;
        time.dwHighDateTime = 0x00000001;

        assertEquals(0x0000000100000001L, time.value());
    }
}
