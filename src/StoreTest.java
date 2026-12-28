import java.util.Objects;

public class StoreTest {
    interface Test {
        void run() throws Exception;
    }

    static int passed = 0;
    static int failed = 0;

    static void test(String name, Test t) {
        try {
            t.run();
            System.out.println("PASS  " + name);
            passed++;
        } catch (AssertionError e) {
            System.out.println("FAIL  " + name + " -> " + e.getMessage());
            failed++;
        } catch (Exception e) {
            System.out.println("ERROR " + name + " -> " + e);
            failed++;
        }
    }

    static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }

    public static void main(String[] args) {
        test("set and get a value", () -> {
            Store s = new Store(5);
            s.set("a", "1", -1);
            assertEquals("1", s.get("a"));
        });

        test("get on a missing key returns null", () -> {
            Store s = new Store(5);
            assertEquals(null, s.get("missing"));
        });

        test("overwriting a key keeps one entry", () -> {
            Store s = new Store(5);
            s.set("a", "1", -1);
            s.set("a", "2", -1);
            assertEquals("2", s.get("a"));
            assertEquals(1, s.size());
        });

        test("full store evicts the least recently used key", () -> {
            Store s = new Store(3);
            s.set("a", "1", -1);
            s.set("b", "2", -1);
            s.set("c", "3", -1);
            s.set("d", "4", -1);
            assertTrue(!s.exists("a"), "a should have been evicted");
            assertTrue(s.exists("b") && s.exists("c") && s.exists("d"), "b, c and d should remain");
            assertEquals(3, s.size());
        });

        test("reading a key makes it recently used", () -> {
            Store s = new Store(3);
            s.set("a", "1", -1);
            s.set("b", "2", -1);
            s.set("c", "3", -1);
            s.get("a");
            s.set("d", "4", -1);
            assertTrue(!s.exists("b"), "b should have been evicted");
            assertTrue(s.exists("a"), "a should still exist");
        });

        test("overwriting a key makes it recently used", () -> {
            Store s = new Store(3);
            s.set("a", "1", -1);
            s.set("b", "2", -1);
            s.set("c", "3", -1);
            s.set("a", "10", -1);
            s.set("d", "4", -1);
            assertTrue(!s.exists("b"), "b should have been evicted");
            assertEquals("10", s.get("a"));
        });

        test("capacity of one keeps only the newest key", () -> {
            Store s = new Store(1);
            s.set("a", "1", -1);
            s.set("b", "2", -1);
            assertTrue(!s.exists("a"), "a should have been evicted");
            assertTrue(s.exists("b"), "b should exist");
        });

        test("expired key disappears", () -> {
            Store s = new Store(5);
            s.set("a", "1", System.currentTimeMillis() + 50);
            Thread.sleep(150);
            assertEquals(null, s.get("a"));
            assertTrue(!s.exists("a"), "a should not exist after expiry");
        });

        test("key that has not expired yet is still readable", () -> {
            Store s = new Store(5);
            s.set("a", "1", System.currentTimeMillis() + 5000);
            assertEquals("1", s.get("a"));
        });

        test("delete removes a key and reports whether it existed", () -> {
            Store s = new Store(5);
            s.set("a", "1", -1);
            assertTrue(s.delete("a"), "first delete should return true");
            assertTrue(!s.delete("a"), "second delete should return false");
            assertTrue(!s.exists("a"), "a should not exist");
        });

        test("incr creates a missing key and counts up", () -> {
            Store s = new Store(5);
            assertEquals(1L, s.incr("x"));
            assertEquals(2L, s.incr("x"));
            assertEquals(3L, s.incr("x"));
            assertEquals("3", s.get("x"));
        });

        test("incr on a non-number throws NumberFormatException", () -> {
            Store s = new Store(5);
            s.set("s", "abc", -1);
            boolean threw = false;
            try {
                s.incr("s");
            } catch (NumberFormatException e) {
                threw = true;
            }
            assertTrue(threw, "expected NumberFormatException");
        });

        test("incr is thread-safe (8 threads x 1000 increments)", () -> {
            Store s = new Store(10);
            Thread[] threads = new Thread[8];
            for (int i = 0; i < threads.length; i++) {
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < 1000; j++) {
                        s.incr("counter");
                    }
                });
                threads[i].start();
            }
            for (Thread t : threads) {
                t.join();
            }
            assertEquals("8000", s.get("counter"));
        });

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
