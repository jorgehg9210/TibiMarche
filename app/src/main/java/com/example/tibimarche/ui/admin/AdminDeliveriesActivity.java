package com.example.tibimarche.ui.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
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
import com.example.tibimarche.Services.RequestRepository;
import com.example.tibimarche.Services.RequestedItemRow;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.data.ItemCatalog;
import com.example.tibimarche.models.Item;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.example.tibimarche.ui.ItemImages;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.example.tibimarche.ui.orders.OrderViews;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONObject;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Admin Home, the screen an admin sees right after logging in (truck icon). It shows orders AND item requests
 * on one scrolling screen, all live from Firebase:
 *  1. "Orders to deliver": Paid orders, OLDEST first (deliver those first), with how long ago each was paid
 *     (red after 1 hour) and a "Mark delivered" button. Gold cards.
 *  2. "Needs refund": PaymentProblem orders, red cards. Hidden when there are none.
 *  3. "Item requests": every requested item with OPEN requests, most requested first (RequestRepository).
 *     Blue cards. There is no Fulfil button: the website fulfils a request when a matching item is listed.
 *  4. "Recently delivered": the last 20 Delivered orders. Gold cards.
 * If orders or requests can't be loaded (e.g. "Permission denied"), the message stays inside that section.
 * "Mark delivered" asks the website (POST /api/orders/{id}/deliver); the app never changes the order itself.
 * The badge with the number of Paid orders is on the truck icon (AdminBottomNavFragment); requests are not counted.
 * (The class keeps its old name so MainActivity and the bottom bar don't have to change.)
 */
public class AdminDeliveriesActivity extends AppCompatActivity implements BottomNavHost {

    /** After this long, "Paid ... ago" turns red (we promise delivery within one hour). */
    private static final long ONE_HOUR = 60 * 60 * 1000;

    /** How many delivered orders to show. */
    private static final int RECENT_COUNT = 20;

    private final OrderRepository orderRepository = new OrderRepository();
    private final RequestRepository requestRepository = new RequestRepository();
    private ValueEventListener requestsListener;

    /** "Dec 18, 2026, 3:05 PM" for the "Latest request ..." line. */
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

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

    /** False until the orders arrive the first time, so we don't say "No orders" while still loading. */
    private boolean ordersLoaded = false;

    private TextView tvOrdersInfo, tvWaitingHeader, tvWaitingEmpty, tvRefundHeader, tvRecentEmpty;
    private TextView tvRequestsInfo, tvRequestsHeader, tvRequestsEmpty;
    private LinearLayout groupWaiting, groupRefund, groupRequests, groupRecent;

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

        tvOrdersInfo = findViewById(R.id.tvOrdersInfo);
        tvWaitingHeader = findViewById(R.id.tvWaitingHeader);
        tvWaitingEmpty = findViewById(R.id.tvWaitingEmpty);
        tvRefundHeader = findViewById(R.id.tvRefundHeader);
        tvRecentEmpty = findViewById(R.id.tvRecentEmpty);
        groupWaiting = findViewById(R.id.groupWaiting);
        groupRefund = findViewById(R.id.groupRefund);
        groupRecent = findViewById(R.id.groupRecent);
        tvRequestsInfo = findViewById(R.id.tvRequestsInfo);
        tvRequestsHeader = findViewById(R.id.tvRequestsHeader);
        tvRequestsEmpty = findViewById(R.id.tvRequestsEmpty);
        groupRequests = findViewById(R.id.groupRequests);

        // Orders (sections 1, 2 and 4)
        orderRepository.listenAdminOrders(new OrderRepository.OrdersListener() {
            @Override
            public void onOrders(@NonNull List<Order> newOrders) {
                tvOrdersInfo.setVisibility(View.GONE);
                ordersLoaded = true;
                orders.clear();
                orders.addAll(newOrders);
                showOrders();
            }

            @Override
            public void onError(@NonNull String message) {
                // Show the error inside the orders section and hide the "No orders" texts (they'd be wrong).
                tvOrdersInfo.setText(message);
                tvOrdersInfo.setVisibility(View.VISIBLE);
                tvWaitingEmpty.setVisibility(View.GONE);
                tvRecentEmpty.setVisibility(View.GONE);
            }
        });

        // Item requests (section 3)
        requestsListener = requestRepository.listenRows(new RequestRepository.RowsListener() {
            @Override
            public void onRows(@NonNull List<RequestedItemRow> rows) {
                tvRequestsInfo.setVisibility(View.GONE);
                showRequests(rows);
            }

            @Override
            public void onError(@NonNull String message) {
                // Show the error inside the requests section, so a "Permission denied" stays visible.
                tvRequestsInfo.setText(message);
                tvRequestsInfo.setVisibility(View.VISIBLE);
                tvRequestsEmpty.setVisibility(View.GONE);
            }
        });

        handler.postDelayed(minuteTick, 60 * 1000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop both Firebase listeners and the minute timer.
        orderRepository.stopListening();
        requestRepository.stopListening(requestsListener);
        requestsListener = null;
        handler.removeCallbacks(minuteTick);
    }

    /** Splits the orders into the three sections and draws one card per order. */
    private void showOrders() {
        if (groupWaiting == null || !ordersLoaded) {
            return;   // screen not ready, or the orders didn't arrive yet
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

    /**
     * Section 3: one blue card per requested item (res/layout/item_admin_request.xml).
     * The rows come from RequestRepository already sorted, most requested first.
     */
    private void showRequests(@NonNull List<RequestedItemRow> rows) {
        tvRequestsHeader.setText(getString(R.string.admin_requests_header, rows.size()));
        tvRequestsEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        groupRequests.removeAllViews();
        for (RequestedItemRow row : rows) {
            groupRequests.addView(makeRequestCard(row, groupRequests));
        }
    }

    /** Makes one request card: picture, item, server, how many open requests, latest request date. */
    private View makeRequestCard(@NonNull RequestedItemRow row, @NonNull LinearLayout parent) {
        MaterialCardView card = (MaterialCardView) LayoutInflater.from(this)
                .inflate(R.layout.item_admin_request, parent, false);

        // Blue look: the card itself becomes see-through and its content gets bg_card_request
        // (blue stripe on the left + blue border). The text colors stay the same, so they stay readable.
        card.setCardBackgroundColor(Color.TRANSPARENT);
        card.setStrokeWidth(0);
        card.getChildAt(0).setBackgroundResource(R.drawable.bg_card_request);

        ImageView ivItem = card.findViewById(R.id.ivRequestItem);
        TextView tvItem = card.findViewById(R.id.tvRequestItem);
        TextView tvServer = card.findViewById(R.id.tvRequestServer);
        TextView tvCount = card.findViewById(R.id.tvRequestCount);
        TextView tvDate = card.findViewById(R.id.tvRequestDate);

        // The picture comes from the item catalog (assets/items.json), found by the item name.
        Item catalogItem = ItemCatalog.findByName(row.itemName);
        ItemImages.loadOrPlaceholder(ivItem, catalogItem == null ? null : catalogItem.getImg());

        tvItem.setText(row.itemName);
        tvServer.setText(row.serverName);   // only the server: the level is not needed
        tvCount.setText(row.count == 1
                ? getString(R.string.admin_requests_count_one)
                : getString(R.string.admin_requests_count, row.count));
        tvDate.setText(getString(R.string.admin_requests_date,
                row.latest > 0 ? dateFormat.format(new Date(row.latest)) : "?"));
        return card;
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

    /** The admin bar highlights the truck icon (this Home screen). */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_admin_deliveries;
    }
}
