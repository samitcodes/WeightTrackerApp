package com.example.dattacs499enchantmenttwo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // database name and version
    private static final String DATABASE_NAME = "WeightTracker.db";
    private static final int DATABASE_VERSION = 1;

    // users table
    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USERNAME = "username";
    private static final String COL_PASSWORD = "password";

    // weights table
    private static final String TABLE_WEIGHTS = "weights";
    private static final String COL_WEIGHT_ID = "id";
    private static final String COL_DATE = "date";
    private static final String COL_WEIGHT = "weight";

    // constructor
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // called when DB is first created
    @Override
    public void onCreate(SQLiteDatabase db) {
        // create Users table
        String createUsers = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME + " TEXT UNIQUE, " +
                COL_PASSWORD + " TEXT)";
        db.execSQL(createUsers);

        // create weights table with foreign key to users
        String createWeights = "CREATE TABLE " + TABLE_WEIGHTS + " (" +
                COL_WEIGHT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                COL_DATE + " TEXT, " +
                COL_WEIGHT + " REAL, " +
                "FOREIGN KEY(user_id) REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + "))";
        db.execSQL(createWeights);
    }

    // called when DB is upgraded
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_WEIGHTS);
        onCreate(db);
    }

    // user methods

    // add a new user
    public boolean addUser(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME, username);
        cv.put(COL_PASSWORD, password);
        long result = db.insert(TABLE_USERS, null, cv);
        return result != -1;
    }

    // check if user exists (login)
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

    // get user ID by username
    public Cursor getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT " + COL_USER_ID + " FROM " + TABLE_USERS + " WHERE " + COL_USERNAME + "=?",
                new String[]{username}
        );
    }

    // weight methods

    // add a new weight record
    public boolean addWeight(int userId, String date, double weight) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put(COL_DATE, date);
        cv.put(COL_WEIGHT, weight);
        long result = db.insert(TABLE_WEIGHTS, null, cv);
        return result != -1;
    }

    // get all weights for a user
    public Cursor getWeightsByUser(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_WEIGHTS + " WHERE user_id=?",
                new String[]{String.valueOf(userId)}
        );
    }

    // get a single weight record by its ID
    public Cursor getWeightById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(
                TABLE_WEIGHTS,            // table name
                null,                     // all columns
                "id = ?",                 // WHERE clause
                new String[]{String.valueOf(id)}, // arguments
                null, null, null          // groupBy, having, orderBy
        );
    }

    // update a weight record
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
        return result > 0;
    }

    // delete a weight record
    public boolean deleteWeight(int id, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(
                TABLE_WEIGHTS,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;
    }
}
