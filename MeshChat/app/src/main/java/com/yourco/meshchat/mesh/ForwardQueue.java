package com.yourco.meshchat.mesh;

import com.yourco.meshchat.protocol.Packet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Store-and-forward buffer. Packets that can't be delivered right now (the target
 * peer isn't connected) are held here and retried when peers reconnect.
 *
 * This is a simple in-memory version. For durability across app restarts, back it
 * with Room (see the data/ package) so queued messages survive being killed.
 */
public class ForwardQueue {

    private final List<Packet> pending = new ArrayList<>();

    public synchronized void add(Packet packet) { pending.add(packet); }

    /** Snapshot everything waiting, and clear the queue. */
    public synchronized List<Packet> drain() {
        List<Packet> copy = new ArrayList<>(pending);
        pending.clear();
        return copy;
    }

    /** Drop packets whose ttl is exhausted to keep the queue healthy. */
    public synchronized void purgeExpired() {
        Iterator<Packet> it = pending.iterator();
        while (it.hasNext()) {
            if (it.next().ttl <= 0) it.remove();
        }
    }

    public synchronized int size() { return pending.size(); }
}
