package com.yourco.meshchat.ble;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.os.ParcelUuid;
import android.util.Log;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CENTRAL side of the dual role. Scans for peers advertising the mesh service,
 * connects to them, discovers the message characteristic, negotiates a larger MTU,
 * and writes packets (through PeerConnection's serialized queue).
 */
public class BleScanner {

    private static final String TAG = "BleScanner";

    public interface Callback {
        void onPeerConnected(String peerId);
        void onPeerDisconnected(String peerId);
    }

    private final Context context;
    private final BluetoothManager bluetoothManager;
    private BluetoothLeScanner scanner;
    private Callback callback;

    private final Map<String, PeerConnection> peers = new ConcurrentHashMap<>();

    public BleScanner(Context context) {
        this.context = context.getApplicationContext();
        this.bluetoothManager =
                (BluetoothManager) this.context.getSystemService(Context.BLUETOOTH_SERVICE);
    }

    public void setCallback(Callback callback) { this.callback = callback; }

    @SuppressLint("MissingPermission")
    public void start() {
        if (bluetoothManager == null || bluetoothManager.getAdapter() == null) return;
        scanner = bluetoothManager.getAdapter().getBluetoothLeScanner();
        if (scanner == null) {
            Log.e(TAG, "no BLE scanner available");
            return;
        }

        List<ScanFilter> filters = Collections.singletonList(
                new ScanFilter.Builder()
                        .setServiceUuid(new ParcelUuid(BleConstants.SERVICE_UUID))
                        .build());

        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();

        scanner.startScan(filters, settings, scanCallback);
        Log.d(TAG, "scanning started");
    }

    @SuppressLint("MissingPermission")
    public void stop() {
        try { if (scanner != null) scanner.stopScan(scanCallback); }
        catch (Exception ignored) {}
        for (PeerConnection p : peers.values()) p.close();
        peers.clear();
        scanner = null;
        Log.d(TAG, "scanning stopped");
    }

    public void sendToPeer(String peerId, byte[] data) {
        PeerConnection peer = peers.get(peerId);
        if (peer != null && peer.isReady()) peer.enqueue(data);
    }

    public void broadcast(byte[] data) {
        for (PeerConnection peer : peers.values()) {
            if (peer.isReady()) peer.enqueue(data);
        }
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        @SuppressLint("MissingPermission")
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            String id = device.getAddress();
            if (peers.containsKey(id)) return; // already connected / connecting

            BluetoothGatt gatt = device.connectGatt(context, false, gattCallback,
                    BluetoothDevice.TRANSPORT_LE);
            PeerConnection peer = new PeerConnection(id, device);
            peer.gatt = gatt;
            peers.put(id, peer); // reserve slot to prevent duplicate connects
            Log.d(TAG, "connecting to " + id);
        }

        @Override public void onScanFailed(int errorCode) {
            Log.e(TAG, "scan failed: " + errorCode);
        }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {

        @Override
        @SuppressLint("MissingPermission")
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            String id = gatt.getDevice().getAddress();
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                gatt.requestMtu(BleConstants.PREFERRED_MTU);
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                PeerConnection removed = peers.remove(id);
                if (removed != null) removed.close(); else gatt.close();
                if (callback != null) callback.onPeerDisconnected(id);
            }
        }

        @Override
        @SuppressLint("MissingPermission")
        public void onMtuChanged(BluetoothGatt gatt, int mtu, int status) {
            PeerConnection peer = peers.get(gatt.getDevice().getAddress());
            if (peer != null && status == BluetoothGatt.GATT_SUCCESS) peer.mtu = mtu;
            gatt.discoverServices();
        }

        @Override
        @SuppressLint("MissingPermission")
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            String id = gatt.getDevice().getAddress();
            PeerConnection peer = peers.get(id);
            if (peer == null || status != BluetoothGatt.GATT_SUCCESS) {
                gatt.disconnect();
                return;
            }
            BluetoothGattService service = gatt.getService(BleConstants.SERVICE_UUID);
            BluetoothGattCharacteristic ch = (service == null) ? null
                    : service.getCharacteristic(BleConstants.MESSAGE_CHARACTERISTIC_UUID);
            if (ch == null) {
                gatt.disconnect();
                return;
            }
            peer.messageCharacteristic = ch;
            if (callback != null) callback.onPeerConnected(id);
            Log.d(TAG, "peer ready: " + id);
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt,
                BluetoothGattCharacteristic characteristic, int status) {
            PeerConnection peer = peers.get(gatt.getDevice().getAddress());
            if (peer != null) peer.onWriteComplete();
        }
    };
}
