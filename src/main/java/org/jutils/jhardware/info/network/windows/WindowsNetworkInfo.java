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
package org.jutils.jhardware.info.network.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import org.jutils.jhardware.info.network.AbstractNetworkInfo;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.NetworkInterfaceInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.NetworkInfoCollector;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Network information for Windows.
 *
 * <p>Interfaces and addresses come from the JDK, which is locale-independent.
 * Traffic, packet, error and discard counters come from the WMI performance
 * counters ({@code Win32_PerfRawData_Tcpip_NetworkInterface}); they are matched
 * to the JDK interface through the WMI adapter. When no counter matches, the
 * counter fields stay {@code null} and the snapshot carries a warning instead
 * of attaching global totals to every interface.</p>
 */
public final class WindowsNetworkInfo extends AbstractNetworkInfo {

    private final boolean includeGateway;

    public WindowsNetworkInfo() {
        this(true);
    }

    /**
     * @param includeGateway whether to query adapter configurations for the
     *                       default gateway
     */
    public WindowsNetworkInfo(boolean includeGateway) {
        this.includeGateway = includeGateway;
    }

    @Override
    protected NetworkInfo parseNetworkInfo() {
        NetworkInfoCollector.Result collected = NetworkInfoCollector.collect(null);
        List<Map<String, String>> adapters = WmiSupport.list(
                WMIClass.WIN32_NETWORKADAPTER, Arrays.asList(
                        "MACAddress", "NetConnectionID", "Name", "Speed",
                        "NetConnectionStatus"));
        List<Map<String, String>> configurations = includeGateway
                ? WmiSupport.list(WMIClass.WIN32_NETWORKADAPTERCONFIGURATION,
                        Arrays.asList("MACAddress", "Name", "DefaultIPGateway"))
                : java.util.Collections.emptyList();
        List<Map<String, String>> counters = WmiSupport.list("root/cimv2",
                "Win32_PerfRawData_Tcpip_NetworkInterface", Arrays.asList(
                        "Name", "BytesReceivedPersec", "BytesSentPersec",
                        "PacketsReceivedUnicastPersec",
                        "PacketsReceivedNonUnicastPersec",
                        "PacketsSentUnicastPersec",
                        "PacketsSentNonUnicastPersec",
                        "PacketsReceivedPersec", "PacketsSentPersec",
                        "PacketsReceivedErrors", "PacketsOutboundErrors",
                        "PacketsReceivedDiscarded", "PacketsOutboundDiscarded"));
        List<NetworkInterfaceInfo> interfaces = new ArrayList<>();
        Set<Map<String, String>> claimed = Collections.newSetFromMap(
                new IdentityHashMap<Map<String, String>, Boolean>());
        boolean countersApplied = false;
        for (NetworkInterfaceInfo info : collected.interfaces()) {
            interfaces.add(enrich(info, adapters, configurations, counters, claimed));
            if (hasCounters(info)) {
                countersApplied = true;
            }
        }
        List<String> warnings = new ArrayList<>(collected.warnings());
        if (!countersApplied) {
            warnings.add("Per-interface traffic counters are not available on Windows");
        }
        return build(new NetworkInfoCollector.Result(interfaces, warnings));
    }

    private static NetworkInterfaceInfo enrich(NetworkInterfaceInfo info,
            List<Map<String, String>> adapters,
            List<Map<String, String>> configurations,
            List<Map<String, String>> counters,
            Set<Map<String, String>> claimed) {
        Map<String, String> adapter = find(adapters, info);
        if (adapter != null) {
            Long speed = HardwareInfoUtils.parseLong(adapter.get("Speed"), -1L);
            long speedMbps = speed / 1000000L;
            if (speedMbps > 0L) {
                info.setSpeedMbps(speedMbps);
            }
            info.setState(connectionState(adapter.get("NetConnectionStatus")));
        }
        Map<String, String> configuration = find(configurations, info);
        if (configuration != null) {
            info.setGateway(firstValue(configuration.get("DefaultIPGateway")));
        }
        applyCounters(info, adapter, counters, claimed);
        return info;
    }

    private static boolean hasCounters(NetworkInterfaceInfo info) {
        return info.getReceivedBytes() != null
                || info.getTransmittedBytes() != null
                || info.getReceivedPackets() != null
                || info.getTransmittedPackets() != null
                || info.getRxErrors() != null || info.getTxErrors() != null
                || info.getRxDropped() != null || info.getTxDropped() != null;
    }

    /**
     * Applies cumulative raw performance counters to an interface.
     *
     * @param info interface to enrich
     * @param adapter matching {@code Win32_NetworkAdapter} row, or {@code null}
     * @param counters {@code Win32_PerfRawData_Tcpip_NetworkInterface} rows
     * @return {@code true} when at least one counter was applied
     */
    static boolean applyCounters(NetworkInterfaceInfo info,
            Map<String, String> adapter, List<Map<String, String>> counters) {
        return applyCounters(info, adapter, counters, Collections.newSetFromMap(
                new IdentityHashMap<Map<String, String>, Boolean>()));
    }

    static boolean applyCounters(NetworkInterfaceInfo info,
            Map<String, String> adapter, List<Map<String, String>> counters,
            Set<Map<String, String>> claimed) {
        Map<String, String> counter = findCounter(info, adapter, counters, claimed);
        if (counter != null && claimed != null) {
            claimed.add(counter);
        }
        if (counter == null) {
            return false;
        }
        boolean applied = false;
        Long receivedBytes = firstNonNegative(counter,
                "BytesReceivedPersec", "BytesReceivedPerSec", "BytesReceived");
        if (receivedBytes != null) {
            info.setReceivedBytes(String.valueOf(receivedBytes));
            applied = true;
        }
        Long transmittedBytes = firstNonNegative(counter,
                "BytesSentPersec", "BytesSentPerSec", "BytesSent");
        if (transmittedBytes != null) {
            info.setTransmittedBytes(String.valueOf(transmittedBytes));
            applied = true;
        }
        Long receivedPackets = sumCounters(counter,
                new String[] {"PacketsReceivedUnicastPersec",
                    "PacketsReceivedUnicastPerSec"},
                new String[] {"PacketsReceivedNonUnicastPersec",
                    "PacketsReceivedNonUnicastPerSec"},
                new String[] {"PacketsReceivedPersec", "PacketsReceivedPerSec",
                    "PacketsReceived"});
        if (receivedPackets != null) {
            info.setReceivedPackets(String.valueOf(receivedPackets));
            applied = true;
        }
        Long transmittedPackets = sumCounters(counter,
                new String[] {"PacketsSentUnicastPersec",
                    "PacketsSentUnicastPerSec"},
                new String[] {"PacketsSentNonUnicastPersec",
                    "PacketsSentNonUnicastPerSec"},
                new String[] {"PacketsSentPersec", "PacketsSentPerSec",
                    "PacketsSent"});
        if (transmittedPackets != null) {
            info.setTransmittedPackets(String.valueOf(transmittedPackets));
            applied = true;
        }
        Long rxErrors = firstNonNegative(counter,
                "PacketsReceivedErrors", "PacketsReceivedError");
        if (rxErrors != null) {
            info.setRxErrors(rxErrors);
            applied = true;
        }
        Long txErrors = firstNonNegative(counter,
                "PacketsOutboundErrors", "PacketsSentErrors");
        if (txErrors != null) {
            info.setTxErrors(txErrors);
            applied = true;
        }
        Long rxDropped = firstNonNegative(counter,
                "PacketsReceivedDiscarded", "PacketsReceivedDropped");
        if (rxDropped != null) {
            info.setRxDropped(rxDropped);
            applied = true;
        }
        Long txDropped = firstNonNegative(counter,
                "PacketsOutboundDiscarded", "PacketsSentDiscarded",
                "PacketsOutboundDropped");
        if (txDropped != null) {
            info.setTxDropped(txDropped);
            applied = true;
        }
        if (info.getSpeedMbps() == null) {
            Long bandwidth = firstNonNegative(counter,
                    "CurrentBandwidth", "CurrentBandWidth");
            long bandwidthMbps = bandwidth == null ? 0L : bandwidth / 1000000L;
            if (bandwidthMbps > 0L) {
                info.setSpeedMbps(bandwidthMbps);
            }
        }
        return applied;
    }

    static Map<String, String> findCounter(NetworkInterfaceInfo info,
            Map<String, String> adapter, List<Map<String, String>> counters) {
        return findCounter(info, adapter, counters, Collections.newSetFromMap(
                new IdentityHashMap<Map<String, String>, Boolean>()));
    }

    static Map<String, String> findCounter(NetworkInterfaceInfo info,
            Map<String, String> adapter, List<Map<String, String>> counters,
            Set<Map<String, String>> claimed) {
        if (counters == null || counters.isEmpty()) {
            return null;
        }
        List<String> wanted = new ArrayList<>();
        wanted.add(info.getName());
        if (adapter != null) {
            wanted.add(adapter.get("NetConnectionID"));
            wanted.add(adapter.get("Name"));
            wanted.add(adapter.get("Caption"));
            wanted.add(adapter.get("Description"));
        }
        for (String candidate : wanted) {
            List<Map<String, String>> matches = findByCounterName(
                    counters, candidate, claimed);
            if (matches.size() == 1) {
                return matches.get(0);
            }
            if (matches.size() > 1) {
                // Ambiguous: never attribute another interface's counters.
                return null;
            }
        }
        return null;
    }

    private static List<Map<String, String>> findByCounterName(
            List<Map<String, String>> counters, String candidate,
            Set<Map<String, String>> claimed) {
        List<Map<String, String>> matches = new ArrayList<>();
        if (candidate == null || candidate.trim().isEmpty()) {
            return matches;
        }
        String normalized = normalize(candidate);
        for (Map<String, String> counter : counters) {
            if (claimed != null && claimed.contains(counter)) {
                continue;
            }
            String name = counter.get("Name");
            if (name != null && normalized.equals(normalize(name))) {
                matches.add(counter);
            }
        }
        return matches;
    }

    private static String normalize(String value) {
        return value == null ? ""
                : value.trim().toLowerCase(java.util.Locale.ROOT)
                        .replace("[", "").replace("]", "")
                        .replaceAll("\\s+", " ");
    }

    private static Long firstNonNegative(Map<String, String> values,
            String... keys) {
        for (String key : keys) {
            Long value = nonNegative(values.get(key));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Long sumCounters(Map<String, String> values,
            String[] unicastKeys, String[] nonUnicastKeys, String[] totalKeys) {
        Long total = firstNonNegative(values, totalKeys);
        if (total != null) {
            return total;
        }
        Long unicast = firstNonNegative(values, unicastKeys);
        Long nonUnicast = firstNonNegative(values, nonUnicastKeys);
        if (unicast != null || nonUnicast != null) {
            return (unicast == null ? 0L : unicast)
                    + (nonUnicast == null ? 0L : nonUnicast);
        }
        return null;
    }

    private static Long nonNegative(String raw) {
        long value = HardwareInfoUtils.parseLong(raw, -1L);
        return value < 0L ? null : value;
    }

    private static Map<String, String> find(List<Map<String, String>> values,
            NetworkInterfaceInfo info) {
        if (values == null) {
            return null;
        }
        for (Map<String, String> value : values) {
            String mac = value.get("MACAddress");
            if (mac != null && info.getMacAddress() != null
                    && mac.replace(':', '-').equalsIgnoreCase(
                            info.getMacAddress().replace(':', '-'))) {
                return value;
            }
        }
        for (Map<String, String> value : values) {
            if (info.getName() != null && (info.getName().equals(value.get("NetConnectionID"))
                    || info.getName().equals(value.get("Name")))) {
                return value;
            }
        }
        return null;
    }

    private static String connectionState(String raw) {
        int status = HardwareInfoUtils.parseInt(raw, -1);
        switch (status) {
            case 2:
                return "up";
            case 0:
            case 1:
            case 7:
                return "down";
            default:
                return status < 0 ? null : "unknown";
        }
    }

    private static String firstValue(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String value = raw.trim().replace("[", "").replace("]", "");
        int comma = value.indexOf(',');
        return comma < 0 ? value.trim() : value.substring(0, comma).trim();
    }
    @Override
    @Deprecated
    protected java.util.Map<String, String> parseInfo() {
        return NetworkInfoCollector.toMap(parseNetworkInfo().getNetworkInterfaces());
    }

}
