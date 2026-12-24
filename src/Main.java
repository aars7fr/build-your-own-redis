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
    static final Map<String, String> store = new ConcurrentHashMap<>();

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
                String name = command.get(0).toUpperCase();
                String response;
                if (name.equals("PING")) {
                    response = "+PONG\r\n";
                } else if (name.equals("ECHO") && command.size() > 1) {
                    String arg = command.get(1);
                    response = "$" + arg.getBytes().length + "\r\n" + arg + "\r\n";
                } else if (name.equals("SET") && command.size() >= 3) {
                    store.put(command.get(1), command.get(2));
                    response = "+OK\r\n";
                } else if (name.equals("GET") && command.size() >= 2) {
                    String value = store.get(command.get(1));
                    if (value == null) {
                        response = "$-1\r\n";
                    } else {
                        response = "$" + value.getBytes().length + "\r\n" + value + "\r\n";
                    }
                } else {
                    response = "-ERR unknown command\r\n";
                }
                out.write(response.getBytes());
                out.flush();
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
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