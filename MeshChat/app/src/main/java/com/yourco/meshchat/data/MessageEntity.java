package com.yourco.meshchat.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A chat message stored locally. */
@Entity(tableName = "messages")
public class MessageEntity {

    @PrimaryKey
    @NonNull
    public String id;          // messageId as a string

    public long senderId;
    public String senderName;
    public String body;
    public long timestamp;
    public boolean mine;       // did this device send it?

    public MessageEntity(@NonNull String id, long senderId, String senderName,
                         String body, long timestamp, boolean mine) {
        this.id = id;
        this.senderId = senderId;
        this.senderName = senderName;
        this.body = body;
        this.timestamp = timestamp;
        this.mine = mine;
    }
}
