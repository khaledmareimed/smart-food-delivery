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

    public Payment(String id, String orderId, String method, BigDecimal amount,
                   BigDecimal change, String status) {
        this.id = id;
        this.orderId = orderId;
        this.method = method;
        this.amount = amount;
        this.change = change;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getChange() {
        return change;
    }

    public String getStatus() {
        return status;
    }
}
