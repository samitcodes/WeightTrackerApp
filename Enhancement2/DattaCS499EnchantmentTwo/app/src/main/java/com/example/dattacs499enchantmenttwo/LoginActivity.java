package com.example.dattacs499enchantmenttwo;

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
    Button loginBtn, registerBtn;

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

        // login button click
        loginBtn.setOnClickListener(v -> {
            // get user input and trim whitespace
            String user = usernameEdit.getText().toString().trim();
            String pass = passwordEdit.getText().toString().trim();

            // check if fields are empty
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // check user credentials in the database
            if (db.checkUser(user, pass)) {
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();

                // get the user's ID from the database
                Cursor cursor = db.getUserId(user);
                int userId = -1;
                if (cursor.moveToFirst()) {
                    userId = cursor.getInt(0);
                }
                cursor.close();

                // request notification permission after successful login
                requestNotificationPermission();

                // start MainActivity and pass the user ID
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("USER_ID", userId);
                startActivity(intent);

            } else {
                // show error if login fails
                Toast.makeText(this, "Login failed. User not found.", Toast.LENGTH_SHORT).show();
            }
        });

        // register button click
        registerBtn.setOnClickListener(v -> {
            // get user input and trim whitespace
            String user = usernameEdit.getText().toString().trim();
            String pass = passwordEdit.getText().toString().trim();

            // check if fields are empty
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // attempt to add new user to the database
            if (db.addUser(user, pass)) {
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();
            } else {
                // show error if registration fails
                Toast.makeText(this, "Registration failed. Username may already exist.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // request notification permission
    private void requestNotificationPermission() {
        // only required for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // check if permission is already granted
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                // request permission
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIF_PERMISSION_CODE);
            } else {
                // permission already granted
                Toast.makeText(this, "Notification permission already granted", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // handle permission result
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        // check if the request code matches notification permission request
        if (requestCode == NOTIF_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // permission granted
                Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
            } else {
                // permission denied
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}


