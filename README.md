# build-your-own-redis

A Redis clone built from scratch in Java, to learn how servers, sockets and protocols work.

## Progress
- [x] Milestone 1: TCP server that replies to PING
- [x] Milestone 2: handle many clients at once (one thread per client)
- [x] Milestone 3: parse the Redis protocol (RESP) and add ECHO
- [x] Milestone 4: SET and GET
- [x] Milestone 5: key expiry (SET with PX)
- [ ] Milestone 6: my own extras
  - [x] DEL and EXISTS
  - [x] INCR (thread-safe)
  - [x] LRU eviction (the least recently used key is removed when the store is full)
  - [ ] Automated tests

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