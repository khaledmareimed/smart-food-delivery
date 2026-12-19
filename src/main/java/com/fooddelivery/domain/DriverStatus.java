package com.fooddelivery.domain;

/** Whether a driver can take a new order. */
public enum DriverStatus {
    /** Online and free for a new order. */
    AVAILABLE,
    /** Delivering an order or offline. */
    BUSY
}
