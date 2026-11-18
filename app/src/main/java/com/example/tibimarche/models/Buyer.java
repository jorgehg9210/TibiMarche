package com.example.tibimarche.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

public class Buyer extends User {

    public Buyer(String email, String password) {
        super(email, password);
    }

    @Override
    public Role getRole() {
        return Role.BUYER;
    }

    /*
    protected Buyer(@NonNull String id, @NonNull String email) {
        super(id, email);
    }
    */

    /*private Currency currency;
    private Cart cart;
    private List<Order> orders = new ArrayList<>();


    //Constructor, CAD by default
    public Buyer(@NonNull String id, @NonNull String email) {
        super(id, email);
        this.currency = Currency.CAD;
    }

    //Constructor, other currency
    public Buyer(@NonNull String id, @NonNull String email, Currency currency) {
        super(id, email);
        this.currency = currency;
    }

    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency)
    {
        if (currency == null)
        {
            throw new IllegalArgumentException("Currency is required.");
        }
        this.currency = currency;
    }

    public double convertPrice(double priceCAD)
    {
        return currency.convertFromCAD(priceCAD);
    }



    public Cart getCart() {
        return cart;
    }

    public void setCart(Cart cart) {
        this.cart = cart;
    }

    public void clearCart(){
         this.cart.clearCart();
    }

    public List<Order> getOrders() {
        return orders;
    }


    public Order getOrder(int id){

        for(Order order : orders){
            if(order.getId() == id){
                return order;
            }
        }
        return null;
    }

    public void addOrder(Order order){
        this.orders.add(order);
    }
*/


}
