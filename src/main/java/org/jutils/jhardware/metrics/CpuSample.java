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
 * CPU counters and CPU load. Load is derived from a previous sample when
 * available; some platforms report it directly.
 */
public final class CpuSample {

    private final Instant timestamp;
    private final CpuTimes totalTimes;
    private final Double loadPercent;
    private final Double mhz;
    private final List<CpuCoreSample> cores;

    public CpuSample(Instant timestamp, CpuTimes totalTimes, Double loadPercent,
            Double mhz, List<CpuCoreSample> cores) {
        this.timestamp = timestamp;
        this.totalTimes = totalTimes;
        this.loadPercent = loadPercent;
        this.mhz = mhz;
        this.cores = cores == null ? Collections.<CpuCoreSample>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(cores));
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public CpuTimes getTotalTimes() {
        return totalTimes;
    }

    /**
     * @return CPU load from 0 to 100, or {@code null} when it cannot be
     *         derived; Windows can populate it directly from a performance
     *         counter even on the first sample
     */
    public Double getLoadPercent() {
        return loadPercent;
    }

    /**
     * @return current/estimated CPU frequency in MHz, or {@code null}
     */
    public Double getMhz() {
        return mhz;
    }

    public List<CpuCoreSample> getCores() {
        return cores;
    }
}
