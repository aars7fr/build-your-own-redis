import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    public static void main(String[] args) throws IOException {
        int port = 6379;
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Listening on port " + port);
            try (Socket client = server.accept()) {
                InputStream in = client.getInputStream();
                OutputStream out = client.getOutputStream();
                byte[] buf = new byte[1024];
                while (in.read(buf) != -1) {
                    out.write("+PONG\r\n".getBytes());
                    out.flush();
                }
            }
        }
    }
}