package com.example.tibimarche.ui.orders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.models.Order;

import java.util.ArrayList;
import java.util.List;

/**
 * Cards for My orders (MyOrdersActivity). One card (res/layout/item_my_order.xml) per order.
 * Same style as the other adapters: the screen gives it a list with {@link #submit}.
 */
public class MyOrdersAdapter extends RecyclerView.Adapter<MyOrdersAdapter.Holder> {

    /** The screen implements this to open the order the buyer tapped. */
    public interface OnOrderClickListener {
        void onOrderClick(Order order);
    }

    private final List<Order> orders = new ArrayList<>();
    private final OnOrderClickListener clickListener;

    public MyOrdersAdapter(OnOrderClickListener clickListener) {
        this.clickListener = clickListener;
    }

    /** Replaces the cards with this list. */
    public void submit(List<Order> newOrders) {
        orders.clear();
        orders.addAll(newOrders);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_my_order, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Order order = orders.get(position);

        h.number.setText(h.itemView.getContext().getString(R.string.title_order, order.orderId));
        OrderViews.showStatusChip(h.status, order);
        h.date.setText(Order.formatDate(order.createdAt));

        // One line per item: "Magic Sword: Antica → Bubble"
        StringBuilder lines = new StringBuilder();
        for (Order.OrderItem item : order.items) {
            if (lines.length() > 0) {
                lines.append("\n");
            }
            String character = item.deliverTo.isEmpty() ? order.getCharacterFor(item.server) : item.deliverTo;
            lines.append(item.name).append(": ").append(item.server);
            if (!character.isEmpty()) {
                lines.append(" → ").append(character);
            }
        }
        h.items.setText(lines.toString());

        // The total in the order's own currency (fixed at checkout).
        h.total.setText(h.itemView.getContext().getString(R.string.order_total, order.formatTotal()));

        h.itemView.setOnClickListener(v -> clickListener.onOrderClick(order));
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    /** Holds the views of one card so they are only looked up once. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView number, status, date, items, total;

        Holder(@NonNull View v) {
            super(v);
            number = v.findViewById(R.id.tvMyOrderNumber);
            status = v.findViewById(R.id.tvMyOrderStatus);
            date = v.findViewById(R.id.tvMyOrderDate);
            items = v.findViewById(R.id.tvMyOrderItems);
            total = v.findViewById(R.id.tvMyOrderTotal);
        }
    }
}
