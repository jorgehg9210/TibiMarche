package com.example.tibimarche.data;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Admin;
import com.example.tibimarche.models.Buyer;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Accounts with Firebase.
 *  - Firebase Authentication: email + password (and makes sure each email is used only once)
 *  - Realtime Database "users/{uid}": the profile with the email and the role (ADMIN or BUYER)
 *
 * Database structure:
 *   users
 *     └── {uid}
 *           ├── email:     "jorge@tibimarche.ca"
 *           ├── role:      "BUYER"
 *           └── createdAt: 1763425000000
 *
 * Firebase answers over the internet, so results come back later through a callback.
 */
public class UserRepository {

    /** Result of login / register. */
    public interface AuthCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    /** Result of actions that return nothing (e.g. password reset email). */
    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private static UserRepository instance;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");

    private UserRepository() { }

    public static UserRepository getInstance() {
        if (instance == null) instance = new UserRepository();
        return instance;
    }

    /** Checks email + password with Firebase, then reads the role from the database. */
    public void login(String email, String password, AuthCallback callback) {
        auth.signInWithEmailAndPassword(User.normalizeEmail(email), password)
                .addOnSuccessListener(result -> loadProfile(result.getUser().getUid(), callback))
                .addOnFailureListener(e -> callback.onError(messageFor(e)));
    }

    /** Creates the account in Firebase Authentication, then saves its profile as BUYER. */
    public void registerBuyer(String email, String password, AuthCallback callback) {
        String cleanEmail = User.normalizeEmail(email);

        auth.createUserWithEmailAndPassword(cleanEmail, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();

                    Map<String, Object> profile = new HashMap<>();
                    profile.put("email", cleanEmail);
                    profile.put("role", Role.BUYER.name());
                    profile.put("createdAt", ServerValue.TIMESTAMP);

                    usersRef.child(uid).setValue(profile)
                            .addOnSuccessListener(v -> callback.onSuccess(new Buyer(uid, cleanEmail)))
                            .addOnFailureListener(e -> callback.onError(messageFor(e)));
                })
                .addOnFailureListener(e -> callback.onError(messageFor(e)));
    }

    /** "Forgot password?": Firebase sends the reset email for us. */
    public void sendPasswordReset(String email, SimpleCallback callback) {
        auth.sendPasswordResetEmail(User.normalizeEmail(email))
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(messageFor(e)));
    }

    public void logout() {
        auth.signOut();
    }

    /** Reads users/{uid} once and builds an Admin or a Buyer from its role. */
    private void loadProfile(String uid, AuthCallback callback) {
        usersRef.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    auth.signOut();
                    callback.onError("This account has no profile. Contact the administrator.");
                    return;
                }
                String email = snapshot.child("email").getValue(String.class);
                String role = snapshot.child("role").getValue(String.class);

                User user;
                if (Role.ADMIN.name().equals(role)) {
                    user = new Admin(uid, email);
                } else {
                    user = new Buyer(uid, email);
                }
                callback.onSuccess(user);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                auth.signOut();
                callback.onError("Could not read your profile: " + error.getMessage());
            }
        });
    }

    /** Turns Firebase errors into messages a user understands. */
    private static String messageFor(Exception e) {
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Password must have at least 6 characters";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException
                || e instanceof FirebaseAuthInvalidUserException) {
            return "Wrong email or password";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "An account with this email already exists";
        }
        if (e instanceof FirebaseNetworkException) {
            return "No internet connection. Try again.";
        }
        return "Something went wrong: " + e.getMessage();
    }
}