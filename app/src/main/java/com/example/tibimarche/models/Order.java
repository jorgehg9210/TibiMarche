package com.example.tibimarche.models;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One order, as the website stores it at orders/{orderId}. OrderRepository fills it from Firebase.
 * The app only READS orders: every change (checkout, cancel, pay, deliver) goes through the website.
 *
 * Times are Unix milliseconds (0 = not set). Prices of the items are in CAD; total is already in
 * the order's currency (fixed at checkout with exchangeRate).
 */
public class Order {

    /** One item of the order: a copy of the item at checkout (orders/{id}/items/{itemKey}). */
    public static class OrderItem {
        public String key = "";
        public String name = "";
        public String img = "";
        public String server = "";
        public double price;          // CAD
        public String deliverTo = ""; // the character it was delivered to (set when delivered)
    }

    public int orderId;
    public String buyerId = "";
    public String buyerEmail = "";

    /** Null when the stored status is unknown; statusText always has the stored text. */
    public OrderStatus status;
    public String statusText = "";

    public long createdAt;
    public long expiresAt;   // pay before this time
    public long paidAt;
    public long deliveredAt;
    public String deliveredBy = "";
    public long cancelledAt;
    public String cancelReason = "";
    public String paymentId = "";

    public String currency = "CAD";
    public double exchangeRate = 1.0;  // 1 CAD = exchangeRate units of currency
    public double totalCad;
    public double total;               // what the buyer pays, in currency

    /** Server name -> character name, e.g. "Antica" -> "Bubble". */
    public Map<String, String> characters = new LinkedHashMap<>();

    public List<OrderItem> items = new ArrayList<>();

    /** Kept for Buyer.getOrder(int). */
    public int getId() {
        return orderId;
    }

    /** The character that receives the items of this server ("" if none). */
    public String getCharacterFor(String server) {
        String name = characters.get(server);
        return name == null ? "" : name;
    }

    /** e.g. "14.52 USD": an amount that is already in the order's currency. */
    public String formatMoney(double amount) {
        return String.format(Locale.CANADA, "%.2f %s", amount, currency);
    }

    /** The order total, e.g. "30.00 CAD". */
    public String formatTotal() {
        return formatMoney(total);
    }

    /** The price of one item in the order's currency (items are stored in CAD). */
    public String formatItemPrice(OrderItem item) {
        return formatMoney(item.price * exchangeRate);
    }

    /** e.g. "Dec 18, 2026 3:05 PM". Empty for 0 (not set). */
    public static String formatDate(long millis) {
        if (millis <= 0) {
            return "";
        }
        return new SimpleDateFormat("MMM d, yyyy h:mm a", Locale.CANADA).format(new Date(millis));
    }
}
