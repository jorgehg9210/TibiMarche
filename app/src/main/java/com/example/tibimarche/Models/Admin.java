package com.example.tibimarche.Models;

import androidx.annotation.NonNull;

import java.util.ArrayList;

public class Admin extends User{



    protected Admin(@NonNull String id, @NonNull String email) {
        super(id, email);
        this.items = new ArrayList<Item>();
    }

    private ArrayList<Item> items;

    //Constructors
    public Admin(@NonNull String id, @NonNull String email, ArrayList<Item> items) {
        super(id, email);
        this.items = items;
    }


    //Getters and Setters
    public ArrayList<Item> getItems() {
        return items;
    }

    public void setItems(ArrayList<Item> items) {
        this.items = items;
    }







}
