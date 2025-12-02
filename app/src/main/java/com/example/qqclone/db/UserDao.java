package com.example.qqclone.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface UserDao {
    @Insert
    long insert(User user);

    @Query("SELECT * FROM users WHERE account = :account LIMIT 1")
    User findByAccount(String account);

    @Query("SELECT * FROM users WHERE id = :id")
    User findById(long id);

    @Query("SELECT * FROM users")
    List<User> getAll();

    @Update
    void update(User user);
}
