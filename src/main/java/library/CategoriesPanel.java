package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

class CategoriesPanel extends JPanel implements Ui.Refreshable {
    private final DefaultTableModel model = Ui.model("ID", "Category", "Books");
    private final JTable table = Ui.table(model);
    private final JTextField name = new JTextField(20);

    CategoriesPanel() {
        super(new BorderLayout(6, 6));
        setBorder(new EmptyBorder(8, 8, 8, 8));
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0)
                name.setText(Ui.str(model.getValueAt(table.convertRowIndexToModel(r), 1)));
        });
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(Ui.row(new JLabel("Category name"), name,
                Ui.btn("Add", () -> { Dao.addCategory(Ui.req(name, "Category name")); name.setText(""); load(); }),
                Ui.btn("Rename", () -> { Dao.renameCategory(Ui.selectedId(table, "category"), Ui.req(name, "Category name")); load(); }),
                Ui.btn("Delete", () -> {
                    int id = Ui.selectedId(table, "category");
                    if (!Ui.confirm(this, "Delete the selected category?")) return;
                    Dao.deleteCategory(id); name.setText(""); load();
                })), BorderLayout.SOUTH);
    }

    private void load() throws Exception { Ui.fill(model, Dao.categories()); }

    @Override public void refresh() { Ui.safe(this, this::load); }
}
