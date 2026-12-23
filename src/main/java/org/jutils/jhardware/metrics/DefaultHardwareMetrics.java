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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Default {@link HardwareMetrics} implementation backed by a platform reader.
 */
final class DefaultHardwareMetrics implements HardwareMetrics {

    private final MetricsReader reader;

    DefaultHardwareMetrics(MetricsReader reader) {
        this.reader = reader;
    }

    @Override
    public MetricsSample sample() {
        Instant timestamp = Instant.now();
        List<String> warnings = new ArrayList<>();
        CpuSample cpu = reader.readCpu(timestamp, warnings);
        MemorySample memory = reader.readMemory(timestamp, warnings);
        List<DiskCounters> disks = reader.readDisks(timestamp, warnings);
        List<NetworkCounters> network = reader.readNetwork(timestamp, warnings);
        return new MetricsSample(timestamp, cpu, memory, disks, network, warnings);
    }

    @Override
    public MetricsSample sampleSince(MetricsSample previous) {
        if (previous == null) {
            return sample();
        }
        return MetricsDeltas.apply(previous, sample());
    }
}
