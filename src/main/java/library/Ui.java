package library;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Small Swing helpers shared by all screens. */
final class Ui {
    private Ui() { }

    interface Task { void run() throws Exception; }
    interface Refreshable { void refresh(); }
    record Item(int id, String label) { @Override public String toString() { return label; } }

    static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    static void fill(DefaultTableModel m, List<Object[]> rows) { m.setRowCount(0); rows.forEach(m::addRow); }

    static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setRowHeight(24);
        return t;
    }

    static int selectedId(JTable t, String what) throws Exception {
        int r = t.getSelectedRow();
        if (r < 0) throw new Exception("Select a " + what + " from the table first.");
        return id(t.getModel().getValueAt(t.convertRowIndexToModel(r), 0));
    }

    static int id(Object o) { return ((Number) o).intValue(); }
    static String str(Object o) { return o == null ? "" : o.toString(); }
    static String money(double d) { return String.format("%.2f", d); }

    static String req(JTextField f, String name) throws Exception {
        String s = f.getText().trim();
        if (s.isEmpty()) throw new Exception(name + " is required.");
        return s;
    }

    static boolean confirm(Component c, String msg) {
        return JOptionPane.showConfirmDialog(c, msg, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    static void safe(Component owner, Task t) {
        try { t.run(); }
        catch (Exception ex) {
            JOptionPane.showMessageDialog(owner, ex.getMessage() == null ? ex.toString() : ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    static JButton btn(String text, Task t) {
        JButton b = new JButton(text);
        b.addActionListener(e -> safe(b, t));
        return b;
    }

    static JPanel row(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (Component c : cs) p.add(c);
        return p;
    }
}
