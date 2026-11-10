package com.example.tibimarche.Models;

import java.time.ZonedDateTime;
import java.util.ArrayList;

public class Order {

    private int id;
    private Buyer buyer;
    private ArrayList<Item> items;
    private double total = 0;
    private Currency currency;


    public Order(Buyer buyer, ArrayList<Item> items, double total, Currency currency) {
        this.buyer = buyer;
        this.items = items;
        this.total = total;
        this.currency = currency;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Buyer getBuyer() {
        return buyer;
    }

    public void setBuyer(Buyer buyer) {
        this.buyer = buyer;
    }

    public ArrayList<Item> getItems() {
        return items;
    }

    public void setItems(ArrayList<Item> items) {
        this.items = items;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency) {
        this.currency = currency;
    }
}
