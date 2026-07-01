package com.yourco.meshchat.mesh;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Remembers recently-seen message ids so the same packet isn't processed or relayed
 * twice. Bounded so it can't grow forever. This is what stops broadcast storms and
 * routing loops.
 */
public class SeenCache {

    private static final int MAX_ENTRIES = 2000;

    private final LinkedHashMap<Long, Boolean> seen =
            new LinkedHashMap<Long, Boolean>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, Boolean> eldest) {
                    return size() > MAX_ENTRIES;
                }
            };

    /** True if this id was already seen; otherwise records it and returns false. */
    public synchronized boolean checkAndAdd(long messageId) {
        if (seen.containsKey(messageId)) return true;
        seen.put(messageId, Boolean.TRUE);
        return false;
    }
}
