package com.example.tibimarche.data;

import com.example.tibimarche.models.Admin;
import com.example.tibimarche.models.Buyer;
import com.example.tibimarche.models.User;

import java.util.ArrayList;

public class UserRepository {

    private static UserRepository instance;
    private final ArrayList<User> users = new ArrayList<>();
    private int nextId = 1;

    private UserRepository(){
        users.add(new Admin("admin@tibiamarche.ca", "Admin124"));
        users.add(new Buyer("jorge@tibiamarche.ca", "Buyer124"));
    }

    public static UserRepository getInstance(){
        if (instance == null) instance = new UserRepository();
        return instance;
    }

    private void addUser(User user) {
        user.setUid("user-" + nextId);
        nextId++;
        users.add(user);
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

    public User findByUid(String uid) {
        for (User user : users) {
            if (user.getUid().equals(uid)) {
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
    public Buyer registerBuyer(String email, String password){
        if (emailExists(email)){
            return null;
        }
        Buyer buyer = new Buyer(email, password);
        users.add(buyer);
        return buyer;
    }


}
