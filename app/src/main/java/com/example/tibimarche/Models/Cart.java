package com.example.tibimarche.Models;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

public class Cart {

    private int id;
    private Buyer buyer;
    private ArrayList<Item> items;
    private ZonedDateTime expiresAt;
    //TODO look into what type of datetime object we should use.


    public Cart(Buyer buyer, ArrayList<Item> items, ZonedDateTime expiresAt) {
        this.buyer = buyer;
        this.items = items;
        this.expiresAt = expiresAt;
    }

    public Cart (Buyer buyer)
    {

    }

    public void addItem(Item item) {
        if (items.isEmpty()) {
            //set expiry -- TODO figure out this system
        }

        item.addToCart();
        items.add(item);
    }

    public boolean removeItem(Item item) {
        if (!items.remove(item)) {
            return false;
        }
        item.removeFromCart();
        return true;
    }

    public void clearCart(){
        for (Item item : items) {
            removeItem(item);
        }
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items == null ? new ArrayList<Item>() : new ArrayList<>(items);
    }

    public int getSize() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }







}
