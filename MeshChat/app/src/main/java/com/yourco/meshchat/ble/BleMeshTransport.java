package com.yourco.meshchat.ble;

import android.content.Context;

/**
 * Combines the peripheral (BleServer) and central (BleScanner) sides into the single
 * MeshTransport the router uses. Running BOTH at once is what makes this a mesh: every
 * device can be found by peers and can reach out to peers, so messages can hop.
 */
public class BleMeshTransport implements MeshTransport {

    private final BleServer server;
    private final BleScanner scanner;
    private Listener listener;

    public BleMeshTransport(Context context) {
        this.server = new BleServer(context);
        this.scanner = new BleScanner(context);

        // Inbound packets arrive on the peripheral (server) side.
        this.server.setCallback(new BleServer.Callback() {
            @Override public void onPacketFromPeer(byte[] data, String peerId) {
                if (listener != null) listener.onPacketReceived(data, peerId);
            }
            @Override public void onPeerConnected(String peerId) {
                if (listener != null) listener.onPeerConnected(peerId);
            }
            @Override public void onPeerDisconnected(String peerId) {
                if (listener != null) listener.onPeerDisconnected(peerId);
            }
        });

        // Outbound connections are made on the central (scanner) side.
        this.scanner.setCallback(new BleScanner.Callback() {
            @Override public void onPeerConnected(String peerId) {
                if (listener != null) listener.onPeerConnected(peerId);
            }
            @Override public void onPeerDisconnected(String peerId) {
                if (listener != null) listener.onPeerDisconnected(peerId);
            }
        });
    }

    @Override public void start() { server.start(); scanner.start(); }
    @Override public void stop() { scanner.stop(); server.stop(); }

    @Override public void sendToPeer(String peerId, byte[] data) {
        scanner.sendToPeer(peerId, data);
    }

    @Override public void broadcast(byte[] data) {
        scanner.broadcast(data);
    }

    @Override public void setListener(Listener listener) { this.listener = listener; }
}
