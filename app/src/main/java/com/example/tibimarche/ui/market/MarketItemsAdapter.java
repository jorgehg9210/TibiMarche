package com.example.tibimarche.ui.market;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
 * Cards for the buyer Market list (BuyerHomeActivity). One card (res/layout/item_market_card.xml) per item.
 * Same style as AdminItemsAdapter: the screen gives it a list with {@link #submit}, and it draws the cards.
 */
public class MarketItemsAdapter extends RecyclerView.Adapter<MarketItemsAdapter.Holder> {

    private final List<AdminItem> items = new ArrayList<>();
    private final CurrencyService currencyService;

    /** The buyer's currency. Prices are stored in CAD and converted for display. */
    @NonNull private Currency currency = Currency.CAD;

    public MarketItemsAdapter(@NonNull CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    /** Replaces the cards with this list. */
    public void submit(@NonNull List<AdminItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    /** Redraws every price in this currency (also call it when new exchange rates arrive). */
    public void setCurrency(@NonNull Currency currency) {
        this.currency = currency;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_market_card, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AdminItem item = items.get(position);

        h.name.setText(item.name);
        // e.g. "10.00 CAD" or "7.30 USD": the CAD price converted to the buyer's currency.
        h.price.setText(currencyService.formatConverted(item.price, currency));
        h.server.setText(item.server);
        // Picture: "items/xxx.gif" from the app (assets/items/), or an http link for older items.
        ItemImages.loadOrPlaceholder(h.image, item.img);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Holds the views of one card so they are only looked up once. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView name, price, server;
        final ImageView image;

        Holder(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.tvItemName);
            price = v.findViewById(R.id.tvPrice);
            server = v.findViewById(R.id.tvWorld);
            image = v.findViewById(R.id.ivItem);
        }
    }
}
