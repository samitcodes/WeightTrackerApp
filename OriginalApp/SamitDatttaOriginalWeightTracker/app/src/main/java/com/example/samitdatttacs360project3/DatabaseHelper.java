package com.example.samitdatttacs360project3;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // database name and version
    private static final String DATABASE_NAME = "WeightTracker.db";
    private static final int DATABASE_VERSION = 1;

    // user table and column names
    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USERNAME = "username";
    private static final String COL_PASSWORD = "password";

    // weight table and column names
    private static final String TABLE_WEIGHTS = "weights";
    private static final String COL_WEIGHT_ID = "id";
    private static final String COL_DATE = "date";
    private static final String COL_WEIGHT = "weight";

    // constructor - initializes the database helper
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // called when the database is created for the first time
    @Override
    public void onCreate(SQLiteDatabase db) {
        // create users table
        String createUsers = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME + " TEXT UNIQUE, " +
                COL_PASSWORD + " TEXT)";
        db.execSQL(createUsers);

        // create weights table with foreign key reference to users table
        String createWeights = "CREATE TABLE " + TABLE_WEIGHTS + " (" +
                COL_WEIGHT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                COL_DATE + " TEXT, " +
                COL_WEIGHT + " REAL, " +
                "FOREIGN KEY(user_id) REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + "))";
        db.execSQL(createWeights);
    }

    // called when the database needs to be upgraded
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Drop old tables and recreate them
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_WEIGHTS);
        onCreate(db);
    }

    // user methods

    // adds a new user to the Users table
    public boolean addUser(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME, username);
        cv.put(COL_PASSWORD, password);
        long result = db.insert(TABLE_USERS, null, cv);
        return result != -1;  // returns true if insert was successful
    }

    // checks if a user exists with given username and password (used for login)
    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=?",
                new String[]{username, password},
                null, null, null
        );
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    // retrieves the user ID for a given username
    public Cursor getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT " + COL_USER_ID + " FROM " + TABLE_USERS + " WHERE " + COL_USERNAME + "=?",
                new String[]{username}
        );
    }

    // weight methods

    // inserts a new weight record for a specific user
    public boolean addWeight(int userId, String date, double weight) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put(COL_DATE, date);
        cv.put(COL_WEIGHT, weight);
        long result = db.insert(TABLE_WEIGHTS, null, cv);
        return result != -1;  // returns true if insert was successful
    }

    // retrieves all weight records associated with a given user ID
    public Cursor getWeightsByUser(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_WEIGHTS + " WHERE user_id=?",
                new String[]{String.valueOf(userId)}
        );
    }

    // updates a specific weight record (by ID and user ID)
    public boolean updateWeight(int id, int userId, String date, double weight) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DATE, date);
        cv.put(COL_WEIGHT, weight);
        int result = db.update(
                TABLE_WEIGHTS,
                cv,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;  // returns true if update was successful
    }

    // deletes a specific weight record (by ID and user ID)
    public boolean deleteWeight(int id, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(
                TABLE_WEIGHTS,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;  // returns true if deletion was successful
    }
}

