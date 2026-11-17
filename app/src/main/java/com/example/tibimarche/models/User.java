package com.example.tibimarche.models;

import java.io.StringBufferInputStream;

public abstract class User {

    private final String email;
    private final String password;
    private final String name;

    protected User(String email, String password, String name){
        this.email = normalizeEmail(email);
        this.password = password;
        this.name = name;
    }

    public abstract Role getRole();

    public boolean checkPassword(String typedPassword){
        return password.equals(typedPassword);
    }

    public static String normalizeEmail(String email){
        return email == null ? "" : email.trim().toLowerCase();
    }

    public String getEmail(){ return email;}
    public String getName(){ return name;}

}
