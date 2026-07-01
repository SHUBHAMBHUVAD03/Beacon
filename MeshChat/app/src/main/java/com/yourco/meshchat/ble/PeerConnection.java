package com.yourco.meshchat.ble;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;
import android.os.Build;
import android.util.Log;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * One connected peer on the CENTRAL side. Holds the GATT handle + message
 * characteristic and serializes writes: BLE allows only one outstanding GATT
 * operation per connection, so outgoing packets are queued and the next is sent only
 * after the previous write's callback fires.
 */
public class PeerConnection {

    private static final String TAG = "PeerConnection";

    public final String peerId;
    public final BluetoothDevice device;
    public BluetoothGatt gatt;
    public BluetoothGattCharacteristic messageCharacteristic;
    public int mtu = 23; // default until negotiated

    private final Queue<byte[]> outbox = new ArrayDeque<>();
    private boolean writing = false;

    public PeerConnection(String peerId, BluetoothDevice device) {
        this.peerId = peerId;
        this.device = device;
    }

    public boolean isReady() {
        return gatt != null && messageCharacteristic != null;
    }

    /** Queue a packet for sending; starts the pump if idle. */
    public synchronized void enqueue(byte[] data) {
        outbox.add(data);
        if (!writing) writeNext();
    }

    /** Called from the GATT callback when a write completes (success or failure). */
    public synchronized void onWriteComplete() {
        writing = false;
        writeNext();
    }

    @SuppressLint("MissingPermission")
    private void writeNext() {
        if (writing || outbox.isEmpty() || !isReady()) return;

        byte[] data = outbox.peek();
        int usable = mtu - 3; // ATT header overhead
        if (data.length > usable) {
            Log.w(TAG, "Packet " + data.length + "B exceeds MTU payload " + usable
                    + "B; dropping. Add fragmentation to support larger messages.");
            outbox.poll();
            writeNext();
            return;
        }

        writing = true;
        outbox.poll();

        boolean ok;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            int status = gatt.writeCharacteristic(messageCharacteristic, data,
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            ok = (status == android.bluetooth.BluetoothStatusCodes.SUCCESS);
        } else {
            messageCharacteristic.setValue(data);
            messageCharacteristic.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            ok = gatt.writeCharacteristic(messageCharacteristic);
        }

        if (!ok) {
            Log.w(TAG, "writeCharacteristic failed to start for " + peerId);
            writing = false;
            writeNext();
        }
    }

    @SuppressLint("MissingPermission")
    public void close() {
        try {
            if (gatt != null) {
                gatt.disconnect();
                gatt.close();
            }
        } catch (Exception ignored) {
        } finally {
            gatt = null;
            messageCharacteristic = null;
        }
    }
}
