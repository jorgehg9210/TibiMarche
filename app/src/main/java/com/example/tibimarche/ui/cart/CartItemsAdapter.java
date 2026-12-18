package com.example.tibimarche.ui.cart;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.ui.ItemImages;

import java.util.ArrayList;
import java.util.List;

/**
 * Rows for the buyer Cart screen (CartActivity). One row (res/layout/item_cart_row.xml) per item.
 * Same style as MarketItemsAdapter: the screen gives it a list with {@link #submit}.
 */
public class CartItemsAdapter extends RecyclerView.Adapter<CartItemsAdapter.Holder> {

    /** The screen implements this to know when the buyer taps the trash can on a row. */
    public interface OnRemoveListener {
        void onRemove(AdminItem item);
    }

    private final List<AdminItem> items = new ArrayList<>();
    private final CurrencyService currencyService;
    private final OnRemoveListener removeListener;

    /** The buyer's currency. Prices are stored in CAD and converted for display. */
    private Currency currency = Currency.CAD;

    public CartItemsAdapter(CurrencyService currencyService, OnRemoveListener removeListener) {
        this.currencyService = currencyService;
        this.removeListener = removeListener;
    }

    /** Replaces the rows with this list. */
    public void submit(List<AdminItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    /** Redraws every price in this currency. */
    public void setCurrency(Currency currency) {
        this.currency = currency;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_row, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AdminItem item = items.get(position);

        h.name.setText(item.name);
        h.server.setText(item.server);
        h.price.setText(currencyService.formatConverted(item.price, currency));
        ItemImages.loadOrPlaceholder(h.image, item.img);

        // Trash can: tell the screen which item to remove.
        h.btnRemove.setOnClickListener(v -> removeListener.onRemove(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Holds the views of one row so they are only looked up once. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView name, server, price;
        final ImageView image;
        final ImageButton btnRemove;

        Holder(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.tvCartItemName);
            server = v.findViewById(R.id.tvCartItemServer);
            price = v.findViewById(R.id.tvCartItemPrice);
            image = v.findViewById(R.id.ivCartItem);
            btnRemove = v.findViewById(R.id.btnRemoveFromCart);
        }
    }
}
