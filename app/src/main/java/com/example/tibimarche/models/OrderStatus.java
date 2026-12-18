package com.example.tibimarche.models;

/**
 * The status of an order, stored in Firebase at orders/{id}/status by its enum name (e.g. "PendingPayment").
 * Same names as the website. Only the website changes it; the app only reads it.
 *
 *   PendingPayment -> Paid -> Delivered
 *   PendingPayment -> Cancelled        (the buyer cancelled, or the 15 minutes to pay ran out)
 *   PaymentProblem                     (money arrived but the order could not be completed: needs a refund)
 */
public enum OrderStatus {
    PendingPayment("Waiting for payment"),
    Paid("Paid"),
    Delivered("Delivered"),
    Cancelled("Cancelled"),
    PaymentProblem("Payment problem");

    private final String displayName;

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    /** Reads the stored text ("Paid"). Returns null when it is not a known status. */
    public static OrderStatus parse(String text) {
        for (OrderStatus status : values()) {
            if (status.name().equals(text)) {
                return status;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
