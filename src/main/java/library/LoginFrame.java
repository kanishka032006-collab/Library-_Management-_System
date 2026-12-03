package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

class LoginFrame extends JFrame {
    LoginFrame() {
        super("Library Management System - Admin Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTextField user = new JTextField(16);
        JPasswordField pass = new JPasswordField(16);
        Ui.Task login = () -> {
            if (Dao.login(user.getText().trim(), new String(pass.getPassword()))) {
                dispose();
                new MainFrame().setVisible(true);
            } else {
                pass.setText("");
                throw new Exception("Invalid username or password.");
            }
        };
        pass.addActionListener(e -> Ui.safe(this, login));
        user.addActionListener(e -> pass.requestFocus());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Username")); form.add(user);
        form.add(new JLabel("Password")); form.add(pass);

        JLabel title = new JLabel("Library Management System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel hint = new JLabel("Default login: admin / admin123", SwingConstants.CENTER);
        hint.setForeground(Color.GRAY);

        JPanel root = new JPanel(new BorderLayout(10, 14));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        root.add(title, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new GridLayout(0, 1, 6, 6));
        south.add(Ui.btn("Login", login));
        south.add(hint);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }
}
