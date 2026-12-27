# build-your-own-redis

A Redis clone built from scratch in Java, to learn how servers, sockets and protocols work.

## Progress
- [x] Milestone 1: TCP server that replies to PING
- [x] Milestone 2: handle many clients at once (one thread per client)
- [x] Milestone 3: parse the Redis protocol (RESP) and add ECHO
- [x] Milestone 4: SET and GETf
- [x] Milestone 5: key expiry (SET with PX)
- [ ] Milestone 6: my own extras (DEL and EXISTS done; next INCR, LRU eviction, tests)




## Supported commands
PING, ECHO, SET (with PX), GET, DEL, EXISTS, INCR

## Running it
cd src
javac Main.java Store.java
java Main        # up to 1000 keys by default
java Main 3      # or choose the maximum number of keys