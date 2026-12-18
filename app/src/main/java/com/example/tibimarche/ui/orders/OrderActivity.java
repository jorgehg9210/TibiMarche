package com.example.tibimarche.ui.orders;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.BuildConfig;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.OrderRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.example.tibimarche.ui.cart.CartManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONObject;

import java.util.Locale;

/**
 * One order, live from Firebase (orders/{id}). Opened after checkout and from My orders.
 *
 * While the order is PendingPayment it shows a countdown, the payment area and a Cancel button.
 * The app never changes the order: Cancel and Simulate payment ask the website, and this screen sees
 * the new status through the Firebase listener and redraws itself.
 */
public class OrderActivity extends AppCompatActivity {

    /** The order number to show (int). */
    public static final String EXTRA_ORDER_ID = "orderId";

    private final OrderRepository orderRepository = new OrderRepository();

    /** Runs the countdown every second. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable countdownTick = this::updateCountdown;

    private int orderId;
    @Nullable private Order order;

    /** So we refresh the cart only once when the order becomes Paid. */
    private boolean cartRefreshed = false;

    private MaterialToolbar toolbar;
    private TextView tvInfo, tvStatus, tvDate, tvMessage, tvTotal, tvCountdown;
    private LinearLayout groupOrder, groupItems, groupPending;
    private Button btnSimulate, btnCancel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        orderId = getIntent().getIntExtra(EXTRA_ORDER_ID, 0);

        toolbar = findViewById(R.id.tbOrder);
        toolbar.setTitle(getString(R.string.title_order, orderId));
        toolbar.setNavigationOnClickListener(v -> finish());

        tvInfo = findViewById(R.id.tvOrderInfo);
        tvStatus = findViewById(R.id.tvOrderStatus);
        tvDate = findViewById(R.id.tvOrderDate);
        tvMessage = findViewById(R.id.tvOrderMessage);
        tvTotal = findViewById(R.id.tvOrderTotal);
        tvCountdown = findViewById(R.id.tvCountdown);
        groupOrder = findViewById(R.id.groupOrder);
        groupItems = findViewById(R.id.groupOrderItems);
        groupPending = findViewById(R.id.groupPending);
        btnSimulate = findViewById(R.id.btnSimulatePayment);
        btnCancel = findViewById(R.id.btnCancelOrder);

        // STRIPE: Brett replaces this area with the Stripe PaymentSheet; the server marks the order Paid.
        // Until then, debug builds get a test button that asks the website to pretend the payment worked.
        btnSimulate.setVisibility(BuildConfig.DEBUG ? View.VISIBLE : View.GONE);
        btnSimulate.setOnClickListener(v -> simulatePayment());

        btnCancel.setOnClickListener(v -> confirmCancel());

        // Live: every change of the order (e.g. Paid, Delivered) redraws the screen.
        orderRepository.listenOrder(orderId, new OrderRepository.OrderListener() {
            @Override
            public void onOrder(@Nullable Order loaded) {
                order = loaded;
                showOrder();
            }

            @Override
            public void onError(@NonNull String message) {
                tvInfo.setText(message);
                tvInfo.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        orderRepository.stopListening();
        handler.removeCallbacks(countdownTick);
    }

    /** Draws the whole order for its current status. */
    private void showOrder() {
        if (order == null) {
            tvInfo.setText(R.string.order_not_found);
            tvInfo.setVisibility(View.VISIBLE);
            groupOrder.setVisibility(View.GONE);
            return;
        }
        tvInfo.setVisibility(View.GONE);
        groupOrder.setVisibility(View.VISIBLE);

        OrderViews.showStatusChip(tvStatus, order);
        tvDate.setText(getString(R.string.order_placed_on, Order.formatDate(order.createdAt)));

        // Items: picture, name, "server → character", price.
        groupItems.removeAllViews();
        OrderViews.addOrderItems(groupItems, order);
        tvTotal.setText(getString(R.string.order_total, order.formatTotal()));

        // Pending: countdown + payment area + cancel. Every other status: just a message.
        boolean pending = order.status == OrderStatus.PendingPayment;
        groupPending.setVisibility(pending ? View.VISIBLE : View.GONE);
        handler.removeCallbacks(countdownTick);
        if (pending) {
            updateCountdown();
        }
        showStatusMessage();

        // Paid (or later): the website took the items out of the cart, so read the cart again
        // to update the number on the Cart icon.
        if (!cartRefreshed && (order.status == OrderStatus.Paid || order.status == OrderStatus.Delivered)) {
            cartRefreshed = true;
            refreshCart();
        }
    }

    /** The green / red / grey message under the status. */
    private void showStatusMessage() {
        String message = "";
        int color = ContextCompat.getColor(this, R.color.tm_success);

        if (order.status == OrderStatus.Paid) {
            message = getString(R.string.order_paid_message);
        } else if (order.status == OrderStatus.Delivered) {
            message = getString(R.string.order_delivered_message, Order.formatDate(order.deliveredAt));
        } else if (order.status == OrderStatus.Cancelled) {
            message = order.cancelReason.isEmpty()
                    ? getString(R.string.order_cancelled_message, Order.formatDate(order.cancelledAt))
                    : getString(R.string.order_cancelled_reason, Order.formatDate(order.cancelledAt), order.cancelReason);
            color = Color.GRAY;
        } else if (order.status == OrderStatus.PaymentProblem) {
            message = getString(R.string.order_problem_message);
            color = ContextCompat.getColor(this, R.color.tm_danger);
        }

        tvMessage.setText(message);
        tvMessage.setTextColor(color);
        tvMessage.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** "Time left to pay: 14:59", once a second, until expiresAt. */
    private void updateCountdown() {
        if (order == null || order.status != OrderStatus.PendingPayment) {
            return;
        }
        long left = order.expiresAt - System.currentTimeMillis();
        if (left <= 0) {
            // The website cancels expired orders by itself; the listener will show Cancelled.
            tvCountdown.setText(R.string.order_time_up);
            btnSimulate.setEnabled(false);
            return;
        }
        long minutes = left / 60000;
        long seconds = (left / 1000) % 60;
        tvCountdown.setText(getString(R.string.order_time_left,
                String.format(Locale.CANADA, "%d:%02d", minutes, seconds)));
        handler.postDelayed(countdownTick, 1000);
    }

    /** Asks "Cancel order #12?" and then asks the website to cancel it. */
    private void confirmCancel() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.order_cancel_title, orderId))
                .setMessage(R.string.order_cancel_message)
                .setNegativeButton(R.string.order_keep, null)
                .setPositiveButton(R.string.order_cancel, (dialog, which) -> {
                    setButtonsEnabled(false);
                    WebApiClient.cancelOrder(orderId, resultCallback());
                })
                .show();
    }

    /** TESTING ONLY (debug builds): asks the website to pretend the payment went through. */
    private void simulatePayment() {
        setButtonsEnabled(false);
        WebApiClient.simulatePayment(orderId, resultCallback());
    }

    /**
     * Same answer handling for Cancel and Simulate payment: show the website's message. The new status
     * arrives through the Firebase listener, which redraws the screen.
     */
    private WebApiClient.ApiCallback resultCallback() {
        return new WebApiClient.ApiCallback() {
            @Override
            public void onSuccess(@NonNull JSONObject response) {
                setButtonsEnabled(true);
                String message = response.optString("message");
                if (!message.isEmpty()) {
                    Toast.makeText(OrderActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onError(@NonNull String message, @Nullable JSONObject errorBody) {
                setButtonsEnabled(true);
                Toast.makeText(OrderActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };
    }

    private void setButtonsEnabled(boolean enabled) {
        btnCancel.setEnabled(enabled);
        btnSimulate.setEnabled(enabled);
    }

    /** Reads the buyer's cart again from Firebase (the number on the Cart icon updates when we go back). */
    private void refreshCart() {
        String uid = ServiceLocator.auth().getCurrentUid();
        if (uid == null) {
            return;
        }
        CartManager.load(uid, new CartManager.OnCartLoaded() {
            @Override
            public void onLoaded() {
                // Nothing else to do: the Market and Cart screens redraw the badge when they show again.
            }

            @Override
            public void onError(String message) {
                // Not important here: the cart is checked again on the Market and Cart screens.
            }
        });
    }
}
