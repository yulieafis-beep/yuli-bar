package com.yulibar.module;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import java.util.Map;

public class ConfigProvider extends ContentProvider {

    public static final String AUTHORITY = "com.yulibar.module.config";
    public static final Uri URI_CONFIG = Uri.parse("content://" + AUTHORITY);
    public static final Uri URI_CHANGED = Uri.parse("content://" + AUTHORITY + "/changed");
    private static final String PREFS = "yulibar_prefs";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        SharedPreferences sp = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if ("get".equals(method)) {
            Bundle out = new Bundle();
            for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                Object v = e.getValue();
                if (v instanceof Boolean) out.putBoolean(e.getKey(), (Boolean) v);
                else if (v instanceof Integer) out.putInt(e.getKey(), (Integer) v);
                else if (v != null) out.putString(e.getKey(), String.valueOf(v));
            }
            return out;
        } else if ("set".equals(method)) {
            SharedPreferences.Editor ed = sp.edit();
            if (extras != null) {
                for (String k : extras.keySet()) {
                    Object v = extras.get(k);
                    if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                    else if (v instanceof Integer) ed.putInt(k, (Integer) v);
                    else if (v != null) ed.putString(k, String.valueOf(v));
                }
            }
            ed.apply();
            getContext().getContentResolver().notifyChange(URI_CHANGED, null);
            return Bundle.EMPTY;
        }
        return super.call(method, arg, extras);
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
