package com.yourco.meshchat.protocol;

/** Kinds of packets that travel across the mesh. */
public enum MessageType {
    CHAT((byte) 1),      // a chat message
    ACK((byte) 2),       // delivery acknowledgement
    ANNOUNCE((byte) 3);  // presence / "I'm here"

    public final byte code;

    MessageType(byte code) { this.code = code; }

    public static MessageType from(byte code) {
        for (MessageType t : values()) {
            if (t.code == code) return t;
        }
        throw new IllegalArgumentException("Unknown message type: " + code);
    }
}
