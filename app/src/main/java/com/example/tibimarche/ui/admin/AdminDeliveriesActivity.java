package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.OrderRepository;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.example.tibimarche.ui.orders.OrderViews;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Deliveries, the admin landing screen ($ icon). Live from Firebase:
 *  1. Paid orders, OLDEST first (deliver those first), with how long ago each was paid (red after 1 hour)
 *     and a "Mark delivered" button.
 *  2. "Needs refund": PaymentProblem orders, in red.
 *  3. The last 20 Delivered orders.
 * "Mark delivered" asks the website (POST /api/orders/{id}/deliver); the app never changes the order itself.
 * The badge with the number of Paid orders is on the $ icon (AdminBottomNavFragment).
 */
public class AdminDeliveriesActivity extends AppCompatActivity implements BottomNavHost {

    /** After this long, "Paid ... ago" turns red (we promise delivery within one hour). */
    private static final long ONE_HOUR = 60 * 60 * 1000;

    /** How many delivered orders to show. */
    private static final int RECENT_COUNT = 20;

    private final OrderRepository orderRepository = new OrderRepository();

    /** Redraws the cards every minute, so "Paid 5 min ago" keeps counting. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable minuteTick = new Runnable() {
        @Override
        public void run() {
            showOrders();
            handler.postDelayed(this, 60 * 1000);
        }
    };

    /** The last orders received from Firebase. */
    private final List<Order> orders = new ArrayList<>();

    private TextView tvInfo, tvWaitingHeader, tvWaitingEmpty, tvRefundHeader, tvRecentEmpty;
    private LinearLayout groupWaiting, groupRefund, groupRecent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;   // not an admin: sent to the login screen
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_deliveries);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvInfo = findViewById(R.id.tvDeliveriesInfo);
        tvWaitingHeader = findViewById(R.id.tvWaitingHeader);
        tvWaitingEmpty = findViewById(R.id.tvWaitingEmpty);
        tvRefundHeader = findViewById(R.id.tvRefundHeader);
        tvRecentEmpty = findViewById(R.id.tvRecentEmpty);
        groupWaiting = findViewById(R.id.groupWaiting);
        groupRefund = findViewById(R.id.groupRefund);
        groupRecent = findViewById(R.id.groupRecent);

        orderRepository.listenAdminOrders(new OrderRepository.OrdersListener() {
            @Override
            public void onOrders(@NonNull List<Order> newOrders) {
                tvInfo.setVisibility(View.GONE);
                orders.clear();
                orders.addAll(newOrders);
                showOrders();
            }

            @Override
            public void onError(@NonNull String message) {
                tvInfo.setText(message);
                tvInfo.setVisibility(View.VISIBLE);
            }
        });

        handler.postDelayed(minuteTick, 60 * 1000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        orderRepository.stopListening();
        handler.removeCallbacks(minuteTick);
    }

    /** Splits the orders into the three sections and draws one card per order. */
    private void showOrders() {
        if (groupWaiting == null) {
            return;
        }
        List<Order> paid = new ArrayList<>();
        List<Order> problems = new ArrayList<>();
        List<Order> delivered = new ArrayList<>();
        for (Order order : orders) {
            if (order.status == OrderStatus.Paid) {
                paid.add(order);
            } else if (order.status == OrderStatus.PaymentProblem) {
                problems.add(order);
            } else if (order.status == OrderStatus.Delivered) {
                delivered.add(order);
            }
        }

        // 1. Paid: oldest payment first.
        Collections.sort(paid, (a, b) -> Long.compare(a.paidAt, b.paidAt));
        tvWaitingHeader.setText(getString(R.string.deliveries_waiting, paid.size()));
        tvWaitingEmpty.setVisibility(paid.isEmpty() ? View.VISIBLE : View.GONE);
        groupWaiting.removeAllViews();
        for (Order order : paid) {
            groupWaiting.addView(makeCard(order, groupWaiting));
        }

        // 2. Needs refund (only shown when there are some).
        tvRefundHeader.setText(getString(R.string.deliveries_refund, problems.size()));
        tvRefundHeader.setVisibility(problems.isEmpty() ? View.GONE : View.VISIBLE);
        groupRefund.removeAllViews();
        for (Order order : problems) {
            groupRefund.addView(makeCard(order, groupRefund));
        }

        // 3. Delivered: newest delivery first, only the last 20.
        Collections.sort(delivered, (a, b) -> Long.compare(b.deliveredAt, a.deliveredAt));
        tvRecentEmpty.setVisibility(delivered.isEmpty() ? View.VISIBLE : View.GONE);
        groupRecent.removeAllViews();
        for (int i = 0; i < delivered.size() && i < RECENT_COUNT; i++) {
            groupRecent.addView(makeCard(delivered.get(i), groupRecent));
        }
    }

    /** Makes one order card (res/layout/item_admin_order.xml) for its status. */
    private View makeCard(Order order, LinearLayout parent) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_admin_order, parent, false);

        TextView tvNumber = card.findViewById(R.id.tvAdminOrderNumber);
        TextView tvWhen = card.findViewById(R.id.tvAdminOrderWhen);
        TextView tvEmail = card.findViewById(R.id.tvAdminOrderEmail);
        TextView tvNote = card.findViewById(R.id.tvAdminOrderNote);
        LinearLayout groupItems = card.findViewById(R.id.groupAdminOrderItems);
        Button btnDeliver = card.findViewById(R.id.btnMarkDelivered);

        tvNumber.setText(getString(R.string.title_order, order.orderId));
        tvEmail.setText(order.buyerEmail);

        // Items: picture, name, "server → character" (who to give it to in game), price.
        OrderViews.addOrderItems(groupItems, order);

        if (order.status == OrderStatus.Paid) {
            // How long ago it was paid. Red after one hour.
            tvWhen.setText(getString(R.string.deliveries_paid_ago, OrderViews.timeAgo(order.paidAt)));
            boolean late = System.currentTimeMillis() - order.paidAt > ONE_HOUR;
            tvWhen.setTextColor(late
                    ? ContextCompat.getColor(this, R.color.tibia_red_light)
                    : 0xFFE0E0E0);
            btnDeliver.setOnClickListener(v -> confirmDeliver(order));
        } else if (order.status == OrderStatus.PaymentProblem) {
            card.setBackgroundResource(R.drawable.bg_card_danger);
            tvWhen.setText(Order.formatDate(order.paidAt > 0 ? order.paidAt : order.createdAt));
            tvNote.setText(getString(R.string.deliveries_refund_note,
                    order.paymentId.isEmpty() ? "-" : order.paymentId));
            tvNote.setVisibility(View.VISIBLE);
            btnDeliver.setVisibility(View.GONE);
        } else {
            // Delivered
            tvWhen.setText(getString(R.string.deliveries_delivered_on, Order.formatDate(order.deliveredAt)));
            btnDeliver.setVisibility(View.GONE);
        }
        return card;
    }

    /** Asks "Mark order #12 as delivered?" and then asks the website to do it. */
    private void confirmDeliver(Order order) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.deliveries_mark_title, order.orderId))
                .setMessage(R.string.deliveries_mark_message)
                .setNegativeButton(R.string.deliveries_cancel, null)
                .setPositiveButton(R.string.deliveries_mark, (dialog, which) ->
                        WebApiClient.deliverOrder(order.orderId, new WebApiClient.ApiCallback() {
                            @Override
                            public void onSuccess(@NonNull JSONObject response) {
                                // The listener moves the card to "Recently delivered" by itself.
                                String message = response.optString("message");
                                show(message.isEmpty() ? "Order #" + order.orderId + " delivered." : message);
                            }

                            @Override
                            public void onError(@NonNull String message, @Nullable JSONObject errorBody) {
                                show(message);
                            }
                        }))
                .show();
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.adminRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.adminBottomNav)
                .show();
    }

    /** The admin bar highlights Deliveries on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_admin_deliveries;
    }
}
