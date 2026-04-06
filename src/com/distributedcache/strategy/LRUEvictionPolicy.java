package com.distributedcache.strategy;

import com.distributedcache.model.CacheEntry;

import java.util.Map;

public class LRUEvictionPolicy implements EvictionPolicy {
    @Override
    public void onAccess(String key) {
    }

    @Override
    public void onInsert(String key) {
    }

    @Override
    public String pickEvictionCandidate(Map<String, CacheEntry> store) {
        if (store.isEmpty()) {
            return null;
        }

        String oldestKey = null;
        long oldestAccessTime = Long.MAX_VALUE;

        for (Map.Entry<String, CacheEntry> storeEntry : store.entrySet()) {
            long lastAccessedMillis = storeEntry.getValue().getLastAccessedMillis();
            if (lastAccessedMillis < oldestAccessTime) {
                oldestAccessTime = lastAccessedMillis;
                oldestKey = storeEntry.getKey();
            }
        }

        return oldestKey;
    }
}

