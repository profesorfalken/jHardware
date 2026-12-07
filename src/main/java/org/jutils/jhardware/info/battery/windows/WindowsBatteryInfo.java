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
package org.jutils.jhardware.info.battery.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.Map;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.battery.AbstractBatteryInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Battery information from Windows WMI.
 */
public final class WindowsBatteryInfo extends AbstractBatteryInfo {

    @Override
    protected ParsedData parseInfoData() {
        Map<String, String> battery = WmiSupport.object(WMIClass.WIN32_BATTERY);
        Map<String, String> full = WmiSupport.object(
                "root/wmi", "BatteryFullChargedCapacity");
        Map<String, String> cycles = WmiSupport.object(
                "root/wmi", "BatteryCycleCount");
        ParsedData data = parseWmi(battery, full, cycles);
        if (battery.isEmpty()) {
            Map<String, String> computer = WmiSupport.object(
                    WMIClass.WIN32_COMPUTERSYSTEM);
            String systemType = computer.get("PCSystemType");
            if ("2".equals(systemType)) {
                data.warn("Win32_Battery returned no data on a mobile system; "
                        + "the battery state is unknown");
            } else if ("1".equals(systemType) || "3".equals(systemType)) {
                data.put("present", "false");
                data.warn("No battery was reported by WMI");
            } else {
                data.warn("The battery state could not be determined from WMI");
            }
        }
        return data;
    }

    /**
     * @param battery {@code Win32_Battery}
     * @param full    {@code BatteryFullChargedCapacity}
     * @param cycles  {@code BatteryCycleCount}
     * @return parsed data
     */
    static ParsedData parseWmi(Map<String, String> battery,
            Map<String, String> full, Map<String, String> cycles) {
        ParsedData data = ParsedData.empty();
        if (battery == null || battery.isEmpty()) {
            return data;
        }
        data.put("present", "true");
        data.put("status", status(battery.get("BatteryStatus")));
        put(data, "charge_percent", battery.get("EstimatedChargeRemaining"));
        put(data, "cycle_count", cycles == null ? null : cycles.get("CycleCount"));

        Long designMwh = positiveOrNull(battery.get("DesignCapacity"));
        Long fullMwh = positiveOrNull(full == null ? null
                : full.get("FullChargedCapacity"));
        if (fullMwh == null) {
            fullMwh = positiveOrNull(battery.get("FullChargeCapacity"));
        }
        if (designMwh != null) {
            data.put("design_capacity_wh", String.valueOf(designMwh / 1000.0));
        }
        if (fullMwh != null) {
            data.put("full_charge_capacity_wh", String.valueOf(fullMwh / 1000.0));
        }
        if (designMwh != null && fullMwh != null && designMwh > 0L) {
            data.put("health_percent", String.valueOf(
                    Math.round(100.0 * fullMwh / designMwh)));
        }

        Long voltageMv = positiveOrNull(battery.get("Voltage"));
        if (voltageMv != null) {
            data.put("voltage_volts", String.valueOf(voltageMv / 1000.0));
        }
        Long estimatedMinutes = longOrNull(battery.get("EstimatedRunTime"));
        if (estimatedMinutes != null && estimatedMinutes > 0L
                && estimatedMinutes < 1000000L) {
            data.put("time_remaining_seconds",
                    String.valueOf(estimatedMinutes * 60L));
        }
        return data;
    }

    private static String status(String raw) {
        int code = HardwareInfoUtils.parseInt(raw, -1);
        switch (code) {
            case 1:
                return "Discharging";
            case 2:
                return "AC";
            case 3:
                return "Fully Charged";
            case 4:
                return "Low";
            case 5:
                return "Critical";
            case 6:
                return "Charging";
            case 7:
                return "Charging (High)";
            case 8:
                return "Charging (Low)";
            case 9:
                return "Charging (Critical)";
            case 11:
                return "Partially Charged";
            default:
                return raw == null ? null : "Unknown";
        }
    }

    private static Long longOrNull(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }

    private static Long positiveOrNull(String value) {
        Long parsed = longOrNull(value);
        return parsed == null || parsed <= 0L ? null : parsed;
    }

    private static void put(ParsedData data, String key, String value) {
        if (value != null) {
            data.put(key, value);
        }
    }
}
