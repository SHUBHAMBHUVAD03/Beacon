package com.yourco.meshchat.ble;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattServer;
import android.bluetooth.BluetoothGattServerCallback;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.content.Context;
import android.os.ParcelUuid;
import android.util.Log;

/**
 * PERIPHERAL side of the dual role. Advertises the mesh service so other devices can
 * discover this one, and runs a GATT server whose writable characteristic receives
 * packets from peers.
 */
public class BleServer {

    private static final String TAG = "BleServer";

    public interface Callback {
        void onPacketFromPeer(byte[] data, String peerId);
        void onPeerConnected(String peerId);
        void onPeerDisconnected(String peerId);
    }

    private final Context context;
    private final BluetoothManager bluetoothManager;
    private BluetoothGattServer gattServer;
    private BluetoothLeAdvertiser advertiser;
    private Callback callback;

    public BleServer(Context context) {
        this.context = context.getApplicationContext();
        this.bluetoothManager =
                (BluetoothManager) this.context.getSystemService(Context.BLUETOOTH_SERVICE);
    }

    public void setCallback(Callback callback) { this.callback = callback; }

    @SuppressLint("MissingPermission")
    public void start() {
        if (bluetoothManager == null) return;

        gattServer = bluetoothManager.openGattServer(context, gattServerCallback);
        if (gattServer == null) {
            Log.e(TAG, "openGattServer returned null");
            return;
        }

        BluetoothGattService service = new BluetoothGattService(
                BleConstants.SERVICE_UUID,
                BluetoothGattService.SERVICE_TYPE_PRIMARY);

        BluetoothGattCharacteristic messageChar = new BluetoothGattCharacteristic(
                BleConstants.MESSAGE_CHARACTERISTIC_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE,
                BluetoothGattCharacteristic.PERMISSION_WRITE);

        service.addCharacteristic(messageChar);
        gattServer.addService(service);

        startAdvertising();
        Log.d(TAG, "GATT server started + advertising");
    }

    @SuppressLint("MissingPermission")
    private void startAdvertising() {
        if (bluetoothManager.getAdapter() == null) return;
        advertiser = bluetoothManager.getAdapter().getBluetoothLeAdvertiser();
        if (advertiser == null) {
            Log.e(TAG, "device does not support BLE advertising");
            return;
        }

        AdvertiseSettings settings = new AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
                .setConnectable(true)
                .build();

        AdvertiseData data = new AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceUuid(new ParcelUuid(BleConstants.SERVICE_UUID))
                .build();

        advertiser.startAdvertising(settings, data, advertiseCallback);
    }

    @SuppressLint("MissingPermission")
    public void stop() {
        try { if (advertiser != null) advertiser.stopAdvertising(advertiseCallback); }
        catch (Exception ignored) {}
        try { if (gattServer != null) gattServer.close(); }
        catch (Exception ignored) {}
        advertiser = null;
        gattServer = null;
        Log.d(TAG, "server stopped");
    }

    private final AdvertiseCallback advertiseCallback = new AdvertiseCallback() {
        @Override public void onStartFailure(int errorCode) {
            Log.e(TAG, "advertising failed: " + errorCode);
        }
    };

    private final BluetoothGattServerCallback gattServerCallback =
            new BluetoothGattServerCallback() {

        @Override
        public void onConnectionStateChange(BluetoothDevice device, int status, int newState) {
            String peerId = device.getAddress();
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                if (callback != null) callback.onPeerConnected(peerId);
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (callback != null) callback.onPeerDisconnected(peerId);
            }
        }

        @Override
        @SuppressLint("MissingPermission")
        public void onCharacteristicWriteRequest(
                BluetoothDevice device, int requestId,
                BluetoothGattCharacteristic characteristic,
                boolean preparedWrite, boolean responseNeeded,
                int offset, byte[] value) {

            if (BleConstants.MESSAGE_CHARACTERISTIC_UUID.equals(characteristic.getUuid())
                    && value != null && callback != null) {
                callback.onPacketFromPeer(value, device.getAddress());
            }
            if (responseNeeded && gattServer != null) {
                gattServer.sendResponse(device, requestId,
                        BluetoothGatt.GATT_SUCCESS, offset, null);
            }
        }
    };
}
