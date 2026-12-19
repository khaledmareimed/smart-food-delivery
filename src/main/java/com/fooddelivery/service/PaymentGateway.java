package com.fooddelivery.service;

import java.math.BigDecimal;

/**
 * Where money goes. For cash this is the cash register. Mocked in tests.
 */
public interface PaymentGateway {

    /**
     * Charges an amount for an order.
     *
     * @param orderId the order being paid
     * @param amount  the amount to charge
     * @return {@code true} if the payment was accepted
     */
    boolean process(String orderId, BigDecimal amount);
}
