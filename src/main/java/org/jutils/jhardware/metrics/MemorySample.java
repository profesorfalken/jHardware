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
 * Memory usage at one instant. Values are bytes and may be {@code null}.
 */
public final class MemorySample {

    private final Instant timestamp;
    private final Long totalBytes;
    private final Long freeBytes;
    private final Long availableBytes;
    private final Long swapTotalBytes;
    private final Long swapFreeBytes;
    private final Long buffersBytes;
    private final Long cachedBytes;

    public MemorySample(Instant timestamp, Long totalBytes, Long freeBytes,
            Long availableBytes, Long swapTotalBytes, Long swapFreeBytes,
            Long buffersBytes, Long cachedBytes) {
        this.timestamp = timestamp;
        this.totalBytes = totalBytes;
        this.freeBytes = freeBytes;
        this.availableBytes = availableBytes;
        this.swapTotalBytes = swapTotalBytes;
        this.swapFreeBytes = swapFreeBytes;
        this.buffersBytes = buffersBytes;
        this.cachedBytes = cachedBytes;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Long getTotalBytes() {
        return totalBytes;
    }

    public Long getFreeBytes() {
        return freeBytes;
    }

    public Long getAvailableBytes() {
        return availableBytes;
    }

    public Long getSwapTotalBytes() {
        return swapTotalBytes;
    }

    public Long getSwapFreeBytes() {
        return swapFreeBytes;
    }

    public Long getBuffersBytes() {
        return buffersBytes;
    }

    public Long getCachedBytes() {
        return cachedBytes;
    }

    public Long getSwapUsedBytes() {
        return subtract(swapTotalBytes, swapFreeBytes);
    }

    private static Long subtract(Long total, Long free) {
        if (total == null || free == null) {
            return null;
        }
        return Math.max(0L, total - free);
    }
}
