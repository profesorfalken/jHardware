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
package org.jutils.jhardware.model;

/**
 * BIOS/UEFI information.
 */
public class BiosInfo extends AbstractComponentInfo {

    private static final long serialVersionUID = 1L;

    private String date;
    private String manufacturer;
    private String version;
    private String smbiosVersion;
    private String firmwareType;
    private Boolean secureBoot;

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * @return SMBIOS version, for example {@code 3.5}
     */
    public String getSmbiosVersion() {
        return smbiosVersion;
    }

    public void setSmbiosVersion(String smbiosVersion) {
        this.smbiosVersion = smbiosVersion;
    }

    /**
     * @return {@code UEFI}, {@code BIOS} or {@code null} when unknown
     */
    public String getFirmwareType() {
        return firmwareType;
    }

    public void setFirmwareType(String firmwareType) {
        this.firmwareType = firmwareType;
    }

    /**
     * @return Secure Boot state, or {@code null} when unknown
     */
    public Boolean getSecureBoot() {
        return secureBoot;
    }

    public void setSecureBoot(Boolean secureBoot) {
        this.secureBoot = secureBoot;
    }
}
