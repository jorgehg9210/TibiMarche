package com.example.tibimarche.ui.request;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.tibimarche.BuyerHomeActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.RequestListing;

import java.util.List;
import java.util.Locale;

/**
 * W31: fills a container with one row per matching item (name, server + level, price, View item). Shared by the
 * request form ("already in the store") and My requests (fulfilled requests), as on the website.
 */
final class RequestListingViews {

    private RequestListingViews() {
    }

    static void fill(@NonNull ViewGroup container, @NonNull List<RequestListing> listings) {
        container.removeAllViews();
        Context context = container.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (RequestListing listing : listings) {
            View row = inflater.inflate(R.layout.item_request_listing, container, false);
            ((TextView) row.findViewById(R.id.tvListingName)).setText(listing.name);
            ((TextView) row.findViewById(R.id.tvListingDetail)).setText(
                    context.getString(R.string.listing_detail, listing.server, listing.level));
            ((TextView) row.findViewById(R.id.tvListingPrice)).setText(
                    context.getString(R.string.listing_price, String.format(Locale.US, "%.2f", listing.price)));
            // TODO(J - A13 Catalog): open the item's own page when the Catalog has one; until then the button
            // opens the Market list.
            row.findViewById(R.id.btnListingView).setOnClickListener(v ->
                    context.startActivity(new Intent(context, BuyerHomeActivity.class)));
            container.addView(row);
        }
    }
}
