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
 * Cumulative CPU time counters, in the units reported by the platform.
 *
 * <p>Use {@link #getTotal()} and the individual getters to compute usage
 * deltas. The values are cumulative since boot; they are not percentages.</p>
 */
public final class CpuTimes {

    private final long user;
    private final long nice;
    private final long system;
    private final long idle;
    private final long iowait;
    private final long irq;
    private final long softirq;
    private final long steal;

    public CpuTimes(long user, long nice, long system, long idle,
            long iowait, long irq, long softirq, long steal) {
        this.user = user;
        this.nice = nice;
        this.system = system;
        this.idle = idle;
        this.iowait = iowait;
        this.irq = irq;
        this.softirq = softirq;
        this.steal = steal;
    }

    public long getUser() {
        return user;
    }

    public long getNice() {
        return nice;
    }

    public long getSystem() {
        return system;
    }

    public long getIdle() {
        return idle;
    }

    public long getIowait() {
        return iowait;
    }

    public long getIrq() {
        return irq;
    }

    public long getSoftirq() {
        return softirq;
    }

    public long getSteal() {
        return steal;
    }

    /**
     * @return sum of all counters, or {@code 0} when it overflows
     */
    public long getTotal() {
        long total = 0L;
        long[] values = {user, nice, system, idle, iowait, irq, softirq, steal};
        for (long value : values) {
            if (value > Long.MAX_VALUE - total) {
                return 0L;
            }
            total += value;
        }
        return total;
    }
}
