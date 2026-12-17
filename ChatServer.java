import java.io.*;
import java.net.*;
import java.sql.SQLException;
import java.util.*;

/*
 * Protocol (one line = one message)
 * Client -> Server:  JOIN name        first line after connecting
 *                    MSG text         a chat message
 * Server -> Client:  MSG text         show this in the chat
 *                    USERS a,b,c      names of everyone online
 */
public class ChatServer {
    // everyone who is connected: their writer -> their name
    static Map<PrintWriter, String> clients = new LinkedHashMap<>();

    public static void main(String[] args) throws IOException, SQLException {
        Database.init();
        try (ServerSocket server = new ServerSocket(5000)) {
            System.out.println("Server started, database ready");
            while (true) {
                Socket s = server.accept();
                new Thread(() -> handle(s)).start();
            }
        }
    }

    // synchronized = only one thread can use the clients map at a time
    static synchronized void broadcast(String msg) {
        for (PrintWriter c : clients.keySet()) c.println(msg);
    }

    static synchronized void join(PrintWriter out, String name) {
        for (String old : Database.history()) out.println("MSG " + old);
        clients.put(out, name);
        System.out.println(name + " joined");
        broadcast("MSG * " + name + " joined");
        broadcast("USERS " + String.join(",", clients.values()));
    }

    static synchronized void leave(PrintWriter out) {
        String name = clients.remove(out);
        if (name == null) return;
        System.out.println(name + " left");
        broadcast("MSG * " + name + " left");
        broadcast("USERS " + String.join(",", clients.values()));
    }

    static void handle(Socket s) {
        try (s;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
            String first = in.readLine();
            if (first == null || !first.startsWith("JOIN ")) return;
            String name = first.substring(5).replace(",", " ").trim();
            if (name.isEmpty()) name = "Guest";

            join(out, name);
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    if (!line.startsWith("MSG ")) continue;
                    String text = name + ": " + line.substring(4);
                    Database.save(text);
                    broadcast("MSG " + text);
                }
            } finally {
                leave(out);   // runs even if the client crashes
            }
        } catch (IOException e) {
            System.out.println("Connection lost: " + e.getMessage());
        }
    }
}
