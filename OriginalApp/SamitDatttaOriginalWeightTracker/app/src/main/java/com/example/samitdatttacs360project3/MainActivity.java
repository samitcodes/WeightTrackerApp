package com.example.samitdatttacs360project3;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    // database helper instance
    DatabaseHelper db;

    // UI elements
    GridView gridView;
    EditText dateEdit, weightEdit;
    Button addBtn, smsNotifBtn;

    // list to keep track of weight record IDs for updates/deletes
    ArrayList<Integer> weightIds = new ArrayList<>();

    int userId;  // current logged-in user's ID

    private final double goalWeight = 200.0; // example weight goal
    private static final String CHANNEL_ID = "sms_channel"; // notification channel ID

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // get user ID passed from LoginActivity
        userId = getIntent().getIntExtra("USER_ID", -1);

        // initialize database helper
        db = new DatabaseHelper(this);

        // initialize UI components
        gridView = findViewById(R.id.gridView);
        dateEdit = findViewById(R.id.dateEdit);
        weightEdit = findViewById(R.id.weightEdit);
        addBtn = findViewById(R.id.addBtn);
        smsNotifBtn = findViewById(R.id.smsNotifBtn);

        // listener for adding a new weight entry
        addBtn.setOnClickListener(v -> addWeight());

        // listener for sending a simulated SMS/notification
        smsNotifBtn.setOnClickListener(v -> promptForNotifications());

        // listener for clicking a grid item to update/delete a weight entry
        gridView.setOnItemClickListener((parent, view, position, id) -> {
            int weightId = weightIds.get(position);
            showUpdateDeleteDialog(weightId);
        });

        // load existing weight records into the grid
        loadGrid();
    }

    // add weight
    private void addWeight() {
        String date = dateEdit.getText().toString();
        String weightStr = weightEdit.getText().toString();

        if (date.isEmpty() || weightStr.isEmpty()) {
            Toast.makeText(this, "Enter both date and weight", Toast.LENGTH_SHORT).show();
            return;
        }

        double weight = Double.parseDouble(weightStr);

        // add weight to database
        if (db.addWeight(userId, date, weight)) {
            Toast.makeText(this, "Weight added!", Toast.LENGTH_SHORT).show();
            loadGrid();          // refresh grid
            checkGoal(weight);   // check if weight meets goal
        } else {
            Toast.makeText(this, "Failed to add weight", Toast.LENGTH_SHORT).show();
        }
    }

    // load grid
    private void loadGrid() {
        Cursor cursor = db.getWeightsByUser(userId);
        ArrayList<String> data = new ArrayList<>();
        weightIds.clear();

        // iterate through all weight records for the user
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));

            // format data for display in GridView
            data.add(date + ": " + weight + " lbs");
            weightIds.add(id);
        }
        cursor.close();

        // populate GridView with data
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, data);
        gridView.setAdapter(adapter);
    }

    // update/delete dialog
    private void showUpdateDeleteDialog(int id) {
        View dialogView = getLayoutInflater().inflate(R.layout.update, null);
        EditText editDate = dialogView.findViewById(R.id.editDate);
        EditText editWeight = dialogView.findViewById(R.id.editWeight);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Update/Delete")
                .setView(dialogView)
                .setPositiveButton("Update", (d, which) -> {
                    String newDate = editDate.getText().toString();
                    double newWeight = Double.parseDouble(editWeight.getText().toString());

                    // update the weight entry
                    if (db.updateWeight(id, userId, newDate, newWeight)) {
                        Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                        loadGrid();
                        checkGoal(newWeight); // check goal after update
                    }
                })
                .setNegativeButton("Delete", (d, which) -> {
                    // delete the weight entry
                    if (db.deleteWeight(id, userId)) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        loadGrid();
                    }
                })
                .create();

        dialog.show();
    }

    // check weight goal
    private void checkGoal(double weight) {
        if (weight <= goalWeight) {
            Toast.makeText(this, "Goal reached! Great job!", Toast.LENGTH_SHORT).show();
        }
    }

    // prompt for notifications
    private void promptForNotifications() {
        new AlertDialog.Builder(this)
                .setTitle("A superstar in the making!")
                .setMessage("Can Weight Tracker send you notifications?")
                .setPositiveButton("Yes", (dialog, which) -> showSmsNotification())
                .setNegativeButton("No", (dialog, which) ->
                        Toast.makeText(this, "Oooh feisty, self-determination!", Toast.LENGTH_SHORT).show())
                .show();
    }

    // show simulated SMS notification
    private void showSmsNotification() {
        // create notification channel for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "SMS Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Simulated SMS notifications for Weight Tracker");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        // create notification intent
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        );

        // build the notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle("Welcome Message")
                .setContentText("Welcome to the Weight Tracker! Let’s get you started.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Welcome to the Weight Tracker! Let's get you started on your journey!"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        // show the notification
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.notify(101, builder.build());

        Toast.makeText(this, "Hooray! Reminders!", Toast.LENGTH_SHORT).show();
    }
}
