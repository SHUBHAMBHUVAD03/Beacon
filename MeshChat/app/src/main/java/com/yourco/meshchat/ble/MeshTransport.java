package com.yourco.meshchat.ble;

/**
 * The only thing the mesh layer knows about the radio. Today it is Bluetooth LE;
 * swapping in Wi-Fi Direct or LoRa later just means another implementation of this
 * interface, with no changes to MeshRouter.
 */
public interface MeshTransport {

    interface Listener {
        void onPacketReceived(byte[] data, String peerId);
        void onPeerConnected(String peerId);
        void onPeerDisconnected(String peerId);
    }

    void start();
    void stop();

    /** Send bytes to a single peer. */
    void sendToPeer(String peerId, byte[] data);

    /** Send bytes to every connected peer (used for flooding relays). */
    void broadcast(byte[] data);

    void setListener(Listener listener);
}
