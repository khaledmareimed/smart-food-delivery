package com.fooddelivery.exception;

/**
 * Thrown when a payment is not accepted: invalid or too small amount, order
 * cancelled or already paid, or the gateway refused it.
 */
public class PaymentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** @param message explains why the payment failed */
    public PaymentException(String message) {
        super(message);
    }
}
