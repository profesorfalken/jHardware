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
package org.jutils.jhardware.info.network.windows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.TestData;
import org.jutils.jhardware.model.NetworkInterfaceInfo;

class WindowsNetworkInfoTest {

    @Test
    void appliesRawCountersMatchedByAdapterName() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Wi-Fi");
        Map<String, String> adapter = TestData.map(
                "NetConnectionID", "Wi-Fi",
                "Name", "Intel(R) Wi-Fi 6E AX211 160MHz");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Intel(R) Wi-Fi 6E AX211 160MHz",
                "BytesReceivedPersec", "123456789",
                "BytesSentPersec", "98765432",
                "PacketsReceivedUnicastPersec", "1000",
                "PacketsReceivedNonUnicastPersec", "7",
                "PacketsSentUnicastPersec", "900",
                "PacketsOutboundErrors", "2",
                "PacketsReceivedErrors", "3",
                "PacketsOutboundDiscarded", "4",
                "PacketsReceivedDiscarded", "5"));

        boolean applied = WindowsNetworkInfo.applyCounters(info, adapter, counters);

        assertTrue(applied);
        assertEquals("123456789", info.getReceivedBytes());
        assertEquals("98765432", info.getTransmittedBytes());
        assertEquals("1007", info.getReceivedPackets());
        assertEquals("900", info.getTransmittedPackets());
        assertEquals(Long.valueOf(3L), info.getRxErrors());
        assertEquals(Long.valueOf(2L), info.getTxErrors());
        assertEquals(Long.valueOf(5L), info.getRxDropped());
        assertEquals(Long.valueOf(4L), info.getTxDropped());
    }

    @Test
    void usesCurrentBandwidthOnlyWhenSpeedIsMissing() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Ethernet");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Ethernet",
                "BytesReceivedPerSec", "42",
                "BytesSentPerSec", "24",
                "CurrentBandwidth", "1000000000"));

        assertTrue(WindowsNetworkInfo.applyCounters(info, null, counters));
        assertEquals(Long.valueOf(1000L), info.getSpeedMbps());
    }

    @Test
    void doesNotMatchRowsWithUnrelatedNames() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Wi-Fi");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Ethernet", "BytesReceivedPersec", "10"));

        assertFalse(WindowsNetworkInfo.applyCounters(info, null, counters));
        assertNull(info.getReceivedBytes());
    }

    @Test
    void refusesAmbiguousDuplicateCounterNames() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Ethernet");
        List<Map<String, String>> counters = Arrays.asList(
                TestData.map("Name", "Ethernet", "BytesReceivedPersec", "10"),
                TestData.map("Name", "ethernet ", "BytesReceivedPersec", "20"));

        assertFalse(WindowsNetworkInfo.applyCounters(info, null, counters));
        assertNull(info.getReceivedBytes());
    }

    @Test
    void doesNotReuseClaimedCountersForAnotherInterface() {
        Map<String, String> adapter = TestData.map("Name", "Intel Adapter");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Intel Adapter", "BytesReceivedPersec", "10"));
        Set<Map<String, String>> claimed = Collections.newSetFromMap(
                new IdentityHashMap<Map<String, String>, Boolean>());
        NetworkInterfaceInfo first = new NetworkInterfaceInfo();
        first.setName("Wi-Fi");
        NetworkInterfaceInfo second = new NetworkInterfaceInfo();
        second.setName("Wi-Fi 2");

        assertTrue(WindowsNetworkInfo.applyCounters(first, adapter, counters, claimed));
        assertFalse(WindowsNetworkInfo.applyCounters(second, adapter, counters, claimed));
        assertNull(second.getReceivedBytes());
    }

    @Test
    void prefersReportedPacketTotalsOverComponentSums() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Ethernet");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Ethernet",
                "PacketsReceivedPersec", "999",
                "PacketsReceivedUnicastPersec", "10",
                "PacketsReceivedNonUnicastPersec", "5",
                "PacketsSentPersec", "888"));

        assertTrue(WindowsNetworkInfo.applyCounters(info, null, counters));
        assertEquals("999", info.getReceivedPackets());
        assertEquals("888", info.getTransmittedPackets());
    }

    @Test
    void ignoresNegativeCounterValues() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Ethernet");
        List<Map<String, String>> counters = Arrays.asList(TestData.map(
                "Name", "Ethernet",
                "BytesReceivedPersec", "-5",
                "BytesSentPersec", "24"));

        assertTrue(WindowsNetworkInfo.applyCounters(info, null, counters));
        assertNull(info.getReceivedBytes());
        assertEquals("24", info.getTransmittedBytes());
    }

    @Test
    void zeroBandwidthDoesNotInventSpeedAndExistingSpeedWins() {
        NetworkInterfaceInfo zero = new NetworkInterfaceInfo();
        zero.setName("Ethernet");
        List<Map<String, String>> zeroCounters = Arrays.asList(TestData.map(
                "Name", "Ethernet", "BytesReceivedPersec", "1",
                "CurrentBandwidth", "0"));
        assertTrue(WindowsNetworkInfo.applyCounters(zero, null, zeroCounters));
        assertNull(zero.getSpeedMbps());

        NetworkInterfaceInfo preset = new NetworkInterfaceInfo();
        preset.setName("Ethernet");
        preset.setSpeedMbps(500L);
        List<Map<String, String>> fastCounters = Arrays.asList(TestData.map(
                "Name", "Ethernet", "BytesReceivedPersec", "1",
                "CurrentBandwidth", "1000000000"));
        assertTrue(WindowsNetworkInfo.applyCounters(preset, null, fastCounters));
        assertEquals(Long.valueOf(500L), preset.getSpeedMbps());
    }

    @Test
    void doesNotInventCountersWhenNothingMatches() {
        NetworkInterfaceInfo info = new NetworkInterfaceInfo();
        info.setName("Wi-Fi");

        boolean applied = WindowsNetworkInfo.applyCounters(info, null,
                Collections.<Map<String, String>>emptyList());

        assertFalse(applied);
        assertNull(info.getReceivedBytes());
        assertNull(info.getTransmittedBytes());
        assertNull(info.getRxErrors());
        assertNull(info.getTxErrors());
    }
}
