package com.example.tibimarche.ui.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.ServerList;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.ServerType;
import com.example.tibimarche.models.Vocation;

/**
 * What the buyer chose in the Market filter (MarketFilterDialog). Kept in memory while the Market is open.
 * Every field can be "any" (null or 0), and an item must match ALL the chosen fields to be shown.
 *  - server:     only this server
 *  - serverType: only servers of this type (Open PvP, Optional PvP, ...)
 *  - vocation:   items this vocation can use (items for ANY vocation always match)
 *  - maxLevel:   items whose required level is this or lower (the buyer's character level)
 *  - minPrice / maxPrice: price range in the buyer's currency (priceCurrency)
 */
public class MarketFilter {

    @Nullable public String server = null;
    @Nullable public ServerType serverType = null;
    @Nullable public Vocation vocation = null;
    public int maxLevel = 0;   // 0 = any level

    /** Price range, in priceCurrency. null = no price filter. */
    @Nullable public Double minPrice = null;
    @Nullable public Double maxPrice = null;
    @Nullable public Currency priceCurrency = null;

    /** True when at least one filter is chosen (the filter button then turns gold). */
    public boolean isActive() {
        return server != null || serverType != null || vocation != null || maxLevel > 0 || minPrice != null;
    }

    /** Back to "show everything". */
    public void clear() {
        server = null;
        serverType = null;
        vocation = null;
        maxLevel = 0;
        clearPrice();
    }

    public void clearPrice() {
        minPrice = null;
        maxPrice = null;
        priceCurrency = null;
    }

    /**
     * Does this item pass every chosen filter?
     * @param price the item's price already converted to the buyer's currency
     */
    public boolean matches(@NonNull AdminItem item, double price) {
        if (server != null && !server.equalsIgnoreCase(item.server)) {
            return false;
        }
        if (serverType != null && serverType != ServerList.typeOf(item.server)) {
            return false;
        }
        if (vocation != null && !item.vocations.contains(Vocation.ANY) && !item.vocations.contains(vocation)) {
            return false;
        }
        if (maxLevel > 0 && item.level > maxLevel) {
            return false;
        }
        // Compare in cents, so a price shown as "10.00" is inside a range that ends at 10.00.
        if (minPrice != null && Math.round(price * 100) < Math.round(minPrice * 100)) {
            return false;
        }
        if (maxPrice != null && Math.round(price * 100) > Math.round(maxPrice * 100)) {
            return false;
        }
        return true;
    }
}
