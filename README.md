# Distributed Cache

Minimal Java implementation of a distributed cache demonstrating routing, node storage, eviction, and cache-miss loading.
It focuses on the core design using Cache, DistributedCache, CacheNode, and one strategy example.

![Class Diagram](class-diagram.png)

## Run

```bash
cd '/home/sammyurfen/Codes/java/System Design/Distributed Cache'
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -d out
java -cp out com.distributedcache.Main
```

