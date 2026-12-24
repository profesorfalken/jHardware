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
 * Opt-in live metrics for the current machine.
 *
 * <p>This is not the inventory snapshot: counters are cumulative and rates are
 * computed only when a previous sample is supplied. Make a first call to
 * {@link #sample()} and retain it; then call
 * {@link #sampleSince(MetricsSample)} on the following sample.</p>
 */
public interface HardwareMetrics {

    /**
     * @return a sample with cumulative counters and no computed rates; CPU load
     *         is {@code null} unless the platform exposes it directly
     */
    MetricsSample sample();

    /**
     * @param previous earlier sample from the same metrics instance; {@code null}
     *                 behaves like {@link #sample()}
     * @return a new sample with CPU load and rates when counters advanced
     */
    MetricsSample sampleSince(MetricsSample previous);
}
