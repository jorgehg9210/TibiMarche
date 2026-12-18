package com.example.tibimarche.ui.orders;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.tibimarche.R;
import com.example.tibimarche.models.Order;
import com.example.tibimarche.models.OrderStatus;
import com.example.tibimarche.ui.ItemImages;

/**
 * Small helpers shared by the order screens (Checkout, Order, My orders, admin Deliveries),
 * so the item lines and the status colors look the same everywhere.
 */
public final class OrderViews {

    private OrderViews() {
    }

    /**
     * Adds one item line (res/layout/item_order_item.xml) at the end of the container:
     * picture, name, a second line (detail) and the price. price can be "" to hide it.
     */
    public static void addItemRow(LinearLayout container, String img, String name, String detail, String price) {
        View row = LayoutInflater.from(container.getContext()).inflate(R.layout.item_order_item, container, false);

        ImageView image = row.findViewById(R.id.ivOrderItem);
        ItemImages.loadOrPlaceholder(image, img);

        ((TextView) row.findViewById(R.id.tvOrderItemName)).setText(name);
        ((TextView) row.findViewById(R.id.tvOrderItemDetail)).setText(detail);

        TextView tvPrice = row.findViewById(R.id.tvOrderItemPrice);
        tvPrice.setText(price);
        tvPrice.setVisibility(price.isEmpty() ? View.GONE : View.VISIBLE);

        container.addView(row);
    }

    /** Adds one line per item of the order: "server → character" under the name, price in the order's currency. */
    public static void addOrderItems(LinearLayout container, Order order) {
        for (Order.OrderItem item : order.items) {
            // The character that receives it: deliverTo after delivery, otherwise the one typed at checkout.
            String character = item.deliverTo.isEmpty() ? order.getCharacterFor(item.server) : item.deliverTo;
            String detail = character.isEmpty()
                    ? item.server
                    : container.getContext().getString(R.string.order_item_to, item.server, character);
            addItemRow(container, item.img, item.name, detail, order.formatItemPrice(item));
        }
    }

    /** A color for each status chip: gold = waiting, green = done, red = problem, grey = cancelled. */
    public static int statusColor(OrderStatus status) {
        if (status == OrderStatus.Paid || status == OrderStatus.Delivered) {
            return 0xFF1E6B1C;   // tibia_green_deep
        }
        if (status == OrderStatus.PaymentProblem) {
            return 0xFFD03B3B;   // tibia_red
        }
        if (status == OrderStatus.PendingPayment) {
            return 0xFFA66A00;   // tibia_gold_deep
        }
        return 0xFF6B6B6B;       // Cancelled / unknown: grey
    }

    /** Shows the status text in a colored chip (a TextView with the bg_chip background). */
    public static void showStatusChip(TextView chip, Order order) {
        chip.setText(order.status == null ? order.statusText : order.status.toString());
        chip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(statusColor(order.status)));
    }

    /** e.g. "5 min", "1 h 20 min", "2 days" (how long ago a time was). */
    public static String timeAgo(long millis) {
        long minutes = Math.max(0, (System.currentTimeMillis() - millis) / 60000);
        if (minutes < 60) {
            return minutes + " min";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " h " + (minutes % 60) + " min";
        }
        long days = hours / 24;
        return days == 1 ? "1 day" : days + " days";
    }
}
