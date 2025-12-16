package com.example.dattacs499enchantmentthree;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // database info
    private static final String DATABASE_NAME = "WeightTracker.db";
    private static final int DATABASE_VERSION = 2; // incremented because we added is_deleted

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

    @Override
    public void onCreate(SQLiteDatabase db) {
        // create users table
        String createUsers = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME + " TEXT UNIQUE, " +
                COL_PASSWORD + " TEXT, " +
                "is_deleted INTEGER DEFAULT 0)";  // soft delete flag
        db.execSQL(createUsers);

        // create weights table
        String createWeights = "CREATE TABLE " + TABLE_WEIGHTS + " (" +
                COL_WEIGHT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                COL_DATE + " TEXT, " +
                COL_WEIGHT + " REAL, " +
                "is_deleted INTEGER DEFAULT 0, " +  // soft delete flag
                "FOREIGN KEY(user_id) REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + "))";
        db.execSQL(createWeights);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // add is_deleted column if upgrading from version 1
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN is_deleted INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_WEIGHTS + " ADD COLUMN is_deleted INTEGER DEFAULT 0");
        }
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

    // check user login (only active users)
    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=? AND is_deleted=0",
                new String[]{username, password},
                null, null, null
        );
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    // get user id by username (only active)
    public Cursor getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT " + COL_USER_ID + " FROM " + TABLE_USERS + " WHERE " + COL_USERNAME + "=? AND is_deleted=0",
                new String[]{username}
        );
    }

    // soft delete a user (mark as deleted)
    public boolean softDeleteUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_deleted", 1);
        int result = db.update(
                TABLE_USERS,
                cv,
                COL_USER_ID + "=?",
                new String[]{String.valueOf(userId)}
        );
        return result > 0;
    }

    // reactivate a deleted user
    public boolean reactivateUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_deleted", 0);
        int result = db.update(
                TABLE_USERS,
                cv,
                COL_USER_ID + "=?",
                new String[]{String.valueOf(userId)}
        );
        return result > 0;
    }

    // get all deleted users
    public Cursor getDeletedUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_USERS + " WHERE is_deleted=1",
                null
        );
    }

    // weight methods

    // add a new weight
    public boolean addWeight(int userId, String date, double weight) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put(COL_DATE, date);
        cv.put(COL_WEIGHT, weight);
        long result = db.insert(TABLE_WEIGHTS, null, cv);
        return result != -1;
    }

    // get all active weights for a user
    public Cursor getWeightsByUser(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_WEIGHTS + " WHERE user_id=? AND is_deleted=0",
                new String[]{String.valueOf(userId)}
        );
    }

    // get a single weight by id
    public Cursor getWeightById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(
                TABLE_WEIGHTS,
                null,
                "id=?",
                new String[]{String.valueOf(id)},
                null, null, null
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

    // soft delete a weight
    public boolean softDeleteWeight(int id, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_deleted", 1);
        int result = db.update(
                TABLE_WEIGHTS,
                cv,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;
    }

    // recover a deleted weight
    public boolean recoverWeight(int id, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_deleted", 0);
        int result = db.update(
                TABLE_WEIGHTS,
                cv,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;
    }

    // get deleted weights
    public Cursor getDeletedWeights(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_WEIGHTS + " WHERE user_id=? AND is_deleted=1",
                new String[]{String.valueOf(userId)}
        );
    }

    // permanently delete a weight
    public boolean permanentDeleteWeight(int id, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(
                TABLE_WEIGHTS,
                "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(userId)}
        );
        return result > 0;
    }
}


