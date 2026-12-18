package com.example.tibimarche.ui.cart;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.models.Status;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * The buyer's cart.
 * It is saved in Firebase at users/{uid}/cart/{itemKey} = true, so it is still there after
 * logging out and in again. We also keep a copy of the item keys here (static), so every screen
 * can check the cart right away without waiting for Firebase.
 */
public class CartManager {

    /** Firebase keys of the items in the cart (for example "12"). */
    private static final ArrayList<String> cartKeys = new ArrayList<>();

    /**
     * Keys of cart items that are reserved by this buyer's own order (waiting for payment).
     * Same rule as the website: they stay in the cart (if the order is cancelled they come back),
     * but they are not listed and not counted. When the order is paid, the website removes them.
     */
    private static final ArrayList<String> reservedKeys = new ArrayList<>();

    /** Used by load() to tell the screen the cart was read from Firebase (or why it couldn't be). */
    public interface OnCartLoaded {
        void onLoaded();

        void onError(String message);
    }

    /** The users/{uid}/cart node of this buyer. */
    private static DatabaseReference cartRef(String uid) {
        return FirebaseDatabase.getInstance().getReference("users").child(uid).child("cart");
    }

    /** Reads the saved cart of this buyer from Firebase (call it after login). */
    public static void load(String uid, OnCartLoaded callback) {
        cartRef(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                cartKeys.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    cartKeys.add(child.getKey());
                }
                callback.onLoaded();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Couldn't read it (usually the Firebase rules): start with an empty cart,
                // and tell the screen why, so we can see the problem.
                cartKeys.clear();
                callback.onError(error.getMessage());
            }
        });
    }

    /**
     * Adds the item to the cart and saves it in Firebase.
     * Returns false if it was already in the cart (each item for sale is unique, so only once).
     */
    public static boolean addItem(Context context, String uid, AdminItem item) {
        if (isInCart(item)) {
            return false;
        }
        cartKeys.add(item.key);
        cartRef(uid).child(item.key).setValue(true)
                .addOnFailureListener(e -> Toast.makeText(context,
                        "Couldn't save your cart: " + e.getMessage(), Toast.LENGTH_LONG).show());
        return true;
    }

    /** Takes the item out of the cart and out of Firebase. */
    public static void removeItem(String uid, String itemKey) {
        cartKeys.remove(itemKey);
        cartRef(uid).child(itemKey).removeValue();
    }

    /**
     * Removes from the cart every item that is not Available anymore (sold, on hold or deleted)
     * and shows a message for each one. Used by the Market and the Cart screens.
     * allItems = every item from Firebase, any status.
     * Returns true if something was removed.
     */
    public static boolean removeUnavailable(Context context, String uid, List<AdminItem> allItems) {
        boolean removedSomething = false;
        reservedKeys.clear();

        for (String key : getKeys()) {
            // Look for this cart item in the items from Firebase.
            AdminItem found = null;
            for (AdminItem item : allItems) {
                if (item.key.equals(key)) {
                    found = item;
                    break;
                }
            }

            // Reserved by this buyer's own order: keep it, but don't list or count it.
            if (found != null && found.status == Status.In_Cart && uid.equals(found.reservedBy)) {
                reservedKeys.add(key);
                continue;
            }

            if (found == null || found.status != Status.Available) {
                removeItem(uid, key);
                removedSomething = true;
                String message = found == null
                        ? context.getString(R.string.cart_item_gone_unknown)
                        : context.getString(R.string.cart_item_gone, found.name);
                Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            }
        }
        return removedSomething;
    }

    public static boolean isInCart(AdminItem item) {
        return cartKeys.contains(item.key);
    }

    /** How many items are in the cart (the number on the cart icon). Reserved items are not counted. */
    public static int getCount() {
        int count = 0;
        for (String key : cartKeys) {
            if (!reservedKeys.contains(key)) {
                count++;
            }
        }
        return count;
    }

    /** A copy of the keys, so the caller can remove items while looping over it. */
    public static List<String> getKeys() {
        return new ArrayList<>(cartKeys);
    }

    /**
     * Forgets the cart on this phone (on log out). The cart stays saved in Firebase,
     * so load() brings it back when the buyer logs in again.
     */
    public static void clearLocal() {
        cartKeys.clear();
        reservedKeys.clear();
    }
}
