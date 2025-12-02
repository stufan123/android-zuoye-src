package com.example.qqclone.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceUtil {
    private static final String PREFS = "qqclone_prefs";
    private static final String KEY_REMEMBER = "remember";
    private static final String KEY_ACCOUNT = "account";
    private static final String KEY_PASSWORD = "password";
    private SharedPreferences prefs;

    public PreferenceUtil(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveLogin(String account, String password, boolean remember) {
        SharedPreferences.Editor e = prefs.edit();
        e.putBoolean(KEY_REMEMBER, remember);
        if (remember) {
            e.putString(KEY_ACCOUNT, account);
            e.putString(KEY_PASSWORD, password);
        } else {
            e.remove(KEY_ACCOUNT);
            e.remove(KEY_PASSWORD);
        }
        e.apply();
    }

    public boolean isRemember() {
        return prefs.getBoolean(KEY_REMEMBER, false);
    }

    public String getSavedAccount() {
        return prefs.getString(KEY_ACCOUNT, "");
    }

    public String getSavedPassword() {
        return prefs.getString(KEY_PASSWORD, "");
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
