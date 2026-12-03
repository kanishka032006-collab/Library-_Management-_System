package library;

import javax.swing.*;
import java.awt.*;

class MainFrame extends JFrame {
    MainFrame() {
        super("Library Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1050, 650);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Books", new BooksPanel());
        tabs.addTab("Categories", new CategoriesPanel());
        tabs.addTab("Students", new StudentsPanel());
        tabs.addTab("Issue / Return", new CirculationPanel());
        tabs.addTab("History", new HistoryPanel());
        tabs.addChangeListener(e -> refreshSelected(tabs));

        JMenuBar bar = new JMenuBar();
        JMenu account = new JMenu("Account");
        JMenuItem logout = new JMenuItem("Logout");
        logout.addActionListener(e -> { dispose(); new LoginFrame().setVisible(true); });
        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> System.exit(0));
        account.add(logout); account.add(exit);
        bar.add(account);
        setJMenuBar(bar);

        add(tabs);
        refreshSelected(tabs);
    }

    private static void refreshSelected(JTabbedPane tabs) {
        Component c = tabs.getSelectedComponent();
        if (c instanceof Ui.Refreshable r) r.refresh();
    }
}
