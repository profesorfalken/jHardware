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
import java.util.Collections;
import java.util.List;

/**
 * A set of cumulative metrics collected in one sampling call and optional
 * computed rates.
 *
 * <p>The first sample from {@link HardwareMetrics#sample()} has no computed
 * rates; pass it to {@link HardwareMetrics#sampleSince(MetricsSample)} to
 * obtain the next sample with rates. CPU load is present only when it can be
 * derived from the two samples or when the platform reports it directly. All
 * lists are unmodifiable.</p>
 */
public final class MetricsSample {

    private final Instant timestamp;
    private final CpuSample cpu;
    private final MemorySample memory;
    private final List<DiskCounters> disks;
    private final List<NetworkCounters> network;
    private final List<String> warnings;

    public MetricsSample(Instant timestamp, CpuSample cpu, MemorySample memory,
            List<DiskCounters> disks, List<NetworkCounters> network,
            List<String> warnings) {
        this.timestamp = timestamp;
        this.cpu = cpu;
        this.memory = memory;
        this.disks = disks == null ? Collections.<DiskCounters>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(disks));
        this.network = network == null ? Collections.<NetworkCounters>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(network));
        this.warnings = warnings == null ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(warnings));
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public CpuSample getCpu() {
        return cpu;
    }

    public MemorySample getMemory() {
        return memory;
    }

    public List<DiskCounters> getDisks() {
        return disks;
    }

    public List<NetworkCounters> getNetwork() {
        return network;
    }

    public List<String> getWarnings() {
        return warnings;
    }
}
