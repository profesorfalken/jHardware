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
package org.jutils.jhardware.info.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.jutils.jhardware.model.NetworkInfo;
import org.jutils.jhardware.model.NetworkInterfaceInfo;
import org.jutils.jhardware.util.NetworkInfoCollector;

class NetworkInfoBuildTest {

    @Test
    void buildsExtendedNetworkFields() {
        NetworkInterfaceInfo nic = new NetworkInterfaceInfo();
        nic.setName("eth0");
        nic.setSpeedMbps(1000L);
        nic.setMtu(1500);
        nic.setState("up");
        nic.setGateway("192.0.2.1");
        nic.setRxErrors(1L);
        nic.setTxErrors(2L);
        nic.setRxDropped(3L);
        nic.setTxDropped(4L);
        Map<String, String> values = NetworkInfoCollector.toMap(Arrays.asList(nic));

        NetworkInfo info = new TestNetworkInfo(values).getInfo();
        NetworkInterfaceInfo built = info.getNetworkInterfaces().get(0);

        assertEquals(1000L, built.getSpeedMbps());
        assertEquals(1500, built.getMtu());
        assertEquals("up", built.getState());
        assertEquals("192.0.2.1", built.getGateway());
        assertEquals(1L, built.getRxErrors());
        assertEquals(2L, built.getTxErrors());
        assertEquals(3L, built.getRxDropped());
        assertEquals(4L, built.getTxDropped());
    }

    private static final class TestNetworkInfo extends AbstractNetworkInfo {

        private final Map<String, String> values;

        TestNetworkInfo(Map<String, String> values) {
            this.values = values;
        }

        @Override
        protected Map<String, String> parseInfo() {
            return values;
        }
    }
}
