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
 * Cumulative disk counters and optional rates calculated from a previous
 * sample.
 */
public final class DiskCounters {

    private final String device;
    private final Instant timestamp;
    private final Long readBytes;
    private final Long writeBytes;
    private final Long readOperations;
    private final Long writeOperations;
    private final Long busyMillis;
    private final Double readBytesPerSecond;
    private final Double writeBytesPerSecond;
    private final Double readOperationsPerSecond;
    private final Double writeOperationsPerSecond;
    private final Double busyPercent;

    public DiskCounters(String device, Instant timestamp, Long readBytes,
            Long writeBytes, Long readOperations, Long writeOperations,
            Long busyMillis, Double readBytesPerSecond,
            Double writeBytesPerSecond, Double readOperationsPerSecond,
            Double writeOperationsPerSecond, Double busyPercent) {
        this.device = device;
        this.timestamp = timestamp;
        this.readBytes = readBytes;
        this.writeBytes = writeBytes;
        this.readOperations = readOperations;
        this.writeOperations = writeOperations;
        this.busyMillis = busyMillis;
        this.readBytesPerSecond = readBytesPerSecond;
        this.writeBytesPerSecond = writeBytesPerSecond;
        this.readOperationsPerSecond = readOperationsPerSecond;
        this.writeOperationsPerSecond = writeOperationsPerSecond;
        this.busyPercent = busyPercent;
    }

    public String getDevice() {
        return device;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Long getReadBytes() {
        return readBytes;
    }

    public Long getWriteBytes() {
        return writeBytes;
    }

    public Long getReadOperations() {
        return readOperations;
    }

    public Long getWriteOperations() {
        return writeOperations;
    }

    public Long getBusyMillis() {
        return busyMillis;
    }

    public Double getReadBytesPerSecond() {
        return readBytesPerSecond;
    }

    public Double getWriteBytesPerSecond() {
        return writeBytesPerSecond;
    }

    public Double getReadOperationsPerSecond() {
        return readOperationsPerSecond;
    }

    public Double getWriteOperationsPerSecond() {
        return writeOperationsPerSecond;
    }

    public Double getBusyPercent() {
        return busyPercent;
    }
}
