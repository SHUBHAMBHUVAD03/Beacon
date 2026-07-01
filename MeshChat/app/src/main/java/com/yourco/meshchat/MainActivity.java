package com.yourco.meshchat;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.yourco.meshchat.ble.BleMeshTransport;
import com.yourco.meshchat.data.MessageEntity;
import com.yourco.meshchat.databinding.ActivityMainBinding;
import com.yourco.meshchat.mesh.MeshRouter;
import com.yourco.meshchat.protocol.Packet;
import com.yourco.meshchat.service.MeshService;
import com.yourco.meshchat.ui.MessageAdapter;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final String[] BLE_PERMISSIONS = {
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT
    };

    private ActivityMainBinding binding;
    private final MessageAdapter adapter = new MessageAdapter();
    private MeshRouter router;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (hasBlePermissions()) {
                            startMesh();
                        } else {
                            Toast.makeText(this,
                                    "Bluetooth permissions are required",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.messageList.setLayoutManager(new LinearLayoutManager(this));
        binding.messageList.setAdapter(adapter);

        // Show stored messages, live.
        MeshChatApp.get().database().messageDao().observeAll()
                .observe(this, adapter::submit);

        binding.sendButton.setOnClickListener(v -> sendMessage());

        if (hasBlePermissions()) {
            startMesh();
        } else {
            permissionLauncher.launch(BLE_PERMISSIONS);
        }
    }

    private boolean hasBlePermissions() {
        for (String p : BLE_PERMISSIONS) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void startMesh() {
        long myId = MeshChatApp.get().identity().id;
        BleMeshTransport transport = new BleMeshTransport(this);
        router = new MeshRouter(transport, myId);
        router.setDelivery(this::onMessageForMe);
        router.start();

        // Keep the mesh alive in the background.
        MeshService.start(this);
    }

    private void sendMessage() {
        String text = binding.input.getText().toString().trim();
        if (text.isEmpty() || router == null) return;

        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        router.sendChat(Packet.BROADCAST, payload);   // broadcast to the whole mesh

        // Persist our own message so it shows immediately (off the main thread).
        String id = UUID.randomUUID().toString();
        long myId = MeshChatApp.get().identity().id;
        MeshChatApp.get().io().execute(() ->
                MeshChatApp.get().database().messageDao().insert(
                        new MessageEntity(id, myId, "You", text,
                                System.currentTimeMillis(), true)));

        binding.input.setText("");
    }

    private void onMessageForMe(@NonNull Packet packet, String fromPeer) {
        String body = new String(packet.payload, StandardCharsets.UTF_8);
        MeshChatApp.get().io().execute(() ->
                MeshChatApp.get().database().messageDao().insert(
                        new MessageEntity(
                                Long.toString(packet.messageId),
                                packet.senderId,
                                "peer-" + Math.abs(packet.senderId % 10000),
                                body,
                                System.currentTimeMillis(),
                                false)));
    }
}
