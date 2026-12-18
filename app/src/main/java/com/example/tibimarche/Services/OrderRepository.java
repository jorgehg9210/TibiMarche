package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads orders from Firebase (orders/{orderId}), live. It NEVER writes: checkout, cancel, payment and
 * delivery are done by the website (WebApiClient), and the screens see the change through these listeners.
 *
 * Use one OrderRepository per screen and call {@link #stopListening()} in onDestroy: it removes every
 * listener that this repository started.
 */
public final class OrderRepository {

    /** Gets a list of orders each time they change. */
    public interface OrdersListener {
        void onOrders(@NonNull List<Order> orders);

        void onError(@NonNull String message);
    }

    /** Gets one order each time it changes (null if it doesn't exist). */
    public interface OrderListener {
        void onOrder(@Nullable Order order);

        void onError(@NonNull String message);
    }

    private final DatabaseReference root = FirebaseDatabase.getInstance().getReference("orders");

    // The listeners this repository started, and where (so stopListening can remove them).
    private final List<Query> queries = new ArrayList<>();
    private final List<ValueEventListener> listeners = new ArrayList<>();

    /** The orders of one buyer (orders whose buyerId is this uid). */
    public void listenBuyerOrders(@NonNull String uid, @NonNull OrdersListener listener) {
        Query query = root.orderByChild("buyerId").equalTo(uid);
        listenList(query, listener, false);
    }

    /** For the admin Deliveries screen: the Paid, Delivered and PaymentProblem orders. */
    public void listenAdminOrders(@NonNull OrdersListener listener) {
        listenList(root, listener, true);
    }

    /** One order by its number. */
    public void listenOrder(int orderId, @NonNull OrderListener listener) {
        Query query = root.child(String.valueOf(orderId));
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listener.onOrder(snapshot.exists() ? fromSnapshot(snapshot) : null);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the order: " + error.getMessage());
            }
        };
        query.addValueEventListener(valueListener);
        queries.add(query);
        listeners.add(valueListener);
    }

    /** Removes every listener started by this repository. Call it in onDestroy. */
    public void stopListening() {
        for (int i = 0; i < queries.size(); i++) {
            queries.get(i).removeEventListener(listeners.get(i));
        }
        queries.clear();
        listeners.clear();
    }

    /** Listens to a list of orders. adminOnly = keep only Paid, Delivered and PaymentProblem. */
    private void listenList(Query query, OrdersListener listener, boolean adminOnly) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Order> orders = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Order order = fromSnapshot(child);
                    if (!adminOnly
                            || order.status == OrderStatus.Paid
                            || order.status == OrderStatus.Delivered
                            || order.status == OrderStatus.PaymentProblem) {
                        orders.add(order);
                    }
                }
                listener.onOrders(orders);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the orders: " + error.getMessage());
            }
        };
        query.addValueEventListener(valueListener);
        queries.add(query);
        listeners.add(valueListener);
    }

    // ===================== Reading one order =====================

    /** Copies orders/{id} from Firebase into an Order. Missing fields keep their default values. */
    @NonNull
    static Order fromSnapshot(@NonNull DataSnapshot snapshot) {
        Order order = new Order();

        // The key is the order number as text ("12"); orderId has the same number.
        order.orderId = (int) number(snapshot.child("orderId"));
        if (order.orderId == 0 && snapshot.getKey() != null) {
            try {
                order.orderId = Integer.parseInt(snapshot.getKey());
            } catch (NumberFormatException ignored) {
                // not a number: leave 0
            }
        }

        order.buyerId = text(snapshot.child("buyerId"));
        order.buyerEmail = text(snapshot.child("buyerEmail"));
        order.statusText = text(snapshot.child("status"));
        order.status = OrderStatus.parse(order.statusText);

        order.createdAt = (long) number(snapshot.child("createdAt"));
        order.expiresAt = (long) number(snapshot.child("expiresAt"));
        order.paidAt = (long) number(snapshot.child("paidAt"));
        order.deliveredAt = (long) number(snapshot.child("deliveredAt"));
        order.deliveredBy = text(snapshot.child("deliveredBy"));
        order.cancelledAt = (long) number(snapshot.child("cancelledAt"));
        order.cancelReason = text(snapshot.child("cancelReason"));
        order.paymentId = text(snapshot.child("paymentId"));

        String currency = text(snapshot.child("currency"));
        order.currency = currency.isEmpty() ? "CAD" : currency;
        double rate = number(snapshot.child("exchangeRate"));
        order.exchangeRate = rate > 0 ? rate : 1.0;
        order.totalCad = number(snapshot.child("totalCad"));
        order.total = number(snapshot.child("total"));

        // characters: { "Antica": "Bubble", ... }
        for (DataSnapshot character : snapshot.child("characters").getChildren()) {
            order.characters.put(character.getKey(), text(character));
        }

        // items: { "3": { name, img, server, price, deliverTo }, ... }
        for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
            Order.OrderItem item = new Order.OrderItem();
            item.key = itemSnapshot.getKey() == null ? "" : itemSnapshot.getKey();
            item.name = text(itemSnapshot.child("name"));
            item.img = text(itemSnapshot.child("img"));
            item.server = text(itemSnapshot.child("server"));
            item.price = number(itemSnapshot.child("price"));
            item.deliverTo = text(itemSnapshot.child("deliverTo"));
            order.items.add(item);
        }
        return order;
    }

    /** The value as text, or "" when it is missing. */
    @NonNull
    private static String text(@NonNull DataSnapshot child) {
        Object value = child.getValue();
        return value == null ? "" : value.toString();
    }

    /** The value as a number, or 0 when it is missing or not a number. */
    private static double number(@NonNull DataSnapshot child) {
        Object value = child.getValue();
        return value instanceof Number ? ((Number) value).doubleValue() : 0;
    }
}
