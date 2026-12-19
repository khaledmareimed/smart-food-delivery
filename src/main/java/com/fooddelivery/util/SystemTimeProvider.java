package com.fooddelivery.util;

import java.time.LocalDateTime;

/** Time provider used by the running application: the computer's clock. */
public class SystemTimeProvider implements TimeProvider {

    /** Creates a time provider that reads the system clock. */
    public SystemTimeProvider() {
        // the system clock needs no setup
    }

    @Override
    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}
