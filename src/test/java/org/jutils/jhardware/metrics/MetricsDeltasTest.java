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

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class MetricsDeltasTest {

    private static final Instant T0 = Instant.parse("2024-01-01T00:00:00Z");
    private static final Instant T1 = T0.plusSeconds(2);

    @Test
    void computesCpuLoadAndCounterRates() {
        MetricsSample first = sample(T0, cpu(500, 0, 100, 400, 0, null),
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));
        MetricsSample second = sample(T1, cpu(540, 0, 110, 450, 0, null),
                disk(2000, 4000, 20, 40, 1100),
                network(3000, 6000, 30, 60));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertEquals(50.0, result.getCpu().getLoadPercent(), 0.001);
        assertEquals(50.0, result.getCpu().getCores().get(0)
                .getLoadPercent(), 0.001);
        DiskCounters disk = result.getDisks().get(0);
        assertEquals(500.0, disk.getReadBytesPerSecond(), 0.001);
        assertEquals(1000.0, disk.getWriteBytesPerSecond(), 0.001);
        assertEquals(5.0, disk.getReadOperationsPerSecond(), 0.001);
        assertEquals(10.0, disk.getWriteOperationsPerSecond(), 0.001);
        assertEquals(50.0, disk.getBusyPercent(), 0.001);
        NetworkCounters network = result.getNetwork().get(0);
        assertEquals(1000.0, network.getRxBytesPerSecond(), 0.001);
        assertEquals(2000.0, network.getTxBytesPerSecond(), 0.001);
        assertEquals(10.0, network.getRxPacketsPerSecond(), 0.001);
        assertEquals(20.0, network.getTxPacketsPerSecond(), 0.001);
    }

    @Test
    void treatsDecreasingCountersAsReset() {
        MetricsSample first = sample(T0, cpu(500, 0, 100, 400, 0, null),
                disk(2000, 2000, 20, 20, 200),
                network(2000, 2000, 20, 20));
        MetricsSample second = sample(T1, cpu(400, 0, 90, 350, 0, null),
                disk(1000, 1000, 10, 10, 100),
                network(1000, 1000, 10, 10));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertNull(result.getCpu().getLoadPercent());
        assertNull(result.getDisks().get(0).getReadBytesPerSecond());
        assertNull(result.getNetwork().get(0).getRxBytesPerSecond());
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.startsWith("Counter reset:")));
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.contains("CPU counters reset")));
    }

    @Test
    void treatsPerCoreResetAsUnknown() {
        CpuSample first = cpu(500, 0, 100, 400, 0, null);
        CpuTimes lower = new CpuTimes(400, 0, 90, 350, 0, 0, 0, 0);
        CpuSample second = new CpuSample(T1, lower, null, null,
                Collections.singletonList(new CpuCoreSample(0, lower, null)));
        MetricsSample firstSample = sample(T0, first,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));
        MetricsSample secondSample = sample(T1, second,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));

        MetricsSample result = MetricsDeltas.apply(firstSample, secondSample);

        assertNull(result.getCpu().getCores().get(0).getLoadPercent());
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.contains("CPU core 0 counters reset")));
    }

    @Test
    void clampsBusyPercentTo100() {
        MetricsSample first = sample(T0, cpu(500, 0, 100, 400, 0, null),
                disk(1000, 2000, 10, 20, 0),
                network(1000, 2000, 10, 20));
        MetricsSample second = sample(T1, cpu(540, 0, 110, 450, 0, null),
                disk(2000, 4000, 20, 40, 100000),
                network(3000, 6000, 30, 60));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertEquals(100.0, result.getDisks().get(0).getBusyPercent(), 0.001);
    }

    @Test
    void leavesRatesNullWithoutElapsedTime() {
        MetricsSample first = sample(T0, cpu(500, 0, 100, 400, 0, null),
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));
        MetricsSample second = sample(T0, cpu(540, 0, 110, 450, 0, null),
                disk(2000, 4000, 20, 40, 1100),
                network(3000, 6000, 30, 60));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertNull(result.getCpu().getLoadPercent());
        assertNull(result.getDisks().get(0).getReadBytesPerSecond());
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.contains("no elapsed time")));
    }

    @Test
    void preservesDirectCpuLoadWhenRawTimesAreUnavailable() {
        CpuSample previous = new CpuSample(T0, null, null, null,
                Collections.singletonList(new CpuCoreSample(0, null, null)));
        CpuSample current = new CpuSample(T1, null, 42.0, null,
                Collections.singletonList(new CpuCoreSample(0, null, 33.0)));
        MetricsSample first = sample(T0, previous,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));
        MetricsSample second = sample(T1, current,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertEquals(42.0, result.getCpu().getLoadPercent(), 0.001);
        assertEquals(33.0, result.getCpu().getCores().get(0)
                .getLoadPercent(), 0.001);
    }

    @Test
    void warnsWhenCpuCountersDoNotAdvance() {
        CpuSample previous = cpu(500, 0, 100, 400, 0, null);
        CpuSample current = cpu(500, 0, 100, 400, 0, null);
        MetricsSample first = sample(T0, previous,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));
        MetricsSample second = sample(T1, current,
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertNull(result.getCpu().getLoadPercent());
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.contains("did not advance")));
    }

    @Test
    void omitsDisappearedDevicesAndLeavesNewOnesWithoutRates() {
        MetricsSample first = new MetricsSample(T0,
                cpu(500, 0, 100, 400, 0, null),
                new MemorySample(T0, 100L, 50L, 60L, 0L, 0L, 0L, 0L),
                Collections.singletonList(diskFor("sda", 1000, 2000, 10, 20, 100)),
                Collections.singletonList(networkFor("eth0", 1000, 2000, 10, 20)),
                Collections.<String>emptyList());
        MetricsSample second = new MetricsSample(T1,
                cpu(540, 0, 110, 450, 0, null),
                new MemorySample(T1, 100L, 50L, 60L, 0L, 0L, 0L, 0L),
                Collections.singletonList(diskFor("sdb", 2000, 4000, 20, 40, 200)),
                Collections.singletonList(networkFor("eth1", 3000, 6000, 30, 60)),
                Collections.<String>emptyList());

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertEquals(1, result.getDisks().size());
        assertEquals("sdb", result.getDisks().get(0).getDevice());
        assertNull(result.getDisks().get(0).getReadBytesPerSecond());
        assertEquals(1, result.getNetwork().size());
        assertEquals("eth1", result.getNetwork().get(0).getInterfaceName());
        assertNull(result.getNetwork().get(0).getRxBytesPerSecond());
    }

    @Test
    void warnsWhenTimestampsAreMissing() {
        MetricsSample first = new MetricsSample(null,
                cpu(500, 0, 100, 400, 0, null),
                new MemorySample(null, 100L, 50L, 60L, 0L, 0L, 0L, 0L),
                Collections.singletonList(disk(1000, 2000, 10, 20, 100)),
                Collections.singletonList(network(1000, 2000, 10, 20)),
                Collections.<String>emptyList());
        MetricsSample second = new MetricsSample(null,
                cpu(540, 0, 110, 450, 0, null),
                new MemorySample(null, 100L, 50L, 60L, 0L, 0L, 0L, 0L),
                Collections.singletonList(disk(2000, 4000, 20, 40, 1100)),
                Collections.singletonList(network(3000, 6000, 30, 60)),
                Collections.<String>emptyList());

        MetricsSample result = MetricsDeltas.apply(first, second);

        assertNull(result.getCpu().getLoadPercent());
        assertNull(result.getDisks().get(0).getReadBytesPerSecond());
        assertTrue(result.getWarnings().stream().anyMatch(
                warning -> warning.contains("no timestamp")));
    }

    @Test
    void initialSampleHasNoRates() {
        MetricsSample sample = sample(T0, cpu(500, 0, 100, 400, 0, null),
                disk(1000, 2000, 10, 20, 100),
                network(1000, 2000, 10, 20));

        assertNull(sample.getCpu().getLoadPercent());
        assertNull(sample.getDisks().get(0).getReadBytesPerSecond());
        assertNull(sample.getNetwork().get(0).getRxBytesPerSecond());
        assertNotNull(sample.getCpu().getTotalTimes());
    }

    private static MetricsSample sample(Instant timestamp, CpuSample cpu,
            DiskCounters disk, NetworkCounters network) {
        return new MetricsSample(timestamp, cpu,
                new MemorySample(timestamp, 100L, 50L, 60L, 0L, 0L, 0L, 0L),
                Collections.singletonList(disk),
                Collections.singletonList(network),
                Collections.<String>emptyList());
    }

    private static CpuSample cpu(long user, long nice, long system, long idle,
            long iowait, Double load) {
        CpuTimes aggregate = new CpuTimes(user, nice, system, idle, iowait,
                0L, 0L, 0L);
        CpuTimes coreTimes = new CpuTimes(user, nice, system, idle, iowait,
                0L, 0L, 0L);
        List<CpuCoreSample> cores = Collections.singletonList(
                new CpuCoreSample(0, coreTimes, load));
        return new CpuSample(T0, aggregate, load, 2400.0, cores);
    }

    private static DiskCounters disk(long readBytes, long writeBytes,
            long reads, long writes, long busyMillis) {
        return new DiskCounters("sda", T0, readBytes, writeBytes, reads, writes,
                busyMillis, null, null, null, null, null);
    }

    private static NetworkCounters network(long rxBytes, long txBytes,
            long rxPackets, long txPackets) {
        return new NetworkCounters("eth0", T0, rxBytes, txBytes, rxPackets,
                txPackets, 0L, 0L, 0L, 0L, null, null, null, null);
    }

    private static DiskCounters diskFor(String name, long readBytes, long writeBytes,
            long reads, long writes, long busyMillis) {
        return new DiskCounters(name, T0, readBytes, writeBytes, reads, writes,
                busyMillis, null, null, null, null, null);
    }

    private static NetworkCounters networkFor(String name, long rxBytes,
            long txBytes, long rxPackets, long txPackets) {
        return new NetworkCounters(name, T0, rxBytes, txBytes, rxPackets,
                txPackets, 0L, 0L, 0L, 0L, null, null, null, null);
    }
}
