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
package org.jutils.jhardware.info.os.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.Map;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.os.AbstractOSInfo;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import org.jutils.jhardware.util.WmiDateUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * Operating-system information from WMI ({@code Win32_OperatingSystem}).
 */
public final class WindowsOSInfo extends AbstractOSInfo {

    @Override
    protected ParsedData parseInfoData() {
        Map<String, String> wmi = WmiSupport.object(WMIClass.WIN32_OPERATINGSYSTEM);
        ParsedData data = parseWmi(wmi);
        if (data.isEmpty()) {
            data.warn("WMI class Win32_OperatingSystem returned no data");
        }
        return data;
    }

    /**
     * @param wmi raw WMI properties
     * @return parsed data
     */
    static ParsedData parseWmi(Map<String, String> wmi) {
        ParsedData data = ParsedData.empty();
        if (wmi == null || wmi.isEmpty()) {
            return data;
        }
        data.putAll(wmi);
        data.put("Name", wmi.get("Caption"));
        data.put("Manufacturer", wmi.get("Manufacturer"));
        data.put("Version", wmi.get("Version"));
        data.put("LastBootTime", WmiDateUtils.toIsoDateTime(wmi.get("LastBootUpTime")));
        data.put("BuildNumber", wmi.get("BuildNumber"));
        data.put("Architecture", wmi.get("OSArchitecture"));
        data.put("InstallDate", WmiDateUtils.toIsoDateTime(wmi.get("InstallDate")));
        data.put("Hostname", wmi.get("CSName"));
        data.put("Locale", wmi.get("Locale"));
        Long uptime = uptime(data.get("LastBootTime"));
        if (uptime != null) {
            data.put("UptimeSeconds", String.valueOf(uptime));
        }
        if (data.get("Name") == null) {
            data.warn("The operating-system caption was not reported by WMI");
        }
        return data;
    }
    private static Long uptime(String lastBoot) {
        if (lastBoot == null) {
            return null;
        }
        try {
            Instant boot = OffsetDateTime.parse(lastBoot).toInstant();
            long seconds = Duration.between(boot, Instant.now()).getSeconds();
            return seconds < 0L ? null : seconds;
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    @Override
    @Deprecated
    protected java.util.Map<String, String> parseInfo() {
        return parseInfoData().values();
    }

}
