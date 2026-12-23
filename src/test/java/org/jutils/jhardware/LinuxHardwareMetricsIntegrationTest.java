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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.jutils.jhardware.metrics.HardwareMetrics;
import org.jutils.jhardware.metrics.MetricsSample;

@EnabledOnOs(OS.LINUX)
class LinuxHardwareMetricsIntegrationTest {

    @Test
    void samplesAndComputesRatesOnLinux() throws Exception {
        HardwareMetrics metrics = HardwareInfo.getMetrics();
        MetricsSample first = metrics.sample();

        assertNotNull(first.getTimestamp());
        assertNotNull(first.getCpu());
        assertNotNull(first.getCpu().getTotalTimes());
        assertNotNull(first.getMemory().getTotalBytes());
        assertFalse(first.getDisks().isEmpty());
        assertFalse(first.getNetwork().isEmpty());

        Thread.sleep(250L);
        MetricsSample second = metrics.sampleSince(first);

        assertNotNull(second.getTimestamp());
        assertNotNull(second.getCpu());
        assertNotNull(second.getCpu().getLoadPercent());
        assertFalse(second.getDisks().isEmpty());
        assertFalse(second.getNetwork().isEmpty());
    }

    @Test
    void sampleSinceNullIsSafe() {
        MetricsSample sample = HardwareInfo.getMetrics().sampleSince(null);
        assertNotNull(sample);
        assertNotNull(sample.getCpu());
    }
}
