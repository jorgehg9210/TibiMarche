package com.example.tibimarche.models;

public class Admin extends User{

    public Admin(String email, String password, String name){
        super(email, password, name);
    }

    @Override
    public Role getRole(){
        return Role.ADMIN;
    }
}
