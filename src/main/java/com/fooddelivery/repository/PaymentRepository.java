package com.fooddelivery.repository;

import com.fooddelivery.domain.Payment;

import java.util.List;

/** Stores and finds payment attempts. */
public interface PaymentRepository {

    /**
     * Stores a payment attempt.
     *
     * @param payment the payment attempt to store
     */
    void save(Payment payment);

    /**
     * Returns every payment attempt for an order.
     *
     * @param orderId the order id
     * @return every payment attempt for the order, oldest first
     */
    List<Payment> findByOrderId(String orderId);

    /**
     * Returns how many payment attempts are stored, used to number new payments.
     *
     * @return how many payment attempts are stored, used to number new payments
     */
    int count();
}
