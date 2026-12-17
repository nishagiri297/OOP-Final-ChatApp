import java.io.*;
import java.net.*;
import javax.swing.*;
import java.awt.*;

public class ChatGUI {
    JFrame frame = new JFrame("My Chat");
    JTextArea chatArea = new JTextArea();       // shows messages
    JTextField input = new JTextField();        // you type here
    JButton sendBtn = new JButton("Send");
    DefaultListModel<String> users = new DefaultListModel<>();   // online users
    PrintWriter out;
    String name;

    ChatGUI() {
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(sendBtn, BorderLayout.EAST);

        JScrollPane userPane = new JScrollPane(new JList<>(users));
        userPane.setBorder(BorderFactory.createTitledBorder("Online"));
        userPane.setPreferredSize(new Dimension(130, 0));

        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        frame.add(userPane, BorderLayout.EAST);
        frame.add(bottom, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> send());
        input.addActionListener(e -> send());   // Enter key

        frame.setSize(550, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        name = JOptionPane.showInputDialog(frame, "Your name?");
        if (name == null || name.isBlank()) name = "Guest";
        frame.setTitle("My Chat - " + name);
        connect();
    }

    void show(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());   // scroll down
        });
    }

    void showUsers(String names) {
        SwingUtilities.invokeLater(() -> {
            users.clear();
            for (String n : names.split(",")) users.addElement(n);
        });
    }

    // the server is gone: tell the user and turn off sending
    void offline(String reason) {
        show(reason);
        SwingUtilities.invokeLater(() -> {
            users.clear();
            input.setEnabled(false);
            sendBtn.setEnabled(false);
        });
    }

    void connect() {
        try {
            Socket s = new Socket("localhost", 5000);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            out = new PrintWriter(s.getOutputStream(), true);
            out.println("JOIN " + name);
            // listen all the time
            new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith("MSG ")) show(line.substring(4));
                        else if (line.startsWith("USERS ")) showUsers(line.substring(6));
                    }
                    offline("Server closed");
                } catch (IOException e) {
                    offline("Disconnected from server");
                }
            }).start();
        } catch (IOException e) {
            offline("Cannot connect. Is the server running?");
        }
    }

    void send() {
        String msg = input.getText();
        if (msg.isBlank() || out == null) return;
        out.println("MSG " + msg);
        input.setText("");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChatGUI::new);
    }
}
