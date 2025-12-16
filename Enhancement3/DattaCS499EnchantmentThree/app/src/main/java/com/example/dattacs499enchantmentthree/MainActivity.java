package com.example.dattacs499enchantmentthree;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

public class MainActivity extends AppCompatActivity {

    // database helper
    DatabaseHelper db;

    // UI components
    GridView gridView;
    EditText dateEdit, weightEdit;
    Button addBtn, predictBtn;
    LineChart weightChart;
    ImageButton settingsBtn;

    // store ids and chart labels
    ArrayList<Integer> weightIds = new ArrayList<>();
    ArrayList<String> dateLabels = new ArrayList<>();

    int userId;
    private final double goalWeight = 200.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // get user id from intent
        userId = getIntent().getIntExtra("USER_ID", -1);
        db = new DatabaseHelper(this);

        // initialize UI components
        gridView = findViewById(R.id.gridView);
        dateEdit = findViewById(R.id.dateEdit);
        weightEdit = findViewById(R.id.weightEdit);
        addBtn = findViewById(R.id.addBtn);
        weightChart = findViewById(R.id.weightChart);
        predictBtn = findViewById(R.id.predictBtn);
        settingsBtn = findViewById(R.id.settingsBtn);

        // add weight button
        addBtn.setOnClickListener(v -> addWeight());

        // predict button opens predictionactivity
        predictBtn.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, PredictionActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        // settings button click (delete account)
        settingsBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Account Settings")
                    .setMessage("Do you want to delete your account? You can recover it later by logging in.")
                    .setPositiveButton("Delete Account", (dialog, which) -> {
                        if (userId != -1) {
                            boolean success = db.softDeleteUser(userId);
                            if (success) {
                                Toast.makeText(MainActivity.this, "Account deleted! You can recover it later.", Toast.LENGTH_SHORT).show();

                                // redirect to login and clear activity stack
                                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            } else {
                                Toast.makeText(MainActivity.this, "Failed to delete account.", Toast.LENGTH_SHORT).show();
                            }
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // grid item click listener for update/delete
        gridView.setOnItemClickListener((parent, view, position, id) -> {
            int weightId = weightIds.get(position);
            showUpdateDeleteDialog(weightId);
        });

        // load data initially
        loadGrid();
    }

    // add weight to db
    private void addWeight() {
        String date = dateEdit.getText().toString().trim();
        String weightStr = weightEdit.getText().toString().trim();

        if (date.isEmpty() || weightStr.isEmpty()) {
            Toast.makeText(this, "Enter both date and weight", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidDate(date)) {
            Toast.makeText(this, "Please enter a valid date (MM/DD/YYYY)", Toast.LENGTH_SHORT).show();
            return;
        }

        double weight;
        try {
            weight = Double.parseDouble(weightStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid weight format", Toast.LENGTH_SHORT).show();
            return;
        }

        if (weight <= 0 || weight > 1000) {
            Toast.makeText(this, "Enter a realistic weight", Toast.LENGTH_SHORT).show();
            return;
        }

        if (db.addWeight(userId, date, weight)) {
            Toast.makeText(this, "Weight added!", Toast.LENGTH_SHORT).show();
            loadGrid();
            checkGoal(weight);
        } else {
            Toast.makeText(this, "Failed to add weight", Toast.LENGTH_SHORT).show();
        }
    }

    // validate mm/dd/yyyy
    private boolean isValidDate(String date) {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");
        sdf.setLenient(false);
        try {
            Date parsedDate = sdf.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    // load gridview and chart
    private void loadGrid() {
        Cursor cursor = db.getWeightsByUser(userId); // only non-deleted weights
        ArrayList<String> data = new ArrayList<>();
        weightIds.clear();
        dateLabels.clear();
        ArrayList<Entry> entries = new ArrayList<>();
        int index = 0;

        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));

            data.add(date + ": " + weight + " lbs");
            weightIds.add(id);
            entries.add(new Entry(index, (float) weight));
            dateLabels.add(date);
            index++;
        }
        cursor.close();

        gridView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, data));

        if (!entries.isEmpty()) {
            LineDataSet dataSet = new LineDataSet(entries, "Weight Progress");
            dataSet.setColor(getResources().getColor(R.color.purple_500));
            dataSet.setValueTextColor(getResources().getColor(R.color.black));
            dataSet.setLineWidth(2f);
            dataSet.setCircleRadius(4f);
            dataSet.setCircleColor(getResources().getColor(R.color.purple_700));
            dataSet.setDrawValues(true);

            LineData lineData = new LineData(dataSet);
            weightChart.setData(lineData);

            XAxis xAxis = weightChart.getXAxis();
            xAxis.setValueFormatter(new IndexAxisValueFormatter(dateLabels));
            xAxis.setGranularity(1f);
            xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
            xAxis.setLabelRotationAngle(-45);

            weightChart.getAxisRight().setEnabled(false);
            weightChart.getDescription().setEnabled(false);
            weightChart.animateX(500);
            weightChart.invalidate();
        }
    }

    // update/delete dialog for weight entries (soft delete)
    private void showUpdateDeleteDialog(int id) {
        View dialogView = getLayoutInflater().inflate(R.layout.update, null);
        EditText editDate = dialogView.findViewById(R.id.editDate);
        EditText editWeight = dialogView.findViewById(R.id.editWeight);

        Cursor cursor = db.getWeightById(id);
        if (cursor.moveToFirst()) {
            editDate.setText(cursor.getString(cursor.getColumnIndexOrThrow("date")));
            editWeight.setText(String.valueOf(cursor.getDouble(cursor.getColumnIndexOrThrow("weight"))));
        }
        cursor.close();

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Update/Delete")
                .setView(dialogView)
                .setPositiveButton("Update", null)
                .setNegativeButton("Delete", (d, which) -> {
                    if (db.softDeleteWeight(id, userId)) {
                        Toast.makeText(this, "Weight entry deleted! You can recover it later.", Toast.LENGTH_SHORT).show();
                        loadGrid();
                    }
                })
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newDate = editDate.getText().toString().trim();
            String newWeightStr = editWeight.getText().toString().trim();

            if (newDate.isEmpty() || newWeightStr.isEmpty()) {
                Toast.makeText(this, "Fields cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidDate(newDate)) {
                Toast.makeText(this, "Please enter a valid date (MM/DD/YYYY)", Toast.LENGTH_SHORT).show();
                return;
            }

            double newWeight;
            try {
                newWeight = Double.parseDouble(newWeightStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid weight format", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newWeight <= 0 || newWeight > 1000) {
                Toast.makeText(this, "Enter a realistic weight", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.updateWeight(id, userId, newDate, newWeight)) {
                Toast.makeText(this, "Updated!", Toast.LENGTH_SHORT).show();
                loadGrid();
                checkGoal(newWeight);
                dialog.dismiss();
            }
        });
    }

    // check if goal is reached
    private void checkGoal(double weight) {
        if (weight <= goalWeight) {
            Toast.makeText(this, "Goal reached! Great job!", Toast.LENGTH_SHORT).show();
        }
    }
}





