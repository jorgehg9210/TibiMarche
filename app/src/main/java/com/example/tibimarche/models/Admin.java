package com.example.tibimarche.models;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Role;

import java.util.ArrayList;

public class Admin extends User {

    public Admin(String email, String password){
        super(email, password);
    }

    @Override
    public Role getRole(){
        return Role.ADMIN;
    }



    /*protected Admin(@NonNull String id, @NonNull String email) {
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

    public int getGoldPaid(Item item) {
        return item.getGoldPaid();
    }

    public void setGoldPaid(Item item, int goldPaid) {
        item.setGoldPaid(goldPaid);
    }*/







}
