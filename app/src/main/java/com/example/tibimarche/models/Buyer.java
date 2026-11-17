package com.example.tibimarche.models;

public class Buyer extends User {

    public Buyer(String email, String password, String name){
        super(email, password, name);
    }

    @Override
    public Role getRole(){
        return Role.BUYER;
    }
}
