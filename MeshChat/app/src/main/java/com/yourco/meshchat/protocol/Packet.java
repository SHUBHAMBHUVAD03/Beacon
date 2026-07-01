package com.yourco.meshchat.protocol;

import java.nio.ByteBuffer;

/**
 * A single unit that travels over the mesh. Fixed header + payload, kept small
 * because BLE payloads are limited.
 *
 * Layout (big-endian):
 *   version      1 byte
 *   type         1 byte   (see MessageType)
 *   ttl          1 byte   hop limit; decremented on each relay
 *   messageId    8 bytes  random; used for de-duplication
 *   senderId     8 bytes  short id derived from sender's public key
 *   recipientId  8 bytes  target id (all zero = broadcast)
 *   payloadLen   2 bytes  length of payload
 *   payload      N bytes  the (encrypted) message
 */
public class Packet {

    public static final byte VERSION = 1;
    public static final int HEADER_SIZE = 1 + 1 + 1 + 8 + 8 + 8 + 2;
    public static final long BROADCAST = 0L;

    public byte version = VERSION;
    public MessageType type;
    public int ttl;
    public long messageId;
    public long senderId;
    public long recipientId;
    public byte[] payload = new byte[0];

    public Packet() {}

    public Packet(MessageType type, int ttl, long messageId,
                  long senderId, long recipientId, byte[] payload) {
        this.type = type;
        this.ttl = ttl;
        this.messageId = messageId;
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.payload = payload != null ? payload : new byte[0];
    }

    public boolean isBroadcast() { return recipientId == BROADCAST; }

    /** Serialize to bytes for sending over BLE. */
    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(HEADER_SIZE + payload.length);
        buf.put(version);
        buf.put(type.code);
        buf.put((byte) (ttl & 0xFF));
        buf.putLong(messageId);
        buf.putLong(senderId);
        buf.putLong(recipientId);
        buf.putShort((short) payload.length);
        buf.put(payload);
        return buf.array();
    }

    /** Parse bytes received over BLE. Returns null if the data is malformed. */
    public static Packet fromBytes(byte[] data) {
        if (data == null || data.length < HEADER_SIZE) return null;
        ByteBuffer buf = ByteBuffer.wrap(data);
        Packet p = new Packet();
        p.version = buf.get();
        p.type = MessageType.from(buf.get());
        p.ttl = buf.get() & 0xFF;
        p.messageId = buf.getLong();
        p.senderId = buf.getLong();
        p.recipientId = buf.getLong();
        int len = buf.getShort() & 0xFFFF;
        if (buf.remaining() < len) return null;
        p.payload = new byte[len];
        buf.get(p.payload);
        return p;
    }

    @Override
    public String toString() {
        return "Packet{" + type + " ttl=" + ttl + " id=" + messageId +
               " from=" + senderId + " to=" + recipientId +
               " len=" + payload.length + "}";
    }
}
