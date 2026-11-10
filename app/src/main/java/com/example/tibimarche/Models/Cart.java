package com.example.tibimarche.Models;

import java.time.ZonedDateTime;
import java.util.ArrayList;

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


    public void clearCart(){
         this.items.clear();
    }


}
