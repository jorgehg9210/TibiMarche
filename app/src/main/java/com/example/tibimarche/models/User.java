package com.example.tibimarche.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Role;

/*
//IMPORT once the FB DB is set up
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
*/


public abstract class User {

    public interface AuthCallback {
        void onSuccess();
        void onError(@NonNull String message);
    }

    private String uid;     // Firebase Authentication UID
    private final String email;        // unique, acts as username
    private final String password;

    /*protected User(String uid, @NonNull String email) {
        this.uid = uid;
        this.email = email;
    }*/

    protected User(String email, String password) {
        this.email = normalizeEmail(email);
        this.password = password;
    }

    // Returns role admin or buyer
    public abstract Role getRole();

    public boolean checkPassword(String typedPassword){
        return password.equals(typedPassword);
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {this.uid = uid;}

    public String getEmail() {
        return email;
    }

    //todo Authentication fuctions

    //todo class methods


}
