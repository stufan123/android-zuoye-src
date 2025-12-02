package com.example.qqclone.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class Message {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long conversationId;
    public long fromUserId;
    public long toUserId;
    public long timestamp;
    public int type; // 0=text,1=image,2=video,3=file
    public String content;

    public Message(long conversationId, long fromUserId, long toUserId, int type, String content, long timestamp) {
        this.conversationId = conversationId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.type = type;
        this.content = content;
        this.timestamp = timestamp;
    }
}
