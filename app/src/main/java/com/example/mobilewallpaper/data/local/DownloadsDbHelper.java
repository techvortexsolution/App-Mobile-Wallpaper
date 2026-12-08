package com.example.mobilewallpaper.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

import com.example.mobilewallpaper.data.model.Wallpaper;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite history of wallpapers the user has downloaded, so the Downloads screen can
 * offer re-apply / re-share / remove. Kept in its own database file so it is
 * independent of the favorites schema and its migrations.
 */
public class DownloadsDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "history.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "downloads";
    private static final String COL_ID = "_id";
    private static final String COL_URL = "image_url";
    private static final String COL_CATEGORY = "category_name";
    private static final String COL_IS_PRO = "is_pro";
    private static final String COL_CREATED = "created_at";

    private static volatile DownloadsDbHelper instance;

    public static synchronized DownloadsDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DownloadsDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DownloadsDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_URL + " TEXT NOT NULL UNIQUE, "
                + COL_CATEGORY + " TEXT, "
                + COL_IS_PRO + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CREATED + " INTEGER NOT NULL DEFAULT 0"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    /** Records a download (or refreshes its timestamp if already present). */
    public void addDownload(@NonNull Wallpaper wallpaper) {
        if (wallpaper.getImageUrl() == null) return;
        ContentValues values = new ContentValues();
        values.put(COL_URL, wallpaper.getImageUrl());
        values.put(COL_CATEGORY, wallpaper.getCategoryName());
        values.put(COL_IS_PRO, wallpaper.isPro() ? 1 : 0);
        values.put(COL_CREATED, System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict(
                TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void remove(String imageUrl) {
        if (imageUrl == null) return;
        getWritableDatabase().delete(TABLE, COL_URL + " = ?", new String[]{imageUrl});
    }

    public int count() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Returns all downloaded wallpapers, newest first. */
    @NonNull
    public List<Wallpaper> getAllDownloads() {
        List<Wallpaper> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                TABLE, null, null, null, null, null, COL_CREATED + " DESC")) {
            int urlIdx = c.getColumnIndexOrThrow(COL_URL);
            int catIdx = c.getColumnIndexOrThrow(COL_CATEGORY);
            int proIdx = c.getColumnIndexOrThrow(COL_IS_PRO);
            while (c.moveToNext()) {
                result.add(new Wallpaper(
                        c.getString(urlIdx),
                        c.getInt(proIdx) == 1,
                        c.getString(catIdx)));
            }
        }
        return result;
    }
}
