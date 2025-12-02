package com.example.qqclone.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface MessageDao {
    @Insert
    long insert(Message msg);

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    List<Message> getMessagesForConversation(long convId);

    @Query("SELECT * FROM messages WHERE (fromUserId = :userId OR toUserId = :userId) ORDER BY timestamp DESC")
    List<Message> getRecentMessagesForUser(long userId);

    @Query("SELECT conversationId FROM messages WHERE fromUserId = :userId OR toUserId = :userId GROUP BY conversationId ORDER BY MAX(timestamp) DESC")
    List<Long> getConversationIdsForUser(long userId);

    @Delete
    void delete(Message message);

    @Update
    void update(Message message);
}
