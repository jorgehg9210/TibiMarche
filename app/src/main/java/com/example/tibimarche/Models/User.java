package com.example.tibimarche.Models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

    private final String id;     // Firebase Authentication UID
    private String email;        // unique, acts as username

    protected User(@NonNull String id, @NonNull String email) {
        this.id = id;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    //todo Authentication fuctions

    //todo class methods


}
