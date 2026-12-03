package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Add / update / delete / search books and see how many copies are available. */
class BooksPanel extends JPanel implements Ui.Refreshable {
    private final DefaultTableModel model = Ui.model("ID", "Title", "Author", "ISBN", "Category", "Total", "Available");
    private final JTable table = Ui.table(model);
    private final JTextField title = new JTextField(16), author = new JTextField(12),
            isbn = new JTextField(10), search = new JTextField(16);
    private final JSpinner copies = new JSpinner(new SpinnerNumberModel(1, 0, 9999, 1));
    private final JComboBox<Ui.Item> category = new JComboBox<>();
    private final JCheckBox availOnly = new JCheckBox("Available only");
    private final JLabel stats = new JLabel(" ");

    BooksPanel() {
        super(new BorderLayout(6, 6));
        setBorder(new EmptyBorder(8, 8, 8, 8));
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        search.addActionListener(e -> Ui.safe(this, this::load));

        JPanel north = new JPanel(new GridLayout(0, 1));
        north.add(Ui.row(new JLabel("Search (title / author / ISBN / category):"), search, availOnly,
                Ui.btn("Search", this::load),
                Ui.btn("Reset", () -> { search.setText(""); availOnly.setSelected(false); load(); })));
        north.add(stats);

        JPanel south = new JPanel(new GridLayout(0, 1));
        south.add(Ui.row(new JLabel("Title"), title, new JLabel("Author"), author, new JLabel("ISBN"), isbn));
        south.add(Ui.row(new JLabel("Category"), category, new JLabel("Copies"), copies,
                Ui.btn("Add", this::onAdd), Ui.btn("Update", this::onUpdate),
                Ui.btn("Delete", this::onDelete), Ui.btn("Clear", this::onClear)));

        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    private Ui.Item cat() throws Exception {
        Object o = category.getSelectedItem();
        if (o == null) throw new Exception("Add a category first (Categories tab).");
        return (Ui.Item) o;
    }

    private void onAdd() throws Exception {
        Dao.addBook(Ui.req(title, "Title"), Ui.req(author, "Author"), isbn.getText().trim(),
                cat().id(), (Integer) copies.getValue());
        load();
        onClear();
    }

    private void onUpdate() throws Exception {
        int id = Ui.selectedId(table, "book");
        Dao.updateBook(id, Ui.req(title, "Title"), Ui.req(author, "Author"), isbn.getText().trim(),
                cat().id(), (Integer) copies.getValue());
        load();
    }

    private void onDelete() throws Exception {
        int id = Ui.selectedId(table, "book");
        if (!Ui.confirm(this, "Delete the selected book?")) return;
        Dao.deleteBook(id);
        load();
        onClear();
    }

    private void onClear() {
        table.clearSelection();
        title.setText(""); author.setText(""); isbn.setText(""); copies.setValue(1);
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        int m = table.convertRowIndexToModel(r);
        title.setText(Ui.str(model.getValueAt(m, 1)));
        author.setText(Ui.str(model.getValueAt(m, 2)));
        isbn.setText(Ui.str(model.getValueAt(m, 3)));
        String cat = Ui.str(model.getValueAt(m, 4));
        for (int i = 0; i < category.getItemCount(); i++)
            if (category.getItemAt(i).label().equals(cat)) category.setSelectedIndex(i);
        copies.setValue(Ui.id(model.getValueAt(m, 5)));
    }

    private void load() throws Exception {
        Ui.fill(model, Dao.books(search.getText(), availOnly.isSelected()));
        Object[] s = Dao.stats();
        int total = Ui.id(s[1]), avail = Ui.id(s[2]);
        stats.setText("  Titles: " + Ui.id(s[0]) + "     Total copies: " + total
                + "     Available: " + avail + "     Currently issued: " + (total - avail));
    }

    @Override public void refresh() {
        Ui.safe(this, () -> {
            Ui.Item selected = (Ui.Item) category.getSelectedItem();
            category.removeAllItems();
            for (Object[] r : Dao.categories()) {
                Ui.Item it = new Ui.Item(Ui.id(r[0]), Ui.str(r[1]));
                category.addItem(it);
                if (selected != null && selected.id() == it.id()) category.setSelectedItem(it);
            }
            load();
        });
    }
}
