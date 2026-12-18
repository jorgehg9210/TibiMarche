package com.example.tibimarche.ui.orders;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.OrderRepository;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.Collections;
import java.util.List;

/**
 * My orders (buyers): the buyer's orders from Firebase, live, newest first. Opened from the Account sheet.
 * Orders placed on the website show here too (same Firebase node). Tapping one opens OrderActivity.
 */
public class MyOrdersActivity extends AppCompatActivity implements BottomNavHost {

    private final OrderRepository orderRepository = new OrderRepository();
    private MyOrdersAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_my_orders);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        MaterialToolbar toolbar = findViewById(R.id.tbMyOrders);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvEmpty = findViewById(R.id.tvMyOrdersEmpty);

        // Tapping a card opens that order.
        adapter = new MyOrdersAdapter(order -> {
            Intent intent = new Intent(this, OrderActivity.class);
            intent.putExtra(OrderActivity.EXTRA_ORDER_ID, order.orderId);
            startActivity(intent);
        });
        RecyclerView rvOrders = findViewById(R.id.rvMyOrders);
        rvOrders.setAdapter(adapter);

        String uid = ServiceLocator.auth().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        orderRepository.listenBuyerOrders(uid, new OrderRepository.OrdersListener() {
            @Override
            public void onOrders(@NonNull List<Order> orders) {
                // Newest first (the biggest createdAt first).
                Collections.sort(orders, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                adapter.submit(orders);

                tvEmpty.setText(R.string.my_orders_empty);
                tvEmpty.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull String message) {
                tvEmpty.setText(message);
                tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        orderRepository.stopListening();
    }

    /** Opened from the Account sheet, so no icon of the bottom bar is highlighted. */
    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }
}
