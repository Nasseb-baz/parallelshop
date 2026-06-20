package com.Nasseb.parallelshop.product;

import java.math.BigDecimal;

public class PaymentRequest {

    private BigDecimal paidAmount;
    private boolean simulatePaymentFailure;

    public PaymentRequest() {
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public boolean isSimulatePaymentFailure() {
        return simulatePaymentFailure;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public void setSimulatePaymentFailure(boolean simulatePaymentFailure) {
        this.simulatePaymentFailure = simulatePaymentFailure;
    }
}