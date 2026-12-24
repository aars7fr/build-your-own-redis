import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    static class Entry {
        final String value;
        final long expiresAt; // time in milliseconds when the key expires, or -1 if it never does

        Entry(String value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    static final Map<String, Entry> store = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        int port = 6379;
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Listening on port " + port);
            while (true) {
                Socket client = server.accept();
                new Thread(() -> handleClient(client)).start();
            }
        }
    }

    static void handleClient(Socket client) {
        try (client) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
            OutputStream out = client.getOutputStream();
            List<String> command;
            while ((command = readCommand(reader)) != null) {
                if (command.isEmpty()) {
                    continue;
                }
                String response = execute(command);
                out.write(response.getBytes());
                out.flush();
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }

    static String execute(List<String> command) {
        String name = command.get(0).toUpperCase();
        if (name.equals("PING")) {
            return "+PONG\r\n";
        } else if (name.equals("ECHO") && command.size() > 1) {
            return bulk(command.get(1));
        } else if (name.equals("SET") && command.size() >= 3) {
            return set(command);
        } else if (name.equals("GET") && command.size() >= 2) {
            return get(command.get(1));
        }
        return "-ERR unknown command\r\n";
    }

    static String set(List<String> command) {
        long expiresAt = -1;
        if (command.size() >= 5 && command.get(3).equalsIgnoreCase("PX")) {
            try {
                expiresAt = System.currentTimeMillis() + Long.parseLong(command.get(4));
            } catch (NumberFormatException e) {
                return "-ERR value is not an integer or out of range\r\n";
            }
        }
        store.put(command.get(1), new Entry(command.get(2), expiresAt));
        return "+OK\r\n";
    }

    static String get(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return "$-1\r\n";
        }
        if (entry.expiresAt != -1 && System.currentTimeMillis() >= entry.expiresAt) {
            // remove(key, entry) only deletes if the key still holds this same entry,
            // so we never delete a newer value that another thread just stored
            store.remove(key, entry);
            return "$-1\r\n";
        }
        return bulk(entry.value);
    }

    static String bulk(String text) {
        return "$" + text.getBytes().length + "\r\n" + text + "\r\n";
    }

    static List<String> readCommand(BufferedReader reader) throws IOException {
        String header = reader.readLine();
        if (header == null || !header.startsWith("*")) {
            return null;
        }
        int count = Integer.parseInt(header.substring(1));
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            reader.readLine();
            String value = reader.readLine();
            if (value == null) {
                return null;
            }
            parts.add(value);
        }
        return parts;
    }
}