package com.example.qqclone.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String account;
    public String password;
    public String avatarUri;
    public String signature;

    public User(String account, String password) {
        this.account = account;
        this.password = password;
    }
}
