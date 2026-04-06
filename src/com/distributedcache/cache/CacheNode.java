package com.distributedcache.cache;

import com.distributedcache.model.CacheConfig;
import com.distributedcache.model.CacheEntry;
import com.distributedcache.observer.CacheObserver;
import com.distributedcache.observer.InvalidationObserver;
import com.distributedcache.strategy.EvictionPolicy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CacheNode implements Cache {
    private final String nodeId;
    private final Map<String, CacheEntry> store;
    private final EvictionPolicy evictionPolicy;
    private final int maxSize;
    private final int defaultTtlSeconds;
    private final List<CacheObserver> observers;

    public CacheNode(String nodeId, CacheConfig config, EvictionPolicy policy) {
        this.nodeId = nodeId;
        this.evictionPolicy = policy;
        this.maxSize = config.getMaxSizePerNode();
        this.defaultTtlSeconds = config.getDefaultTtlSeconds();
        this.store = new HashMap<String, CacheEntry>();
        this.observers = new ArrayList<CacheObserver>();
    }

    @Override
    public void put(String key, Object value) {
        put(key, value, defaultTtlSeconds);
    }

    @Override
    public void put(String key, Object value, int ttlSeconds) {
        boolean isNewKey = !store.containsKey(key);
        if (store.size() >= maxSize && isNewKey) {
            String victimKey = evictionPolicy.pickEvictionCandidate(store);
            if (victimKey != null) {
                store.remove(victimKey);
                System.out.println("Node [" + nodeId + "]: evicted key [" + victimKey + "] to make room.");
            }
        }

        CacheEntry cacheEntry = new CacheEntry(key, value, ttlSeconds);
        evictionPolicy.onInsert(key);
        store.put(key, cacheEntry);
        System.out.println("Node [" + nodeId + "]: stored key [" + key + "].");

        for (int index = 0; index < observers.size(); index++) {
            CacheObserver observer = observers.get(index);
            if (observer instanceof InvalidationObserver) {
                InvalidationObserver invalidationObserver = (InvalidationObserver) observer;
                if (invalidationObserver.getTargetNode().getNodeId().equals(nodeId)) {
                    continue;
                }
            }
            observer.onInvalidate(key);
        }
    }

    @Override
    public Object get(String key) {
        if (!store.containsKey(key)) {
            return null;
        }

        CacheEntry cacheEntry = store.get(key);
        if (cacheEntry.isExpired()) {
            store.remove(key);
            System.out.println("Node [" + nodeId + "]: key [" + key + "] expired, removed.");
            return null;
        }

        cacheEntry.updateLastAccessed();
        evictionPolicy.onAccess(key);
        return cacheEntry.getValue();
    }

    @Override
    public void evict(String key) {
        store.remove(key);
    }

    @Override
    public void clear() {
        store.clear();
    }

    public void registerObserver(CacheObserver observer) {
        observers.add(observer);
    }

    public String getNodeId() {
        return nodeId;
    }

    public List<CacheObserver> getObservers() {
        return observers;
    }
}

