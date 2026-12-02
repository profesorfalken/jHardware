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
package org.jutils.jhardware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class CachePolicyTest {

    @Test
    void disabledPolicyDoesNotCache() {
        assertFalse(CachePolicy.disabled().isEnabled());
        assertEquals(Duration.ZERO, CachePolicy.disabled().getTtl());
    }

    @Test
    void ttlPolicyEnablesCaching() {
        CachePolicy policy = CachePolicy.ttl(Duration.ofSeconds(30));

        assertTrue(policy.isEnabled());
        assertEquals(Duration.ofSeconds(30), policy.getTtl());
    }

    @Test
    void ttlMustFitInNanoseconds() {
        assertThrows(IllegalArgumentException.class,
                () -> CachePolicy.ttl(Duration.ofSeconds(Long.MAX_VALUE)));
    }

    @Test
    void ttlMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> CachePolicy.ttl(Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> CachePolicy.ttl(Duration.ofSeconds(-1)));
        assertThrows(NullPointerException.class,
                () -> CachePolicy.ttl(null));
    }
}
