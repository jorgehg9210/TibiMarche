package com.example.tibimarche.data;

import com.example.tibimarche.models.Admin;
import com.example.tibimarche.models.Buyer;
import com.example.tibimarche.models.User;

import java.util.ArrayList;

public class UserRepository {

    private static UserRepository instance;
    private final ArrayList<User> users = new ArrayList<>();

    private UserRepository(){
        users.add(new Admin("admin@tibiamarche.ca", "Admin124", "Admin"));
        users.add(new Buyer("jorge@tibiamarche.ca", "Buyer124", "Jorge"));
    }

    public static UserRepository getInstance(){
        if (instance == null) instance = new UserRepository();
        return instance;
    }

    public User findByEmail(String email){
        String wanted = User.normalizeEmail(email);
        for (User user : users){
            if (user.getEmail().equals(wanted)){
                return user;
            }
        }
        return null;
    }

    /* check email is unique */
    public boolean emailExists(String email){
        return findByEmail(email) != null;
    }

    /* Returns user if email and password are correct, if not null*/
    public User login(String email, String password){
        User user = findByEmail(email);
        if (user != null && user.checkPassword(password)) {
            return user;
        }
        return null;
    }

    // new buyer
    public Buyer registerBuyer(String email, String password, String name){
        if (emailExists(email)){
            return null;
        }
        Buyer buyer = new Buyer(email, password, name);
        users.add(buyer);
        return buyer;
    }


}
