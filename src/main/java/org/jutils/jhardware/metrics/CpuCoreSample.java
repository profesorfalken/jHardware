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

/**
 * Metrics for a single logical CPU core.
 */
public final class CpuCoreSample {

    private final int index;
    private final CpuTimes times;
    private final Double loadPercent;

    public CpuCoreSample(int index, CpuTimes times, Double loadPercent) {
        this.index = index;
        this.times = times;
        this.loadPercent = loadPercent;
    }

    public int getIndex() {
        return index;
    }

    /**
     * @return cumulative counters, or {@code null} when unavailable
     */
    public CpuTimes getTimes() {
        return times;
    }

    /**
     * @return CPU load from 0 to 100, or {@code null} on the first sample or
     *         when the counters could not be compared
     */
    public Double getLoadPercent() {
        return loadPercent;
    }
}
