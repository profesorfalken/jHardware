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
package org.jutils.jhardware.info.battery.unix;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.battery.AbstractBatteryInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Battery information from Linux {@code /sys/class/power_supply}.
 */
public final class UnixBatteryInfo extends AbstractBatteryInfo {

    private static final Path DEFAULT_POWER_SUPPLY
            = Paths.get("/sys/class/power_supply");

    private final Path powerSupplyRoot;

    public UnixBatteryInfo() {
        this(DEFAULT_POWER_SUPPLY);
    }

    UnixBatteryInfo(Path powerSupplyRoot) {
        this.powerSupplyRoot = powerSupplyRoot == null
                ? DEFAULT_POWER_SUPPLY : powerSupplyRoot;
    }

    @Override
    protected ParsedData parseInfoData() {
        return parsePowerSupply(powerSupplyRoot);
    }

    /**
     * @param root sysfs power-supply directory
     * @return parsed battery data
     */
    static ParsedData parsePowerSupply(Path root) {
        ParsedData data = ParsedData.empty();
        if (root == null || !Files.isDirectory(root)) {
            return data.warn("The power-supply sysfs directory is not available");
        }
        List<Path> batteries;
        try (Stream<Path> paths = Files.list(root)) {
            batteries = paths.filter(Files::isDirectory)
                    .filter(path -> HardwareInfoUtils.fileName(path)
                            .toUpperCase(java.util.Locale.ROOT).startsWith("BAT"))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException | SecurityException ex) {
            return data.warn("Could not list power supplies: " + ex.getMessage());
        }
        if (batteries.isEmpty()) {
            return data.put("present", "false")
                    .warn("No battery was found in /sys/class/power_supply");
        }

        Path battery = batteries.get(0);
        data.put("present", "true");
        put(data, "status", read(battery, "status"));
        put(data, "charge_percent", read(battery, "capacity"));
        put(data, "cycle_count", read(battery, "cycle_count"));

        Double voltage = microToUnit(read(battery, "voltage_now"), 1000000.0);
        if (voltage != null) {
            data.put("voltage_volts", String.valueOf(voltage));
        }
        Double power = microToUnit(read(battery, "power_now"), 1000000.0);
        if (power == null) {
            Double current = microToUnit(read(battery, "current_now"), 1000000.0);
            if (current != null && voltage != null) {
                power = current * voltage;
            }
        }
        if (power != null) {
            data.put("power_draw_watts", String.valueOf(power));
        }

        Double designWh = energyWh(read(battery, "energy_full_design"),
                read(battery, "charge_full_design"), voltage);
        Double fullWh = energyWh(read(battery, "energy_full"),
                read(battery, "charge_full"), voltage);
        if (designWh != null) {
            data.put("design_capacity_wh", String.valueOf(designWh));
        }
        if (fullWh != null) {
            data.put("full_charge_capacity_wh", String.valueOf(fullWh));
        }
        if (designWh != null && fullWh != null && designWh > 0.0) {
            data.put("health_percent", String.valueOf(
                    Math.round(100.0 * fullWh / designWh)));
        }

        Long timeRemaining = null;
        if ("Discharging".equalsIgnoreCase(data.get("status"))) {
            timeRemaining = longOrNull(read(battery, "time_to_empty_now"));
            if (timeRemaining == null) {
                timeRemaining = timeRemaining(battery, power);
            }
        }
        if (timeRemaining != null && timeRemaining > 0L) {
            data.put("time_remaining_seconds", String.valueOf(timeRemaining));
        }
        if (data.get("status") == null) {
            data.warn("Battery status was not reported by sysfs");
        }
        return data;
    }

    private static String read(Path battery, String name) {
        return HardwareInfoUtils.readValue(battery.resolve(name)).orElse(null);
    }

    private static Double microToUnit(String raw, double divisor) {
        Long value = signedLongOrNull(raw);
        return value == null || value == 0L
                ? null : Math.abs(value) / divisor;
    }

    private static Long timeRemaining(Path battery, Double power) {
        Long energyNow = longOrNull(read(battery, "energy_now"));
        if (energyNow != null && energyNow > 0L && power != null && power > 0.0) {
            return Math.round(energyNow / 1000000.0 / power * 3600.0);
        }
        Long chargeNow = longOrNull(read(battery, "charge_now"));
        Long current = signedLongOrNull(read(battery, "current_now"));
        if (chargeNow != null && chargeNow > 0L
                && current != null && current != 0L) {
            return Math.round(chargeNow / (double) Math.abs(current) * 3600.0);
        }
        return null;
    }

    private static Double energyWh(String energyMicroWh, String chargeMicroAh,
            Double voltage) {
        Long energy = longOrNull(energyMicroWh);
        if (energy != null && energy > 0L) {
            return energy / 1000000.0;
        }
        Long charge = longOrNull(chargeMicroAh);
        if (charge != null && charge > 0L && voltage != null) {
            return charge * voltage / 1000000.0;
        }
        return null;
    }

    private static Long longOrNull(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }

    private static Long signedLongOrNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static void put(ParsedData data, String key, String value) {
        if (value != null) {
            data.put(key, value);
        }
    }
}
