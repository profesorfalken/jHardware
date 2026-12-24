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

/**
 * Cumulative network counters and optional rates calculated from a previous
 * sample.
 */
public final class NetworkCounters {

    private final String interfaceName;
    private final Instant timestamp;
    private final Long rxBytes;
    private final Long txBytes;
    private final Long rxPackets;
    private final Long txPackets;
    private final Long rxErrors;
    private final Long txErrors;
    private final Long rxDropped;
    private final Long txDropped;
    private final Double rxBytesPerSecond;
    private final Double txBytesPerSecond;
    private final Double rxPacketsPerSecond;
    private final Double txPacketsPerSecond;

    public NetworkCounters(String interfaceName, Instant timestamp, Long rxBytes,
            Long txBytes, Long rxPackets, Long txPackets, Long rxErrors,
            Long txErrors, Long rxDropped, Long txDropped,
            Double rxBytesPerSecond, Double txBytesPerSecond,
            Double rxPacketsPerSecond, Double txPacketsPerSecond) {
        this.interfaceName = interfaceName;
        this.timestamp = timestamp;
        this.rxBytes = rxBytes;
        this.txBytes = txBytes;
        this.rxPackets = rxPackets;
        this.txPackets = txPackets;
        this.rxErrors = rxErrors;
        this.txErrors = txErrors;
        this.rxDropped = rxDropped;
        this.txDropped = txDropped;
        this.rxBytesPerSecond = rxBytesPerSecond;
        this.txBytesPerSecond = txBytesPerSecond;
        this.rxPacketsPerSecond = rxPacketsPerSecond;
        this.txPacketsPerSecond = txPacketsPerSecond;
    }

    public String getInterfaceName() {
        return interfaceName;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Long getRxBytes() {
        return rxBytes;
    }

    public Long getTxBytes() {
        return txBytes;
    }

    public Long getRxPackets() {
        return rxPackets;
    }

    public Long getTxPackets() {
        return txPackets;
    }

    public Long getRxErrors() {
        return rxErrors;
    }

    public Long getTxErrors() {
        return txErrors;
    }

    public Long getRxDropped() {
        return rxDropped;
    }

    public Long getTxDropped() {
        return txDropped;
    }

    public Double getRxBytesPerSecond() {
        return rxBytesPerSecond;
    }

    public Double getTxBytesPerSecond() {
        return txBytesPerSecond;
    }

    public Double getRxPacketsPerSecond() {
        return rxPacketsPerSecond;
    }

    public Double getTxPacketsPerSecond() {
        return txPacketsPerSecond;
    }
}
