package com.yourco.meshchat.mesh;

import com.yourco.meshchat.ble.MeshTransport;
import com.yourco.meshchat.protocol.MessageType;
import com.yourco.meshchat.protocol.Packet;

import java.security.SecureRandom;

/**
 * The brain of the mesh. For every packet that arrives it decides:
 *   - deliver  (it's addressed to me, or it's a broadcast)
 *   - relay    (it's for someone else and still has hops left)
 *   - drop     (already seen)
 *
 * Routing strategy: flooding with a TTL, de-duplicated by SeenCache. It is the
 * simplest thing that reliably works; only optimize if congestion becomes real.
 */
public class MeshRouter implements MeshTransport.Listener {

    /** How many hops a message may travel before it is dropped. */
    public static final int DEFAULT_TTL = 7;

    /** Callback for messages that are meant for this device. */
    public interface Delivery {
        void onMessageForMe(Packet packet, String fromPeer);
    }

    private final MeshTransport transport;
    private final SeenCache seen = new SeenCache();
    private final ForwardQueue forwardQueue = new ForwardQueue();
    private final SecureRandom random = new SecureRandom();
    private final long myId;
    private Delivery delivery;

    public MeshRouter(MeshTransport transport, long myId) {
        this.transport = transport;
        this.myId = myId;
        this.transport.setListener(this);
    }

    public void setDelivery(Delivery delivery) { this.delivery = delivery; }

    public void start() { transport.start(); }
    public void stop() { transport.stop(); }

    /** Send a new chat message into the mesh. */
    public void sendChat(long recipientId, byte[] payload) {
        Packet p = new Packet(
                MessageType.CHAT,
                DEFAULT_TTL,
                random.nextLong(),   // message id
                myId,
                recipientId,
                payload);
        // Mark our own message as seen so we never relay it back to ourselves.
        seen.checkAndAdd(p.messageId);
        transport.broadcast(p.toBytes());
    }

    // ----- MeshTransport.Listener -----

    @Override
    public void onPacketReceived(byte[] data, String peerId) {
        Packet packet = Packet.fromBytes(data);
        if (packet == null) return;                       // malformed, ignore

        if (seen.checkAndAdd(packet.messageId)) return;   // already handled -> stop loop

        boolean forMe = packet.recipientId == myId || packet.isBroadcast();
        if (forMe && delivery != null) {
            delivery.onMessageForMe(packet, peerId);
        }

        if (packet.recipientId != myId) {                 // needs to keep travelling
            packet.ttl -= 1;
            if (packet.ttl > 0) {
                transport.broadcast(packet.toBytes());    // flood to other peers
            }
        }
    }

    @Override
    public void onPeerConnected(String peerId) {
        // A peer reappeared: flush anything we were holding.
        forwardQueue.purgeExpired();
        for (Packet p : forwardQueue.drain()) {
            transport.sendToPeer(peerId, p.toBytes());
        }
    }

    @Override
    public void onPeerDisconnected(String peerId) {
        // No-op with flooding. With targeted routing you'd re-queue here.
    }
}
