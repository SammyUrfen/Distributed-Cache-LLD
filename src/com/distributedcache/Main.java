package com.distributedcache;

import com.distributedcache.cache.Cache;
import com.distributedcache.cache.CacheNode;
import com.distributedcache.cache.DistributedCache;
import com.distributedcache.db.DatabaseLoader;
import com.distributedcache.model.CacheConfig;
import com.distributedcache.strategy.DistributionStrategy;
import com.distributedcache.strategy.EvictionPolicy;
import com.distributedcache.strategy.LRUEvictionPolicy;
import com.distributedcache.strategy.ModuloDistributionStrategy;

public class Main {
    private static final int MAX_SIZE_PER_NODE = 3;
    private static final int DEFAULT_TTL_SECONDS = 60;
    private static final int SHORT_TTL_SECONDS = 1;
    private static final int TTL_WAIT_MILLIS = 2000;
    private static final int LRU_ACCESS_DELAY_MILLIS = 5;

    public static void main(String[] args) throws InterruptedException {
        CacheConfig config = new CacheConfig(MAX_SIZE_PER_NODE, DEFAULT_TTL_SECONDS);
        DatabaseLoader databaseLoader = new DatabaseLoader();
        DistributionStrategy distributionStrategy = new ModuloDistributionStrategy();
        Cache cache = new DistributedCache(config, distributionStrategy, databaseLoader);

        EvictionPolicy lruEvictionPolicy = new LRUEvictionPolicy();
        CacheNode node1 = new CacheNode("node-1", config, lruEvictionPolicy);
        CacheNode node2 = new CacheNode("node-2", config, lruEvictionPolicy);
        CacheNode node3 = new CacheNode("node-3", config, lruEvictionPolicy);

        ((DistributedCache) cache).addNode(node1);
        ((DistributedCache) cache).addNode(node2);
        ((DistributedCache) cache).addNode(node3);

        System.out.println("--- Step 1 - basic put and get ---");
        cache.put("user:1", "Alice");
        cache.put("user:2", "Bob");
        System.out.println("get(user:1) = " + cache.get("user:1"));
        System.out.println("get(user:2) = " + cache.get("user:2"));

        System.out.println("--- Step 2 - cache miss triggers DB load ---");
        System.out.println("First get(user:3) = " + cache.get("user:3"));
        System.out.println("Second get(user:3) = " + cache.get("user:3"));

        System.out.println("--- Step 3 - eviction (LRU) ---");
        node1.clear();
        node1.put("a", "value-a");
        node1.put("b", "value-b");
        node1.put("c", "value-c");
        Thread.sleep(LRU_ACCESS_DELAY_MILLIS);
        node1.get("a");
        node1.put("d", "value-d");
        System.out.println("node-1 get(b) after eviction = " + node1.get("b"));

        System.out.println("--- Step 4 - observer invalidation ---");
        cache.put("product:1", "Laptop");
        node2.put("product:1", "OldLaptop");
        cache.put("product:1", "NewLaptop");
        System.out.println("node-2 get(product:1) after invalidation = " + node2.get("product:1"));
        System.out.println("cache get(product:1) = " + cache.get("product:1"));

        System.out.println("--- Step 5 - TTL expiry ---");
        cache.put("session:abc", "token123", SHORT_TTL_SECONDS);
        Thread.sleep(TTL_WAIT_MILLIS);
        System.out.println("get(session:abc) after expiry = " + cache.get("session:abc"));

        System.out.println("--- Step 6 - node added mid operation ---");
        ((DistributedCache) cache).addNode(new CacheNode("node-4", config, lruEvictionPolicy));
        cache.put("product:2", "Phone");
        System.out.println("get(product:2) = " + cache.get("product:2"));
    }
}
