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

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class DefaultHardwareMetricsTest {

    @Test
    void sampleSinceUsesPreviousSampleForLoad() throws Exception {
        final AtomicInteger calls = new AtomicInteger();
        MetricsReader reader = new MetricsReader() {
            @Override
            public CpuSample readCpu(Instant at, List<String> warnings) {
                boolean second = calls.getAndIncrement() > 0;
                CpuTimes times = second
                        ? new CpuTimes(540, 0, 110, 450, 0, 0, 0, 0)
                        : new CpuTimes(500, 0, 100, 400, 0, 0, 0, 0);
                return new CpuSample(at, times, null, 2400.0,
                        Collections.singletonList(
                                new CpuCoreSample(0, times, null)));
            }

            @Override
            public MemorySample readMemory(Instant at, List<String> warnings) {
                return new MemorySample(at, 100L, 50L, 60L, 0L, 0L, 0L, 0L);
            }

            @Override
            public List<DiskCounters> readDisks(Instant at, List<String> warnings) {
                return Collections.singletonList(new DiskCounters("sda", at,
                        calls.get() > 1 ? 2000L : 1000L, 2000L, 10L, 20L,
                        100L, null, null, null, null, null));
            }

            @Override
            public List<NetworkCounters> readNetwork(Instant at,
                    List<String> warnings) {
                return Collections.singletonList(new NetworkCounters("eth0", at,
                        calls.get() > 1 ? 2000L : 1000L, 2000L, 10L, 20L,
                        0L, 0L, 0L, 0L, null, null, null, null));
            }
        };
        DefaultHardwareMetrics metrics = new DefaultHardwareMetrics(reader);

        MetricsSample first = metrics.sample();
        assertNull(first.getCpu().getLoadPercent());
        Thread.sleep(5L);
        MetricsSample second = metrics.sampleSince(first);

        assertEquals(50.0, second.getCpu().getLoadPercent(), 0.001);
        assertNotNull(second.getMemory());
        assertNotNull(second.getDisks());
        assertNotNull(second.getNetwork());
    }
}
