package com.fooddelivery.domain;

import java.math.BigDecimal;

/**
 * A payment attempt for an order. Only cash for now.
 */
public class Payment {

    private final String id;
    private final String orderId;
    private final String method;
    private final BigDecimal amount;
    private final BigDecimal change;
    private final String status;

    /**
     * Creates a payment record.
     *
     * @param id      unique identifier, for example "PAY-1"
     * @param orderId the order being paid
     * @param method  how it was paid, "CASH"
     * @param amount  the money the customer gave
     * @param change  the money given back, {@code null} if the payment was not accepted
     * @param status  "PAID", "REJECTED" or "FAILED"
     */
    public Payment(String id, String orderId, String method, BigDecimal amount,
                   BigDecimal change, String status) {
        this.id = id;
        this.orderId = orderId;
        this.method = method;
        this.amount = amount;
        this.change = change;
        this.status = status;
    }

    /** @return the unique identifier */
    public String getId() {
        return id;
    }

    /** @return the order being paid */
    public String getOrderId() {
        return orderId;
    }

    /** @return how it was paid */
    public String getMethod() {
        return method;
    }

    /** @return the money the customer gave */
    public BigDecimal getAmount() {
        return amount;
    }

    /** @return the money given back, or {@code null} */
    public BigDecimal getChange() {
        return change;
    }

    /** @return "PAID", "REJECTED" or "FAILED" */
    public String getStatus() {
        return status;
    }
}
