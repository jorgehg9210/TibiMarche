package com.example.tibimarche.ui.cart;

import com.example.tibimarche.Services.AdminItem;

import java.util.ArrayList;
import java.util.List;

/**
 * The buyer's cart while the app is open.
 * It is static, so every screen (Market, bottom bar, later the Cart screen) sees the same list.
 * For now it only lives in memory: closing the app empties it.
 */
public class CartManager {

    private static final ArrayList<AdminItem> cartItems = new ArrayList<>();

    /**
     * Adds the item to the cart.
     * Returns false if it was already in the cart (each item for sale is unique, so only once).
     */
    public static boolean addItem(AdminItem item) {
        if (isInCart(item)) {
            return false;
        }
        cartItems.add(item);
        return true;
    }

    /** True if an item with the same Firebase key is already in the cart. */
    public static boolean isInCart(AdminItem item) {
        for (AdminItem cartItem : cartItems) {
            if (cartItem.key.equals(item.key)) {
                return true;
            }
        }
        return false;
    }

    /** How many items are in the cart (the number on the cart icon). */
    public static int getCount() {
        return cartItems.size();
    }

    public static List<AdminItem> getItems() {
        return cartItems;
    }

    /** Empties the cart (for example when the buyer logs out). */
    public static void clear() {
        cartItems.clear();
    }
}
