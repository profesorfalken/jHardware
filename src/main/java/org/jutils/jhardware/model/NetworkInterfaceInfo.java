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
 * A single network interface.
 */
public class NetworkInterfaceInfo implements ComponentInfo {

    private static final long serialVersionUID = 1L;

    private String name;
    private String type;
    private String ipv4;
    private String ipv6;
    private String macAddress;
    private String receivedPackets;
    private String transmittedPackets;
    private String receivedBytes;
    private String transmittedBytes;
    private Long speedMbps;
    private Integer mtu;
    private String state;
    private String gateway;
    private Long rxErrors;
    private Long txErrors;
    private Long rxDropped;
    private Long txDropped;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * @return a coarse type: {@code loopback}, {@code wireless},
     *         {@code bridge}, {@code point-to-point}, {@code virtual} or
     *         {@code ethernet}
     */
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getIpv4() {
        return ipv4;
    }

    public void setIpv4(String ipv4) {
        this.ipv4 = ipv4;
    }

    public String getIpv6() {
        return ipv6;
    }

    public void setIpv6(String ipv6) {
        this.ipv6 = ipv6;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public String getReceivedPackets() {
        return receivedPackets;
    }

    public void setReceivedPackets(String receivedPackets) {
        this.receivedPackets = receivedPackets;
    }

    public String getTransmittedPackets() {
        return transmittedPackets;
    }

    public void setTransmittedPackets(String transmittedPackets) {
        this.transmittedPackets = transmittedPackets;
    }

    public String getReceivedBytes() {
        return receivedBytes;
    }

    public void setReceivedBytes(String receivedBytes) {
        this.receivedBytes = receivedBytes;
    }

    public String getTransmittedBytes() {
        return transmittedBytes;
    }

    public void setTransmittedBytes(String transmittedBytes) {
        this.transmittedBytes = transmittedBytes;
    }

    /**
     * @return link speed in Mbps, or {@code null} when unknown
     */
    public Long getSpeedMbps() {
        return speedMbps;
    }

    public void setSpeedMbps(Long speedMbps) {
        this.speedMbps = speedMbps;
    }

    public Integer getMtu() {
        return mtu;
    }

    public void setMtu(Integer mtu) {
        this.mtu = mtu;
    }

    /**
     * @return operational state such as {@code up}, {@code down} or
     *         {@code unknown}
     */
    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public Long getRxErrors() {
        return rxErrors;
    }

    public void setRxErrors(Long rxErrors) {
        this.rxErrors = rxErrors;
    }

    public Long getTxErrors() {
        return txErrors;
    }

    public void setTxErrors(Long txErrors) {
        this.txErrors = txErrors;
    }

    public Long getRxDropped() {
        return rxDropped;
    }

    public void setRxDropped(Long rxDropped) {
        this.rxDropped = rxDropped;
    }

    public Long getTxDropped() {
        return txDropped;
    }

    public void setTxDropped(Long txDropped) {
        this.txDropped = txDropped;
    }
}
