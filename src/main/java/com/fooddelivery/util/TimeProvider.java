package com.fooddelivery.util;

import java.time.LocalDateTime;

/**
 * Gives the current time. Mocked in tests.
 */
public interface TimeProvider {

    /**
     * Returns the current date and time.
     *
     * @return the current date and time
     */
    LocalDateTime now();
}
