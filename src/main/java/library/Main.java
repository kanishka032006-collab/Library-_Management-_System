package library;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) throws Exception {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        Database.init();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
