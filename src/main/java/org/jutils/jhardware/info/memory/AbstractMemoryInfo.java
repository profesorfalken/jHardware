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
package org.jutils.jhardware.info.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jutils.jhardware.info.HardwareInfo;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.model.MemoryInfo;
import org.jutils.jhardware.model.MemoryModule;
import org.jutils.jhardware.util.HardwareInfoUtils;

/**
 * Base class for memory providers.
 */
public abstract class AbstractMemoryInfo implements HardwareInfo {

    @Override
    public MemoryInfo getInfo() {
        return build(parseInfoData());
    }

    /**
     * Legacy parsing hook.
     *
     * @return raw memory values
     * @deprecated override {@link #parseInfoData()} instead
     */
    @Deprecated
    protected abstract Map<String, String> parseInfo();

    /**
     * New parsing hook. The default implementation adapts the legacy
     * {@link #parseInfo()} method.
     *
     * @return parsed data
     */
    protected ParsedData parseInfoData() {
        return ParsedData.empty().putAll(parseInfo());
    }

    /**
     * Legacy model builder.
     *
     * @param dataMap raw values
     * @return the model
     * @deprecated use {@link #build(ParsedData)}
     */
    @Deprecated
    protected MemoryInfo buildFromDataMap(Map<String, String> dataMap) {
        ParsedData safe = ParsedData.empty().putAll(dataMap);
        MemoryInfo info = new MemoryInfo();
        info.setFullInfo(safe.values());
        info.setTotalMemory(safe.get("MemTotal"));
        info.setFreeMemory(safe.get("MemFree"));
        info.setAvailableMemory(safe.get("MemAvailable"));
        info.setTotalMemoryBytes(bytes(safe.get("MemTotalBytes")));
        info.setFreeMemoryBytes(bytes(safe.get("MemFreeBytes")));
        info.setAvailableMemoryBytes(bytes(safe.get("MemAvailableBytes")));
        info.setSwapTotalBytes(bytes(safe.get("SwapTotalBytes")));
        info.setSwapFreeBytes(bytes(safe.get("SwapFreeBytes")));
        info.setBuffersBytes(bytes(safe.get("BuffersBytes")));
        info.setCachedBytes(bytes(safe.get("CachedBytes")));
        info.setModules(modules(safe));
        return info;
    }

    protected MemoryInfo build(ParsedData data) {
        ParsedData safe = data == null ? ParsedData.empty() : data;
        MemoryInfo info = buildFromDataMap(safe.values());
        info.setFullInfo(safe.values());
        info.setWarnings(safe.warnings());
        return info;
    }

    private static List<MemoryModule> modules(ParsedData data) {
        int count = data.getInt("module_count", 0);
        List<MemoryModule> modules = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            MemoryModule module = new MemoryModule();
            module.setSlot(data.get("module_" + i + "_slot"));
            module.setSizeBytes(bytes(data.get("module_" + i + "_size_bytes")));
            int speed = HardwareInfoUtils.parseInt(
                    data.get("module_" + i + "_speed_mhz"), -1);
            module.setSpeedMhz(speed < 0 ? null : speed);
            module.setType(data.get("module_" + i + "_type"));
            module.setManufacturer(data.get("module_" + i + "_manufacturer"));
            module.setPartNumber(data.get("module_" + i + "_part_number"));
            modules.add(module);
        }
        return modules;
    }

    private static Long bytes(String value) {
        long parsed = HardwareInfoUtils.parseLong(value, -1L);
        return parsed < 0L ? null : parsed;
    }
}
