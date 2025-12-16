package com.example.dattacs499enchantmentone;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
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

    // database helper instance for CRUD operations
    DatabaseHelper db;

    // UI components
    GridView gridView; // display list of weight entries
    EditText dateEdit, weightEdit; // input fields for date and weight
    Button addBtn; // button to add new weight
    LineChart weightChart; // chart to visualize weight progress

    //store DB IDs and chart labels
    ArrayList<Integer> weightIds = new ArrayList<>(); // store IDs for update/delete
    ArrayList<String> dateLabels = new ArrayList<>(); // x-axis labels for chart

    int userId; // current user ID passed via Intent
    private final double goalWeight = 200.0; // goal weight

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // get user ID from Intent
        userId = getIntent().getIntExtra("USER_ID", -1);
        db = new DatabaseHelper(this); // initialize database helper

        // initialize UI components
        gridView = findViewById(R.id.gridView);
        dateEdit = findViewById(R.id.dateEdit);
        weightEdit = findViewById(R.id.weightEdit);
        addBtn = findViewById(R.id.addBtn);
        weightChart = findViewById(R.id.weightChart);

        // set up button click listener to add weight
        addBtn.setOnClickListener(v -> addWeight());

        // set item click listener on GridView for update/delete dialog
        gridView.setOnItemClickListener((parent, view, position, id) -> {
            int weightId = weightIds.get(position);
            showUpdateDeleteDialog(weightId);
        });

        // load initial data from DB
        loadGrid();
    }

    // add new weight entry to DB with input validation.
    private void addWeight() {
        String date = dateEdit.getText().toString().trim();
        String weightStr = weightEdit.getText().toString().trim();

        // validate that fields are not empty
        if (date.isEmpty() || weightStr.isEmpty()) {
            Toast.makeText(this, "Enter both date and weight", Toast.LENGTH_SHORT).show();
            return;
        }

        // validate date format (MM/DD/YYYY)
        if (!isValidDate(date)) {
            Toast.makeText(this, "Please enter a valid date (MM/DD/YYYY)", Toast.LENGTH_SHORT).show();
            return;
        }

        double weight;
        try {
            weight = Double.parseDouble(weightStr); // parse weight
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid weight format", Toast.LENGTH_SHORT).show();
            return;
        }

        // validate realistic weight range
        if (weight <= 0 || weight > 1000) {
            Toast.makeText(this, "Enter a realistic weight", Toast.LENGTH_SHORT).show();
            return;
        }

        // insert into database
        if (db.addWeight(userId, date, weight)) {
            Toast.makeText(this, "Weight added!", Toast.LENGTH_SHORT).show();
            loadGrid(); // refresh GridView and chart
            checkGoal(weight); // check if user reached goal
        } else {
            Toast.makeText(this, "Failed to add weight", Toast.LENGTH_SHORT).show();
        }
    }

    // validate date string in MM/dd-yyyy format.
    private boolean isValidDate(String date) {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");
        sdf.setLenient(false); // prevent invalid dates like 13/32/2025
        try {
            Date parsedDate = sdf.parse(date);
            // prevent future dates
            // if (parsedDate.after(new Date())) return false;
            return true;
        } catch (ParseException e) {
            return false;
        }
    }


    // load GridView and chart with user weights from DB.
    private void loadGrid() {
        Cursor cursor = db.getWeightsByUser(userId); // fetch weights
        ArrayList<String> data = new ArrayList<>();
        weightIds.clear();
        dateLabels.clear();
        ArrayList<Entry> entries = new ArrayList<>();
        int index = 0;

        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));

            data.add(date + ": " + weight + " lbs"); // GridView display text
            weightIds.add(id); // store DB ID for update/delete
            entries.add(new Entry(index, (float) weight)); // chart data point
            dateLabels.add(date); // chart X-axis label
            index++;
        }
        cursor.close(); // prevent memory leaks

        // get adapter for GridView
        gridView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, data));

        // plot chart if entries exist
        if (!entries.isEmpty()) {
            LineDataSet dataSet = new LineDataSet(entries, "Weight Progress");
            dataSet.setColor(getResources().getColor(R.color.purple_500));
            dataSet.setValueTextColor(getResources().getColor(R.color.black));
            dataSet.setLineWidth(2f);
            dataSet.setCircleRadius(4f);
            dataSet.setCircleColor(getResources().getColor(R.color.purple_700));
            dataSet.setDrawValues(true); // show values above points

            LineData lineData = new LineData(dataSet);
            weightChart.setData(lineData);

            XAxis xAxis = weightChart.getXAxis();
            xAxis.setValueFormatter(new IndexAxisValueFormatter(dateLabels));
            xAxis.setGranularity(1f);
            xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
            xAxis.setLabelRotationAngle(-45); // rotate labels for readability

            weightChart.getAxisRight().setEnabled(false); // hide right axis
            weightChart.getDescription().setEnabled(false); // remove description text
            weightChart.animateX(500); // smooth animation
            weightChart.invalidate(); // refresh chart
        }
    }

    // show dialog to update or delete a weight entry.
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
                .setPositiveButton("Update", null) // override later to prevent auto-dismiss
                .setNegativeButton("Delete", (d, which) -> {
                    if (db.deleteWeight(id, userId)) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        loadGrid();
                    }
                })
                .create();

        dialog.show();

        // override positive button to prevent auto-dismiss on validation failure
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newDate = editDate.getText().toString().trim();
            String newWeightStr = editWeight.getText().toString().trim();

            // validate input
            if (newDate.isEmpty() || newWeightStr.isEmpty()) {
                Toast.makeText(this, "Fields cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidDate(newDate)) {
                Toast.makeText(this, "Please enter a valid date (MM-DD-YYYY)", Toast.LENGTH_SHORT).show();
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
                Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                loadGrid();
                checkGoal(newWeight);
                dialog.dismiss(); // only dismiss after successful update
            }
        });
    }

    // check if weight goal is reached and notify user.
    private void checkGoal(double weight) {
        if (weight <= goalWeight) {
            Toast.makeText(this, "Goal reached! Great job!", Toast.LENGTH_SHORT).show();
        }
    }
}


