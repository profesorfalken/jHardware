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
package org.jutils.jhardware.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.model.NetworkInterfaceInfo;

class NetworkInfoCollectorTest {

    @Test
    void classifiesVirtualInterfacePrefixes() {
        assertEquals("virtual", NetworkInfoCollector.virtualType("veth123"));
        assertEquals("virtual", NetworkInfoCollector.virtualType("docker0"));
        assertEquals("virtual", NetworkInfoCollector.virtualType("br-abc"));
        assertEquals(null, NetworkInfoCollector.virtualType("eth0"));
    }

    @Test
    void mapsExtendedInterfaceFields() {
        NetworkInterfaceInfo nic = new NetworkInterfaceInfo();
        nic.setName("eth0");
        nic.setSpeedMbps(1000L);
        nic.setMtu(1500);
        nic.setState("up");
        nic.setGateway("192.0.2.1");
        nic.setRxErrors(2L);
        nic.setTxErrors(3L);
        nic.setRxDropped(4L);
        nic.setTxDropped(5L);

        Map<String, String> values = NetworkInfoCollector.toMap(Arrays.asList(nic));

        assertEquals("1000", values.get("speed_mbps_1"));
        assertEquals("1500", values.get("mtu_1"));
        assertEquals("up", values.get("state_1"));
        assertEquals("192.0.2.1", values.get("gateway_1"));
        assertEquals("2", values.get("rx_errors_1"));
        assertEquals("3", values.get("tx_errors_1"));
        assertEquals("4", values.get("rx_dropped_1"));
        assertEquals("5", values.get("tx_dropped_1"));
    }
}
