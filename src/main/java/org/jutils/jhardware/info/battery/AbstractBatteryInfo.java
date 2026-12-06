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
package org.jutils.jhardware.info.battery;

import org.jutils.jhardware.info.HardwareInfo;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.model.BatteryInfo;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Base class for battery providers.
 */
public abstract class AbstractBatteryInfo implements HardwareInfo {

    @Override
    public BatteryInfo getInfo() {
        return build(parseInfoData());
    }

    /**
     * @return parsed battery data
     */
    protected abstract ParsedData parseInfoData();

    protected BatteryInfo build(ParsedData data) {
        ParsedData safe = data == null ? ParsedData.empty() : data;
        BatteryInfo info = new BatteryInfo();
        info.setFullInfo(safe.values());
        info.setWarnings(safe.warnings());
        info.setPresent(HardwareInfoUtils.parseBoolean(safe.get("present")));
        info.setStatus(safe.get("status"));
        info.setChargePercent(intOrNull(safe.get("charge_percent")));
        info.setDesignCapacityWh(HardwareInfoUtils.parseDouble(
                safe.get("design_capacity_wh")));
        info.setFullChargeCapacityWh(HardwareInfoUtils.parseDouble(
                safe.get("full_charge_capacity_wh")));
        info.setCycleCount(intOrNull(safe.get("cycle_count")));
        info.setVoltageVolts(HardwareInfoUtils.parseDouble(
                safe.get("voltage_volts")));
        info.setPowerDrawWatts(HardwareInfoUtils.parseDouble(
                safe.get("power_draw_watts")));
        info.setHealthPercent(intOrNull(safe.get("health_percent")));
        info.setTimeRemainingSeconds(longOrNull(safe.get("time_remaining_seconds")));
        return info;
    }

    private static Integer intOrNull(String value) {
        int parsed = HardwareInfoUtils.parseInt(value, -1);
        return parsed < 0 ? null : parsed;
    }

    private static Long longOrNull(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }
}
