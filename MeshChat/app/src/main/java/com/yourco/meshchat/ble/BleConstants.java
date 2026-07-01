package com.yourco.meshchat.ble;

import java.util.UUID;

/** Shared BLE identifiers. Every device in the mesh must use the same UUIDs. */
public final class BleConstants {

    private BleConstants() {}

    // Generate your own with `uuidgen` and keep them constant across the app.
    public static final UUID SERVICE_UUID =
            UUID.fromString("6b1e0001-9a4c-4f2e-8b7a-1f2e3d4c5b6a");

    /** Peers write outgoing packets into this characteristic. */
    public static final UUID MESSAGE_CHARACTERISTIC_UUID =
            UUID.fromString("6b1e0002-9a4c-4f2e-8b7a-1f2e3d4c5b6a");

    /** BLE payloads are small by default; request a larger MTU after connecting. */
    public static final int PREFERRED_MTU = 512;
}
