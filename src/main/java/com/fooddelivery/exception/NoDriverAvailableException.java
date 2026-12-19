package com.fooddelivery.exception;

/**
 * Thrown when no driver can take an order: the chosen driver is busy, the vehicle
 * cannot make the trip, or no eligible driver is online.
 */
public class NoDriverAvailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message for the user.
     *
     * @param message explains why no driver could be assigned
     */
    public NoDriverAvailableException(String message) {
        super(message);
    }
}
