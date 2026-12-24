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

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes CPU load and counter rates between two samples.
 */
final class MetricsDeltas {

    private MetricsDeltas() {
    }

    static MetricsSample apply(MetricsSample previous, MetricsSample current) {
        List<String> warnings = new ArrayList<>(current.getWarnings());
        double seconds = secondsBetween(previous, current, warnings);
        CpuSample cpu = cpu(previous.getCpu(), current.getCpu(), seconds, warnings);
        List<DiskCounters> disks = disks(previous, current, seconds, warnings);
        List<NetworkCounters> network = network(previous, current, seconds, warnings);
        return new MetricsSample(current.getTimestamp(), cpu, current.getMemory(),
                disks, network, warnings);
    }

    private static double secondsBetween(MetricsSample previous,
            MetricsSample current, List<String> warnings) {
        if (previous.getTimestamp() == null || current.getTimestamp() == null) {
            warnings.add("Metrics sample has no timestamp; rates cannot be computed");
            return 0.0;
        }
        Duration elapsed = Duration.between(previous.getTimestamp(),
                current.getTimestamp());
        double seconds = elapsed.toNanos() / 1_000_000_000.0;
        if (seconds <= 0.0) {
            warnings.add("Metrics samples have no elapsed time; rates cannot be computed");
            return 0.0;
        }
        return seconds;
    }

    private static CpuSample cpu(CpuSample previous, CpuSample current,
            double seconds, List<String> warnings) {
        if (current == null) {
            return null;
        }
        Double load = current.getLoadPercent();
        if (seconds > 0.0 && previous != null) {
            Long totalDelta = delta(previous.getTotalTimes(), current.getTotalTimes());
            Long idleDelta = idleDelta(previous.getTotalTimes(), current.getTotalTimes());
            boolean hasTimes = previous.getTotalTimes() != null
                    && current.getTotalTimes() != null;
            if (totalDelta != null && idleDelta != null && totalDelta > 0L
                    && idleDelta >= 0L && idleDelta <= totalDelta) {
                load = clamp(100.0 * (totalDelta - idleDelta) / totalDelta);
            } else if (hasTimes && totalDelta != null && totalDelta == 0L) {
                if (load == null) {
                    warnings.add("CPU counters did not advance between samples; "
                            + "derived CPU load is null");
                }
            } else if (hasTimes && load == null) {
                warnings.add("CPU counters reset or were unavailable; "
                        + "derived CPU load is null");
            }
        }
        Map<Integer, CpuCoreSample> previousCores = coreMap(previous);
        List<CpuCoreSample> cores = new ArrayList<>();
        for (CpuCoreSample core : current.getCores()) {
            Double coreLoad = core.getLoadPercent();
            CpuCoreSample old = previousCores.get(core.getIndex());
            if (seconds > 0.0 && old != null) {
                Long totalDelta = delta(old.getTimes(), core.getTimes());
                Long idleDelta = idleDelta(old.getTimes(), core.getTimes());
                boolean hasTimes = old.getTimes() != null
                        && core.getTimes() != null;
                if (totalDelta != null && idleDelta != null && totalDelta > 0L
                        && idleDelta >= 0L && idleDelta <= totalDelta) {
                    coreLoad = clamp(100.0 * (totalDelta - idleDelta) / totalDelta);
                } else if (hasTimes && totalDelta != null && totalDelta == 0L) {
                    if (coreLoad == null) {
                        warnings.add("CPU core " + core.getIndex()
                                + " counters did not advance; derived load is null");
                    }
                } else if (hasTimes && coreLoad == null) {
                    warnings.add("CPU core " + core.getIndex()
                            + " counters reset; load is null");
                }
            }
            cores.add(new CpuCoreSample(core.getIndex(), core.getTimes(), coreLoad));
        }
        return new CpuSample(current.getTimestamp(), current.getTotalTimes(), load,
                current.getMhz(), cores);
    }

    private static Map<Integer, CpuCoreSample> coreMap(CpuSample sample) {
        Map<Integer, CpuCoreSample> cores = new HashMap<>();
        if (sample != null) {
            for (CpuCoreSample core : sample.getCores()) {
                cores.put(core.getIndex(), core);
            }
        }
        return cores;
    }

    private static Long delta(CpuTimes previous, CpuTimes current) {
        if (previous == null || current == null) {
            return null;
        }
        long[] old = {previous.getUser(), previous.getNice(), previous.getSystem(),
            previous.getIdle(), previous.getIowait(), previous.getIrq(),
            previous.getSoftirq(), previous.getSteal()};
        long[] now = {current.getUser(), current.getNice(), current.getSystem(),
            current.getIdle(), current.getIowait(), current.getIrq(),
            current.getSoftirq(), current.getSteal()};
        long total = 0L;
        for (int i = 0; i < old.length; i++) {
            if (now[i] < old[i]) {
                return null;
            }
            total += now[i] - old[i];
        }
        return total;
    }

    private static Long idleDelta(CpuTimes previous, CpuTimes current) {
        if (previous == null || current == null) {
            return null;
        }
        if (current.getIdle() < previous.getIdle()
                || current.getIowait() < previous.getIowait()) {
            return null;
        }
        return (current.getIdle() - previous.getIdle())
                + (current.getIowait() - previous.getIowait());
    }

    private static List<DiskCounters> disks(MetricsSample previous,
            MetricsSample current, double seconds, List<String> warnings) {
        Map<String, DiskCounters> old = new HashMap<>();
        for (DiskCounters disk : previous.getDisks()) {
            old.put(disk.getDevice(), disk);
        }
        List<DiskCounters> result = new ArrayList<>();
        for (DiskCounters disk : current.getDisks()) {
            DiskCounters before = old.get(disk.getDevice());
            Double readRate = rate(before == null ? null : before.getReadBytes(),
                    disk.getReadBytes(), seconds, "disk " + disk.getDevice()
                    + " read bytes", warnings);
            Double writeRate = rate(before == null ? null : before.getWriteBytes(),
                    disk.getWriteBytes(), seconds, "disk " + disk.getDevice()
                    + " write bytes", warnings);
            Double readOps = rate(before == null ? null : before.getReadOperations(),
                    disk.getReadOperations(), seconds, "disk " + disk.getDevice()
                    + " read operations", warnings);
            Double writeOps = rate(before == null ? null : before.getWriteOperations(),
                    disk.getWriteOperations(), seconds, "disk " + disk.getDevice()
                    + " write operations", warnings);
            Double busy = busyPercent(before == null ? null : before.getBusyMillis(),
                    disk.getBusyMillis(), seconds, "disk " + disk.getDevice(),
                    warnings);
            result.add(new DiskCounters(disk.getDevice(), disk.getTimestamp(),
                    disk.getReadBytes(), disk.getWriteBytes(),
                    disk.getReadOperations(), disk.getWriteOperations(),
                    disk.getBusyMillis(), readRate, writeRate, readOps, writeOps,
                    busy));
        }
        return result;
    }

    private static List<NetworkCounters> network(MetricsSample previous,
            MetricsSample current, double seconds, List<String> warnings) {
        Map<String, NetworkCounters> old = new HashMap<>();
        for (NetworkCounters value : previous.getNetwork()) {
            old.put(value.getInterfaceName(), value);
        }
        List<NetworkCounters> result = new ArrayList<>();
        for (NetworkCounters value : current.getNetwork()) {
            NetworkCounters before = old.get(value.getInterfaceName());
            String label = "network " + value.getInterfaceName();
            Double rxBytes = rate(before == null ? null : before.getRxBytes(),
                    value.getRxBytes(), seconds, label + " rx bytes", warnings);
            Double txBytes = rate(before == null ? null : before.getTxBytes(),
                    value.getTxBytes(), seconds, label + " tx bytes", warnings);
            Double rxPackets = rate(before == null ? null : before.getRxPackets(),
                    value.getRxPackets(), seconds, label + " rx packets", warnings);
            Double txPackets = rate(before == null ? null : before.getTxPackets(),
                    value.getTxPackets(), seconds, label + " tx packets", warnings);
            result.add(new NetworkCounters(value.getInterfaceName(),
                    value.getTimestamp(), value.getRxBytes(), value.getTxBytes(),
                    value.getRxPackets(), value.getTxPackets(), value.getRxErrors(),
                    value.getTxErrors(), value.getRxDropped(), value.getTxDropped(),
                    rxBytes, txBytes, rxPackets, txPackets));
        }
        return result;
    }

    private static Double rate(Long previous, Long current, double seconds,
            String label, List<String> warnings) {
        if (previous == null || current == null || seconds <= 0.0) {
            return null;
        }
        if (current < previous) {
            warnings.add("Counter reset: " + label);
            return null;
        }
        return (current - previous) / seconds;
    }

    private static Double busyPercent(Long previous, Long current, double seconds,
            String label, List<String> warnings) {
        Double millisPerSecond = rate(previous, current, seconds,
                label + " busy time", warnings);
        if (millisPerSecond == null) {
            return null;
        }
        return clamp(millisPerSecond / 10.0);
    }

    private static double clamp(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 100.0) {
            return 100.0;
        }
        return value;
    }
}
