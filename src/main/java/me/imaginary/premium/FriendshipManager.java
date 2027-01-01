package me.imaginary.premium;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FriendshipManager {
    private final Map<UUID,Long> expiryTimes = new HashMap<>();
    public void start(UUID id, long lifetimeMillis) { expiryTimes.put(id, System.currentTimeMillis() + lifetimeMillis); }
    public boolean isExpired(UUID id) {
        Long expiry = expiryTimes.get(id);
        return expiry == null || System.currentTimeMillis() >= expiry;
    }
    public void end(UUID id) { expiryTimes.remove(id); }
    public long getRemainingMillis(UUID id) {
        Long expiry = expiryTimes.get(id);
        return expiry == null ? 0L : Math.max(0L, expiry - System.currentTimeMillis());
    }
}
