import java.util.HashMap;
import java.util.Map;

/**
 * A key-value store that keeps at most `capacity` keys.
 * When it is full, the least recently used key is evicted.
 *
 * Data structures: a HashMap for O(1) lookup, plus a doubly linked list that keeps
 * keys in order of use (most recent next to head, least recent next to tail).
 * Every public method is synchronized, so only one thread uses the store at a time.
 */
public class Store {
    private static class Node {
        final String key;
        String value;
        long expiresAt; // milliseconds timestamp, or -1 if the key never expires
        Node prev;
        Node next;

        Node(String key, String value, long expiresAt) {
            this.key = key;
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    private final int capacity;
    private final Map<String, Node> map = new HashMap<>();
    private final Node head = new Node(null, null, -1); // sentinel on the most recently used side
    private final Node tail = new Node(null, null, -1); // sentinel on the least recently used side

    public Store(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    // ---- linked list helpers ----

    private void unlink(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    private void addToFront(Node node) {
        node.next = head.next;
        node.prev = head;
        head.next.prev = node;
        head.next = node;
    }

    private void remove(Node node) {
        unlink(node);
        map.remove(node.key);
    }

    private boolean isExpired(Node node) {
        return node.expiresAt != -1 && System.currentTimeMillis() >= node.expiresAt;
    }

    // Returns the node if the key exists and has not expired. Removes it if it has expired.
    private Node findLive(String key) {
        Node node = map.get(key);
        if (node == null) {
            return null;
        }
        if (isExpired(node)) {
            remove(node);
            return null;
        }
        return node;
    }

    // ---- public operations ----

    public synchronized String get(String key) {
        Node node = findLive(key);
        if (node == null) {
            return null;
        }
        unlink(node);
        addToFront(node); // used just now, so it becomes the most recent
        return node.value;
    }

    public synchronized void set(String key, String value, long expiresAt) {
        Node node = findLive(key);
        if (node != null) {
            node.value = value;
            node.expiresAt = expiresAt;
            unlink(node);
            addToFront(node);
            return;
        }
        if (map.size() >= capacity) {
            remove(tail.prev); // evict the least recently used key
        }
        Node fresh = new Node(key, value, expiresAt);
        map.put(key, fresh);
        addToFront(fresh);
    }

    public synchronized boolean delete(String key) {
        Node node = findLive(key);
        if (node == null) {
            return false;
        }
        remove(node);
        return true;
    }

    public synchronized boolean exists(String key) {
        return findLive(key) != null;
    }

    // Adds 1 to a numeric value. Throws NumberFormatException if the value is not a number,
    // and ArithmeticException if the result would overflow.
    public synchronized long incr(String key) {
        Node node = findLive(key);
        if (node == null) {
            set(key, "1", -1);
            return 1;
        }
        long next = Math.addExact(Long.parseLong(node.value), 1);
        node.value = String.valueOf(next);
        unlink(node);
        addToFront(node);
        return next;
    }

    public synchronized int size() {
        return map.size();
    }
}