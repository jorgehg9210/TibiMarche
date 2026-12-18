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

import com.example.tibimarche.R;
import com.example.tibimarche.Services.OrderRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.example.tibimarche.ui.cart.CartManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.stripe.android.PaymentConfiguration;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

import org.json.JSONObject;

import java.util.Locale;

/**
 * One order, live from Firebase (orders/{id}). Opened after checkout and from My orders.
 *
 * While the order is PendingPayment it shows a countdown, the payment area and a Cancel button.
 * The app never changes the order: Cancel and Pay with card ask the website, and this screen sees
 * the new status through the Firebase listener and redraws itself.
 *
 * Pay with card: the website makes the Stripe PaymentIntent from the order (the app never sends an amount), the app
 * shows Stripe's PaymentSheet, and the website's Stripe webhook marks the order Paid.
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
    private TextView tvInfo, tvStatus, tvDate, tvMessage, tvTotal, tvCountdown, tvPaymentStatus;
    private LinearLayout groupOrder, groupItems, groupPending;
    private Button btnPay, btnCancel;

    /** Stripe's payment screen. Must be created in onCreate, before the activity is started. */
    private PaymentSheet paymentSheet;

    /** True while the PaymentIntent is being made or the sheet is open. */
    private boolean paying = false;

    /** True once Stripe accepted the payment: we only wait for the website to mark the order Paid. */
    private boolean paymentSent = false;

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
        tvPaymentStatus = findViewById(R.id.tvPaymentStatus);
        btnPay = findViewById(R.id.btnPay);
        btnCancel = findViewById(R.id.btnCancelOrder);

        paymentSheet = new PaymentSheet.Builder(this::onPaymentSheetResult).build(this);
        btnPay.setOnClickListener(v -> startPayment());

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
            btnPay.setEnabled(false);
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

    /**
     * Pay with card: asks the website for a PaymentIntent for this order, then opens Stripe's PaymentSheet.
     * The website checks that the order is ours, still waiting for payment and not expired.
     */
    private void startPayment() {
        setPaying(true);
        showPaymentStatus(getString(R.string.order_pay_starting));
        WebApiClient.createPaymentIntent(orderId, new WebApiClient.ApiCallback() {
            @Override
            public void onSuccess(@NonNull JSONObject response) {
                String clientSecret = response.optString("clientSecret");
                String publishableKey = response.optString("publishableKey");
                if (clientSecret.isEmpty() || publishableKey.isEmpty()) {
                    setPaying(false);
                    showPaymentStatus("");
                    Toast.makeText(OrderActivity.this, R.string.order_pay_try_again, Toast.LENGTH_LONG).show();
                    return;
                }
                // The publishable key comes from the website (it is safe to hold in the app); no Stripe key is stored here.
                PaymentConfiguration.init(getApplicationContext(), publishableKey);
                PaymentSheet.Configuration configuration =
                        new PaymentSheet.Configuration.Builder(getString(R.string.app_name)).build();
                paymentSheet.presentWithPaymentIntent(clientSecret, configuration);
            }

            @Override
            public void onError(@NonNull String message, @Nullable JSONObject errorBody) {
                setPaying(false);
                showPaymentStatus("");
                Toast.makeText(OrderActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Stripe's answer after the sheet closes. The order itself is marked Paid by the website's webhook. */
    private void onPaymentSheetResult(@NonNull PaymentSheetResult result) {
        if (result instanceof PaymentSheetResult.Completed) {
            // Do not allow a second payment: wait for the Firebase listener to show Paid.
            paymentSent = true;
            setPaying(false);
            showPaymentStatus(getString(R.string.order_pay_confirming));
        } else if (result instanceof PaymentSheetResult.Canceled) {
            setPaying(false);
            showPaymentStatus(getString(R.string.order_pay_canceled));
        } else if (result instanceof PaymentSheetResult.Failed) {
            setPaying(false);
            Throwable error = ((PaymentSheetResult.Failed) result).getError();
            String reason = error.getLocalizedMessage() == null ? "" : error.getLocalizedMessage();
            showPaymentStatus(getString(R.string.order_pay_failed, reason));
        }
    }

    private void setPaying(boolean value) {
        paying = value;
        setButtonsEnabled(!value);
    }

    private void showPaymentStatus(String text) {
        tvPaymentStatus.setText(text);
        tvPaymentStatus.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /**
     * Answer handling for Cancel: show the website's message. The new status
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
        btnCancel.setEnabled(enabled && !paying && !paymentSent);
        btnPay.setEnabled(enabled && !paying && !paymentSent);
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
