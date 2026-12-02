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

import java.time.Duration;
import java.util.Objects;

/**
 * Cache configuration for {@link HardwareInfoService}.
 *
 * <p>Caching is disabled by default. Enable it explicitly when several
 * components are read in a short period (for example, a monitoring dashboard)
 * and stale values for a few seconds are acceptable.</p>
 *
 * <p>Cached components are shared mutable model objects. Treat them as
 * read-only; mutating one can affect subsequent cache reads.</p>
 */
public final class CachePolicy {

    private static final CachePolicy DISABLED = new CachePolicy(Duration.ZERO);

    private final Duration ttl;

    private CachePolicy(Duration ttl) {
        this.ttl = ttl;
    }

    /**
     * @return a policy that never caches values
     */
    public static CachePolicy disabled() {
        return DISABLED;
    }

    /**
     * @param ttl time-to-live; must be positive
     * @return a time-to-live policy
     */
    public static CachePolicy ttl(Duration ttl) {
        Objects.requireNonNull(ttl, "ttl");
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        try {
            ttl.toNanos();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("ttl is too large", ex);
        }
        return new CachePolicy(ttl);
    }

    public boolean isEnabled() {
        return !ttl.isZero();
    }

    public Duration getTtl() {
        return ttl;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CachePolicy)) {
            return false;
        }
        return ttl.equals(((CachePolicy) other).ttl);
    }

    @Override
    public int hashCode() {
        return ttl.hashCode();
    }

    @Override
    public String toString() {
        return isEnabled() ? "CachePolicy{ttl=" + ttl + '}' : "CachePolicy{disabled}";
    }
}
