package com.example.tibimarche.models;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;

public class Order {

    private int id;
    private Buyer buyer;        //TODO - should we connect this to a buyer more directly?
    private ArrayList<Item> items;
    private double total;
    private Currency currency;
    private double exchangeRate;        //see that the exchange rate was at time of purchase
    private Date orderDate;
    private String paymentId;
    private Date deliveryDate = null;


    public Order(Buyer buyer, ArrayList<Item> items, double total, Currency currency, double exchangeRate, Date orderDate, String paymentId, Date deliveryDate) {
        this.buyer = buyer;
        this.items = items;
        this.total = total;
        this.currency = currency;
        this.exchangeRate = exchangeRate;
        this.orderDate = orderDate;
        this.paymentId = paymentId;
        this.deliveryDate = deliveryDate;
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

    public double getExchangeRate() {
        return exchangeRate;
    }

    public void setExchangeRate(double exchangeRate) {
        this.exchangeRate = exchangeRate;
    }

    public Date getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(Date orderDate) {
        this.orderDate = orderDate;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }



    public Date getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(Date deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public boolean isAllDelivered(){
        for (Item item : items) {
            if (!item.isDelivered()) {
                return false;
            }
        }
        return true;
    }



}


