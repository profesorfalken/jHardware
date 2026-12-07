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
package org.jutils.jhardware.info.bios.windows;

import com.profesorfalken.wmi4java.WMIClass;
import java.util.Map;
import org.jutils.jhardware.info.ParsedData;
import org.jutils.jhardware.info.bios.AbstractBiosInfo;
import org.jutils.jhardware.util.CommandResult;
import org.jutils.jhardware.util.CommandRunner;
import org.jutils.jhardware.util.HardwareInfoUtils;
import org.jutils.jhardware.util.SystemCommandRunner;
import org.jutils.jhardware.util.WmiDateUtils;
import org.jutils.jhardware.util.WmiSupport;

/**
 * BIOS information from WMI ({@code Win32_BIOS}).
 */
public final class WindowsBiosInfo extends AbstractBiosInfo {

    private final CommandRunner runner;

    public WindowsBiosInfo() {
        this(SystemCommandRunner.defaultRunner());
    }

    public WindowsBiosInfo(CommandRunner runner) {
        this.runner = runner == null ? SystemCommandRunner.defaultRunner() : runner;
    }

    @Override
    protected ParsedData parseInfoData() {
        Map<String, String> wmi = WmiSupport.object(WMIClass.WIN32_BIOS);
        if (wmi.isEmpty()) {
            wmi = WmiSupport.object(WMIClass.CIM_BIOSELEMENT);
        }
        ParsedData data = parseWmi(wmi);
        firmware(data);
        if (data.isEmpty()) {
            data.warn("WMI BIOS classes returned no data");
        }
        return data;
    }

    private void firmware(ParsedData data) {
        CommandResult type = runner.run("powershell", "-NoProfile", "-Command",
                "(Get-ComputerInfo -Property BiosFirmwareType).BiosFirmwareType");
        if (!type.isSuccess() || type.stdout().trim().isEmpty()) {
            type = runner.run("powershell", "-NoProfile", "-Command",
                    "(Get-FirmwareType).ToString()");
        }
        if (type.isSuccess()) {
            String value = type.stdout().trim();
            if (!value.isEmpty()) {
                data.put("FirmwareType", value.toUpperCase(java.util.Locale.ROOT));
            }
        }
        CommandResult secure = runner.run("powershell", "-NoProfile", "-Command",
                "try { (Confirm-SecureBootUEFI).ToString() } catch { 'Unknown' }");
        if (secure.isSuccess()) {
            Boolean value = HardwareInfoUtils.parseBoolean(secure.stdout().trim());
            if (value != null) {
                data.put("SecureBoot", String.valueOf(value));
            }
        }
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
        data.put("Vendor", HardwareInfoUtils.firstNonBlank(
                wmi.get("Manufacturer"), wmi.get("Vendor")));
        data.put("Version", HardwareInfoUtils.firstNonBlank(
                wmi.get("SMBIOSBIOSVersion"), wmi.get("Version")));
        String major = wmi.get("SMBIOSMajorVersion");
        String minor = wmi.get("SMBIOSMinorVersion");
        if (major != null && minor != null) {
            data.put("SMBIOSVersion", major + "." + minor);
        }
        String releaseDate = HardwareInfoUtils.firstNonBlank(
                wmi.get("ReleaseDate"), wmi.get("InstallDate"));
        if (releaseDate != null) {
            data.put("Release Date", WmiDateUtils.toIsoDate(releaseDate));
        }
        if (data.get("Vendor") == null) {
            data.warn("The BIOS vendor was not reported by WMI");
        }
        return data;
    }
    @Override
    @Deprecated
    protected java.util.Map<String, String> parseInfo() {
        return parseInfoData().values();
    }

}
