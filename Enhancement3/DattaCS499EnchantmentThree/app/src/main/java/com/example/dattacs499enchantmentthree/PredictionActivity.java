package com.example.dattacs499enchantmentthree;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

// LocalDate don't work under SDK 26, so I improvised and included the SimpleDataFormat, Calendar, Date and ParseException
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Random;

public class PredictionActivity extends AppCompatActivity {

    private TextView predictionText;
    private LineChart predictionChart;
    private Button btnGoBack;
    private DatabaseHelper db;
    private int userId;

    // number of days included in the moving average window
    private final int MOVING_WINDOW = 7;

    // maximum allowed daily weight change to prevent unrealistic spikes
    private final float MAX_DAILY_CHANGE = 0.5f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prediction);

        // UI references
        predictionText = findViewById(R.id.predictionText);
        predictionChart = findViewById(R.id.predictionChart);
        btnGoBack = findViewById(R.id.btnGoBack);

        db = new DatabaseHelper(this);

        // get the user id sent from the previous activity
        userId = getIntent().getIntExtra("USER_ID", -1);

        // back button animation + finish activity
        btnGoBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        // if user id is valid, load predictions
        if (userId != -1) {
            showPrediction();
        } else {
            Toast.makeText(this, "user not found", Toast.LENGTH_SHORT).show();
        }
    }

    // loads weight data, calculates prediction, and displays a chart.

    private void showPrediction() {

        Cursor cursor = db.getWeightsByUser(userId);
        ArrayList<Float> weights = new ArrayList<>();
        ArrayList<String> dateLabels = new ArrayList<>();

        // load all user weights + dates from database
        while (cursor.moveToNext()) {
            float weight = cursor.getFloat(cursor.getColumnIndexOrThrow("weight"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            weights.add(weight);
            dateLabels.add(date);
        }
        cursor.close();

        // need at least 2 data points to predict a trend
        if (weights.size() < 2) {
            Toast.makeText(this, "not enough data to predict", Toast.LENGTH_SHORT).show();
            return;
        }

        // calculate this week average

        int weekLength = Math.min(MOVING_WINDOW, weights.size());
        float thisWeekAvg = 0;

        for (int i = weights.size() - weekLength; i < weights.size(); i++) {
            thisWeekAvg += weights.get(i);
        }
        thisWeekAvg /= weekLength;

        // calculate daily slope

        float totalChange = 0;

        for (int i = weights.size() - weekLength; i < weights.size() - 1; i++) {

            // difference between consecutive weight entries
            float dailyChange = weights.get(i + 1) - weights.get(i);

            // clamp unrealistic jumps (+/- 0.5 lb)
            dailyChange = Math.max(Math.min(dailyChange, MAX_DAILY_CHANGE), -MAX_DAILY_CHANGE);

            totalChange += dailyChange;
        }

        // average daily change
        float dailySlope = totalChange / (weekLength - 1);

        // predict average weight after 7 days
        float nextWeekAvg = thisWeekAvg + dailySlope * 7;

        // set prediction message
        String message = "this week you averaged " + String.format("%.1f", thisWeekAvg) +
                " lbs. based on your trend, next week you are likely to hit " +
                String.format("%.1f", nextWeekAvg) + " lbs.";
        predictionText.setText(message);

        // set up chart data

        ArrayList<Entry> actualEntries = new ArrayList<>();
        ArrayList<Entry> predictedEntries = new ArrayList<>();
        ArrayList<String> chartLabels = new ArrayList<>();

        // last known weight
        float lastWeight = weights.get(weights.size() - 1);

        // add historical weight entries
        for (int i = 0; i < weights.size(); i++) {
            actualEntries.add(new Entry(i, weights.get(i)));
            chartLabels.add(dateLabels.get(i));
        }

        // generate 7-day prediction with actual future dates

        // formatter for mm/dd/yyyy
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");

        // get last actual date
        Date lastDate = null;
        try {
            lastDate = sdf.parse(dateLabels.get(dateLabels.size() - 1));
        } catch (ParseException e) {
            e.printStackTrace();
            lastDate = new Date(); // fallback to today
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(lastDate);

        Random random = new Random();
        float fluctuationRange = 0.5f; //    (+/- 0.5 lbs) wiggle for more realistic predicted weight data

        for (int i = 1; i <= 7; i++) {

            // apply slope trend
            lastWeight += dailySlope;

            // add natural daily fluctuation
            float noise = (random.nextFloat() * 2 - 1) * fluctuationRange;
            float predictedWeight = lastWeight + noise;

            // add predicted point
            predictedEntries.add(new Entry(weights.size() - 1 + i, predictedWeight));

            // calculate real future date
            calendar.add(Calendar.DATE, 1);
            String nextDateStr = sdf.format(calendar.getTime());

            // add formatted future date label
            chartLabels.add(nextDateStr);
        }

        // create datasets

        LineDataSet actualSet = new LineDataSet(actualEntries, "actual weight");
        actualSet.setColor(getResources().getColor(R.color.blueActual));
        actualSet.setCircleColor(getResources().getColor(R.color.blueActual));
        actualSet.setLineWidth(2f);
        actualSet.setCircleRadius(4f);
        actualSet.setDrawValues(false);

        LineDataSet predictedSet = new LineDataSet(predictedEntries, "predicted trend");
        predictedSet.setColor(getResources().getColor(R.color.greenPredicted));
        predictedSet.enableDashedLine(10f, 5f, 0f);
        predictedSet.setLineWidth(2f);
        predictedSet.setCircleRadius(3f);
        predictedSet.setDrawValues(false);

        // combine datasets
        LineData lineData = new LineData(actualSet, predictedSet);
        predictionChart.setData(lineData);

        // x-axis formatting
        predictionChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(chartLabels));
        predictionChart.getXAxis().setGranularity(1f);
        predictionChart.getXAxis().setLabelRotationAngle(-45);

        // right axis disabled
        predictionChart.getAxisRight().setEnabled(false);

        // clean ui
        predictionChart.getDescription().setEnabled(false);
        predictionChart.animateX(500);
        predictionChart.invalidate();

        // legend styling
        Legend legend = predictionChart.getLegend();
        legend.setTextSize(12f);
        legend.setForm(Legend.LegendForm.LINE);
    }
}









