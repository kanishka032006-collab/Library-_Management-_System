package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Issue books to students and return them (with late-fine calculation). */
class CirculationPanel extends JPanel implements Ui.Refreshable {
    private final JComboBox<Ui.Item> books = new JComboBox<>(), students = new JComboBox<>();
    private final JSpinner days = new JSpinner(new SpinnerNumberModel(Dao.LOAN_DAYS, 1, 90, 1));
    private final DefaultTableModel model = Ui.model("Issue ID", "Book", "Student", "Roll No", "Issued", "Due", "Days Late", "Fine");
    private final JTable table = Ui.table(model);

    CirculationPanel() {
        super(new BorderLayout(6, 6));
        setBorder(new EmptyBorder(8, 8, 8, 8));
        books.setPrototypeDisplayValue(new Ui.Item(0, "A reasonably long book title (99 available)"));
        students.setPrototypeDisplayValue(new Ui.Item(0, "CS2024-001 - A Reasonably Long Student Name"));

        JPanel north = new JPanel(new GridLayout(0, 1));
        north.add(Ui.row(new JLabel("<html><b>Issue a book</b> &nbsp; (fine: " + Ui.money(Dao.FINE_PER_DAY)
                + " per day after the due date)</html>")));
        north.add(Ui.row(new JLabel("Book"), books, new JLabel("Student"), students,
                new JLabel("Days"), days, Ui.btn("Issue Book", this::onIssue)));
        north.add(Ui.row(new JLabel("<html><b>Currently issued books</b></html>")));

        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(Ui.row(Ui.btn("Return Selected Book", this::onReturn)), BorderLayout.SOUTH);
    }

    private void onIssue() throws Exception {
        Ui.Item b = (Ui.Item) books.getSelectedItem(), s = (Ui.Item) students.getSelectedItem();
        if (b == null) throw new Exception("No book with available copies.");
        if (s == null) throw new Exception("Add a student first (Students tab).");
        Dao.issueBook(b.id(), s.id(), (Integer) days.getValue());
        JOptionPane.showMessageDialog(this, "Book issued.");
        load();
    }

    private void onReturn() throws Exception {
        int id = Ui.selectedId(table, "issued book");
        double so_far = ((Number) model.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 7)).doubleValue();
        String msg = so_far > 0 ? "Return this book? Late fine: " + Ui.money(so_far) : "Return this book?";
        if (!Ui.confirm(this, msg)) return;
        double fine = Dao.returnBook(id);
        JOptionPane.showMessageDialog(this, fine > 0 ? "Returned late. Fine to collect: " + Ui.money(fine)
                : "Returned on time. No fine.");
        load();
    }

    private void load() throws Exception {
        Object selB = books.getSelectedItem(), selS = students.getSelectedItem();
        books.removeAllItems();
        for (Object[] r : Dao.books("", true))
            books.addItem(new Ui.Item(Ui.id(r[0]), r[1] + " (" + r[6] + " available)"));
        students.removeAllItems();
        for (Object[] r : Dao.students(""))
            students.addItem(new Ui.Item(Ui.id(r[0]), r[1] + " - " + r[2]));
        restore(books, selB); restore(students, selS);
        Ui.fill(model, Dao.activeIssues());
    }

    private static void restore(JComboBox<Ui.Item> box, Object old) {
        if (!(old instanceof Ui.Item o)) return;
        for (int i = 0; i < box.getItemCount(); i++)
            if (box.getItemAt(i).id() == o.id()) { box.setSelectedIndex(i); return; }
    }

    @Override public void refresh() { Ui.safe(this, this::load); }
}
