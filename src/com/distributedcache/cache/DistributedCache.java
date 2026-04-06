package com.distributedcache.cache;

import com.distributedcache.db.DatabaseLoader;
import com.distributedcache.exception.NodeNotFoundException;
import com.distributedcache.model.CacheConfig;
import com.distributedcache.observer.CacheObserver;
import com.distributedcache.observer.InvalidationObserver;
import com.distributedcache.strategy.DistributionStrategy;

import java.util.ArrayList;
import java.util.List;

public class DistributedCache implements Cache {
    private final List<CacheNode> nodes;
    private final DistributionStrategy distributionStrategy;
    private final DatabaseLoader databaseLoader;
    private final CacheConfig config;

    public DistributedCache(CacheConfig config, DistributionStrategy strategy, DatabaseLoader loader) {
        this.config = config;
        this.distributionStrategy = strategy;
        this.databaseLoader = loader;
        this.nodes = new ArrayList<CacheNode>();
    }

    public void addNode(CacheNode node) {
        nodes.add(node);

        for (int index = 0; index < nodes.size(); index++) {
            CacheNode existingNode = nodes.get(index);
            if (existingNode.getNodeId().equals(node.getNodeId())) {
                continue;
            }
            existingNode.registerObserver(new InvalidationObserver(node));
            node.registerObserver(new InvalidationObserver(existingNode));
        }

        System.out.println("DistributedCache: node [" + node.getNodeId() + "] added. Total nodes: [" + nodes.size() + "].");

        for (int nodeIndex = 0; nodeIndex < nodes.size(); nodeIndex++) {
            CacheNode currentNode = nodes.get(nodeIndex);
            List<CacheObserver> currentObservers = currentNode.getObservers();
            for (int observerIndex = 0; observerIndex < currentObservers.size(); observerIndex++) {
                CacheObserver observer = currentObservers.get(observerIndex);
                observer.onNodeAdded(node.getNodeId());
            }
        }
    }

    public void removeNode(CacheNode node) {
        nodes.remove(node);
        System.out.println("DistributedCache: node [" + node.getNodeId() + "] removed.");

        for (int nodeIndex = 0; nodeIndex < nodes.size(); nodeIndex++) {
            CacheNode currentNode = nodes.get(nodeIndex);
            List<CacheObserver> currentObservers = currentNode.getObservers();
            for (int observerIndex = 0; observerIndex < currentObservers.size(); observerIndex++) {
                CacheObserver observer = currentObservers.get(observerIndex);
                observer.onNodeRemoved(node.getNodeId());
            }
        }
    }

    @Override
    public void put(String key, Object value) {
        put(key, value, config.getDefaultTtlSeconds());
    }

    @Override
    public void put(String key, Object value, int ttlSeconds) {
        if (nodes.isEmpty()) {
            throw new NodeNotFoundException("No nodes in cache.");
        }

        CacheNode targetNode = distributionStrategy.getNodeForKey(key, nodes);
        targetNode.put(key, value, ttlSeconds);
    }

    @Override
    public Object get(String key) {
        if (nodes.isEmpty()) {
            throw new NodeNotFoundException("No nodes in cache.");
        }

        CacheNode targetNode = distributionStrategy.getNodeForKey(key, nodes);
        Object value = targetNode.get(key);
        if (value != null) {
            return value;
        }

        System.out.println("DistributedCache: cache miss for key [" + key + "], loading from DB.");
        Object loadedValue = databaseLoader.load(key);
        if (loadedValue != null) {
            targetNode.put(key, loadedValue, config.getDefaultTtlSeconds());
        }
        return loadedValue;
    }

    @Override
    public void evict(String key) {
        for (int index = 0; index < nodes.size(); index++) {
            nodes.get(index).evict(key);
        }
    }

    @Override
    public void clear() {
        for (int index = 0; index < nodes.size(); index++) {
            nodes.get(index).clear();
        }
    }

    public List<CacheNode> getNodes() {
        return nodes;
    }
}

