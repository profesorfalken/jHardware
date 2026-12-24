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
package org.jutils.jhardware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jutils.jhardware.metrics.HardwareMetrics;
import org.jutils.jhardware.metrics.MetricsSample;
import org.jutils.jhardware.model.NetworkInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * Smoke tests that exercise the real Windows providers on a Windows runner.
 *
 * <p>They intentionally avoid asserting optional hardware (battery, discrete
 * GPU, multiple monitors) because GitHub runners are virtual machines. The test
 * is skipped on Linux and runs in the Windows CI matrix.</p>
 */
@EnabledOnOs(OS.WINDOWS)
class WindowsHardwareInfoIntegrationTest {

    @Test
    void readsCoreWmiComponents() {
        HardwareInfoService service = new HardwareInfoService();

        assertNotNull(service.getProcessorInfo().getModelName());
        assertFalse(service.getProcessorInfo().getFullInfo().isEmpty());
        assertNotNull(service.getMemoryInfo().getTotalMemoryBytes());
        assertTrue(service.getMemoryInfo().getTotalMemoryBytes() > 0L);
        assertNotNull(service.getBiosInfo());
        assertNotNull(service.getMotherboardInfo());
        assertNotNull(service.getOSInfo().getName());
        NetworkInfo network = service.getNetworkInfo();
        assertNotNull(network);
        assertNotNull(network.getNetworkInterfaces());
        boolean anyCounter = network.getNetworkInterfaces().stream()
                .anyMatch(iface -> iface.getReceivedBytes() != null
                        || iface.getTransmittedBytes() != null
                        || iface.getReceivedPackets() != null
                        || iface.getRxErrors() != null);
        if (!network.getNetworkInterfaces().isEmpty() && !anyCounter) {
            assertTrue(network.getWarnings().stream()
                    .anyMatch(warning -> warning.contains("traffic counters")),
                    "Windows network without counters must carry an explanatory warning");
        }
    }

    @Test
    void storageAndBatteryDegradeWithoutThrowing() {
        HardwareInfoService service = new HardwareInfoService();

        assertNotNull(service.getStorageInfo());
        assertNotNull(service.getBatteryInfo());
        // A Windows VM normally has at least one Win32_DiskDrive.
        assertFalse(service.getStorageInfo().getDisks().isEmpty());
    }

    @Test
    void metricsSampleAndDeltaDoNotThrow() throws Exception {
        HardwareMetrics metrics = serviceMetrics();
        MetricsSample first = metrics.sample();
        Thread.sleep(250L);
        MetricsSample second = metrics.sampleSince(first);

        assertNotNull(first.getCpu());
        assertNotNull(second.getCpu());
        assertNotNull(first.getCpu().getTotalTimes());
        assertFalse(first.getCpu().getCores().isEmpty());
        assertNotNull(first.getMemory());
        assertNotNull(second.getMemory());
        assertNotNull(first.getMemory().getTotalBytes());
        assertTrue(first.getMemory().getTotalBytes() > 0L);
        assertFalse(first.getDisks().isEmpty());
        assertFalse(first.getNetwork().isEmpty());

        Double load = second.getCpu().getLoadPercent();
        assertNotNull(load);
        assertTrue(load >= 0.0 && load <= 100.0);
        assertTrue(second.getCpu().getCores().stream()
                .anyMatch(core -> core.getLoadPercent() != null
                        && core.getLoadPercent() >= 0.0
                        && core.getLoadPercent() <= 100.0));
        assertTrue(second.getDisks().stream().anyMatch(disk ->
                disk.getReadBytesPerSecond() != null
                        || disk.getWriteBytesPerSecond() != null));
        boolean networkRates = second.getNetwork().stream().anyMatch(network ->
                network.getRxBytesPerSecond() != null
                        || network.getTxBytesPerSecond() != null);
        boolean networkWarning = second.getWarnings().stream().anyMatch(warning ->
                warning.toLowerCase(java.util.Locale.ROOT)
                        .contains("traffic counters")
                        || warning.toLowerCase(java.util.Locale.ROOT)
                                .contains("network"));
        assertTrue(networkRates || networkWarning,
                "Expected network rates or an explicit unavailable-counters warning");
    }

    private static HardwareMetrics serviceMetrics() {
        return new HardwareInfoService().metrics();
    }

    @Test
    void snapshotContainsAllComponents() {
        HardwareInfoService service = new HardwareInfoService();
        HardwareSnapshot snapshot = service.getSnapshot();

        assertEquals(10, snapshot.getAll().size());
        assertNotNull(snapshot.getProcessor());
        assertNotNull(snapshot.getStorage());
        assertNotNull(snapshot.getBattery());
    }
}
