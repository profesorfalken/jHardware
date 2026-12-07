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
import java.util.List;
import java.util.Map;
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
 * Per-interface traffic counters are not exposed by the JDK; the snapshot
 * includes a warning instead of attaching global {@code netstat} totals to
 * every interface (the old behavior was misleading).</p>
 */
public final class WindowsNetworkInfo extends AbstractNetworkInfo {

    @Override
    protected NetworkInfo parseNetworkInfo() {
        NetworkInfoCollector.Result collected = NetworkInfoCollector.collect(null);
        List<Map<String, String>> adapters = WmiSupport.list(
                WMIClass.WIN32_NETWORKADAPTER);
        List<Map<String, String>> configurations = WmiSupport.list(
                WMIClass.WIN32_NETWORKADAPTERCONFIGURATION);
        List<NetworkInterfaceInfo> interfaces = new ArrayList<>();
        for (NetworkInterfaceInfo info : collected.interfaces()) {
            interfaces.add(enrich(info, adapters, configurations));
        }
        List<String> warnings = new ArrayList<>(collected.warnings());
        warnings.add("Per-interface traffic counters are not available on Windows");
        return build(new NetworkInfoCollector.Result(interfaces, warnings));
    }

    private static NetworkInterfaceInfo enrich(NetworkInterfaceInfo info,
            List<Map<String, String>> adapters,
            List<Map<String, String>> configurations) {
        Map<String, String> adapter = find(adapters, info);
        if (adapter != null) {
            Long speed = HardwareInfoUtils.parseLong(adapter.get("Speed"), -1L);
            if (speed >= 0L) {
                info.setSpeedMbps(speed / 1000000L);
            }
            info.setState(connectionState(adapter.get("NetConnectionStatus")));
        }
        Map<String, String> configuration = find(configurations, info);
        if (configuration != null) {
            info.setGateway(firstValue(configuration.get("DefaultIPGateway")));
        }
        return info;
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
