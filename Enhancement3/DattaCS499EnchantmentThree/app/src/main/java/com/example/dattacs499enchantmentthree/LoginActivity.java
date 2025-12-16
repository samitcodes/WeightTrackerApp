package com.example.dattacs499enchantmentthree;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class LoginActivity extends AppCompatActivity {

    // request code for notification permission
    private static final int NOTIF_PERMISSION_CODE = 101;

    // database helper instance
    DatabaseHelper db;

    // UI elements
    EditText usernameEdit, passwordEdit;
    Button loginBtn, registerBtn, recoverBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // initialize database helper
        db = new DatabaseHelper(this);

        // initialize UI components
        usernameEdit = findViewById(R.id.username);
        passwordEdit = findViewById(R.id.password);
        loginBtn = findViewById(R.id.loginBtn);
        registerBtn = findViewById(R.id.registerBtn);
        recoverBtn = findViewById(R.id.recoverBtn);

        // login button
        loginBtn.setOnClickListener(v -> {
            String user = usernameEdit.getText().toString().trim();
            String pass = passwordEdit.getText().toString().trim();

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.checkUser(user, pass)) {
                // normal login success
                Cursor cursor = db.getUserId(user);
                int userId = -1;
                if (cursor.moveToFirst()) {
                    userId = cursor.getInt(0);
                }
                cursor.close();

                requestNotificationPermission();

                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("USER_ID", userId);
                startActivity(intent);
                finish(); // close loginactivity
            } else {
                // check if account is deleted
                boolean deletedFound = false;
                Cursor deletedCursor = db.getDeletedUsers();
                if (deletedCursor.moveToFirst()) {
                    do {
                        String deletedUser = deletedCursor.getString(deletedCursor.getColumnIndexOrThrow("username"));
                        if (deletedUser.equals(user)) {
                            deletedFound = true;
                            break;
                        }
                    } while (deletedCursor.moveToNext());
                }
                deletedCursor.close();

                if (deletedFound) {
                    Toast.makeText(this, "This account is deactivated. Please recover your account first.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Login failed. User not found.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // register button
        registerBtn.setOnClickListener(v -> {
            String user = usernameEdit.getText().toString().trim();
            String pass = passwordEdit.getText().toString().trim();

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.addUser(user, pass)) {
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Registration failed. Username may already exist.", Toast.LENGTH_SHORT).show();
            }
        });

        // recover button
        recoverBtn.setOnClickListener(v -> {
            String user = usernameEdit.getText().toString().trim();
            String pass = passwordEdit.getText().toString().trim();

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter username and password to recover account", Toast.LENGTH_SHORT).show();
                return;
            }

            // check if deleted account matches username & password
            Cursor cursor = db.getDeletedUsers();
            boolean found = false;
            int userId = -1;

            if (cursor.moveToFirst()) {
                do {
                    String deletedUser = cursor.getString(cursor.getColumnIndexOrThrow("username"));
                    String deletedPass = cursor.getString(cursor.getColumnIndexOrThrow("password"));

                    if (deletedUser.equals(user) && deletedPass.equals(pass)) {
                        userId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                        found = true;
                        break;
                    }
                } while (cursor.moveToNext());
            }
            cursor.close();

            if (found) {
                boolean success = db.reactivateUser(userId);
                if (success) {
                    Toast.makeText(this, "Account recovered! Logging in...", Toast.LENGTH_SHORT).show();

                    // request notification permission
                    requestNotificationPermission();

                    // automatically log in and go to mainactivity
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.putExtra("USER_ID", userId);
                    startActivity(intent);
                    finish(); // close loginactivity
                } else {
                    Toast.makeText(this, "Failed to recover account.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "No deleted account found with that username and password.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // notification permission=
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIF_PERMISSION_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIF_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}





