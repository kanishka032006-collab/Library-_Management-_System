package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

class HistoryPanel extends JPanel implements Ui.Refreshable {
    private final DefaultTableModel model = Ui.model("Issue ID", "Book", "Student", "Roll No", "Issued", "Due", "Returned", "Fine", "Status");
    private final JTable table = Ui.table(model);
    private final JTextField search = new JTextField(18);
    private final JComboBox<String> status = new JComboBox<>(new String[]{"All", "Issued", "Returned"});
    private final JLabel total = new JLabel(" ");

    HistoryPanel() {
        super(new BorderLayout(6, 6));
        setBorder(new EmptyBorder(8, 8, 8, 8));
        search.addActionListener(e -> Ui.safe(this, this::load));
        status.addActionListener(e -> Ui.safe(this, this::load));
        add(Ui.row(new JLabel("Search (book / student / roll no):"), search, new JLabel("Status"), status,
                Ui.btn("Apply", this::load)), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(total, BorderLayout.SOUTH);
    }

    private void load() throws Exception {
        List<Object[]> rows = Dao.history(search.getText(), (String) status.getSelectedItem());
        Ui.fill(model, rows);
        double fines = 0;
        for (Object[] r : rows) fines += ((Number) r[7]).doubleValue();
        total.setText("  Records: " + rows.size() + "     Total fines (shown rows): " + Ui.money(fines));
    }

    @Override public void refresh() { Ui.safe(this, this::load); }
}
