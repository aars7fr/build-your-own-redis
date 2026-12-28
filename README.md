# build-your-own-redis

A Redis clone built from scratch in Java, to learn how servers, sockets and protocols work.

## Progress
- [x] Milestone 1: TCP server that replies to PING
- [x] Milestone 2: handle many clients at once (one thread per client)
- [x] Milestone 3: parse the Redis protocol (RESP) and add ECHO
- [x] Milestone 4: SET and GET
- [x] Milestone 5: key expiry (SET with PX)
- [x] Milestone 6: my own extras
  - [x] DEL and EXISTS
  - [x] INCR (thread-safe)
  - [x] LRU eviction (the least recently used key is removed when the store is full)
  - [x] Automated tests for the store

## Supported commands
PING, ECHO, SET (with PX), GET, DEL, EXISTS, INCR

## Running it
```
cd src
javac Main.java Store.java
java Main        # up to 1000 keys by default
java Main 3      # or choose the maximum number of keys
```

## Trying it out
With the server running, open a second terminal and send a command:
```
printf '*2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n' | nc -w 1 localhost 6379
```

## Running the tests
```
cd src
javac Store.java StoreTest.java
java StoreTest
```
The tests cover the store: LRU eviction, key expiry, DEL/EXISTS, INCR, and a multi-threaded INCR check. They don't cover the network and protocol layer in `Main.java`, which I tested by hand with `nc`.

## Design notes

**Protocol.** Clients send commands as RESP arrays of bulk strings, for example `*2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n`. `readCommand` in `Main.java` reads the array header, then each item line by line. Replies use the RESP types: simple strings (`+OK`), errors (`-ERR ...`), integers (`:1`) and bulk strings (`$3\r\nhey`, or `$-1` for a missing key).

**Concurrency.** Each client connection runs on its own thread, so one slow client doesn't block the others. All clients share one `Store`, and its public methods are `synchronized`, so only one thread changes the data at a time. Even `GET` needs this, because reading a key moves it in the LRU list.

**LRU eviction.** `Store` keeps a `HashMap` from key to node, plus a doubly linked list ordered by recent use. Lookup is O(1) through the map. Moving a node to the front and evicting from the tail are also O(1), because the list has sentinel head and tail nodes. When the store is full, the least recently used key is evicted. It is the same structure as LeetCode 146.

**Key expiry.** Expiry is lazy: each entry stores an expiry timestamp, and the key is only checked and removed when something accesses it (`GET`, `EXISTS`, `DEL`, `INCR` or `SET`).

**INCR.** It runs inside the store's lock, so concurrent increments can't be lost. Non-numeric values and overflow return an error (`Math.addExact` detects overflow).

## Limitations and next steps
- One thread per client is simple but wouldn't scale to thousands of connections. Real Redis uses an event loop.
- A single lock around the whole store is safe but limits throughput under heavy load.
- Expired keys that are never read stay in memory. A background cleanup task would fix that.
- Data lives only in memory and is lost when the server stops. Writing it to disk would fix that.
- The parser reads line by line and ignores the declared lengths, so values containing line breaks aren't supported.

## What I learned
- How a network server works: it accepts connections, reads bytes and writes replies. I started with a server that only answered PING and grew it one milestone at a time.
- Why a server needs threads. Without them, the server handles one client at a time. After adding a thread per client, I tested with two nc windows open at once and both got replies.
- How a protocol is parsed: Redis commands (RESP) arrive as arrays of strings, each with its length written first. My parser reads them line by line and turns them into a list of words (it doesn't use the lengths, which I list as a limitation).
- Thread safety. A naive INCR (read the number, add 1, write it back) can lose an increment when two clients run it at the same moment. I first fixed that with ConcurrentHashMap's compute(), which does the read and update as one step. Later I moved to a synchronized store, because even a GET changes shared state in an LRU cache.
- How an LRU cache works: a hash map for O(1) lookup plus a doubly linked list for O(1) reordering and eviction.
- How to test code: I wrote tests for the store, including one where 8 threads each increment a counter 1000 times and the result must be exactly 8000.

## Credits
Inspired by the CodeCrafters "Build your own Redis" challenge and this walkthrough video: https://www.youtube.com/watch?v=04-lBU8k-5g. Built step by step as a learning project