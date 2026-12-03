package library;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

class StudentsPanel extends JPanel implements Ui.Refreshable {
    private final DefaultTableModel model = Ui.model("ID", "Roll No", "Name", "Email");
    private final JTable table = Ui.table(model);
    private final JTextField roll = new JTextField(10), name = new JTextField(14),
            email = new JTextField(16), search = new JTextField(14);

    StudentsPanel() {
        super(new BorderLayout(6, 6));
        setBorder(new EmptyBorder(8, 8, 8, 8));
        search.addActionListener(e -> Ui.safe(this, this::load));
        add(Ui.row(new JLabel("Search (roll no / name):"), search, Ui.btn("Search", this::load)), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(Ui.row(new JLabel("Roll No"), roll, new JLabel("Name"), name, new JLabel("Email"), email,
                Ui.btn("Add Student", () -> {
                    Dao.addStudent(Ui.req(roll, "Roll No"), Ui.req(name, "Name"), email.getText().trim());
                    roll.setText(""); name.setText(""); email.setText("");
                    load();
                }),
                Ui.btn("Delete", () -> {
                    int id = Ui.selectedId(table, "student");
                    if (!Ui.confirm(this, "Delete the selected student?")) return;
                    Dao.deleteStudent(id); load();
                })), BorderLayout.SOUTH);
    }

    private void load() throws Exception { Ui.fill(model, Dao.students(search.getText())); }

    @Override public void refresh() { Ui.safe(this, this::load); }
}
