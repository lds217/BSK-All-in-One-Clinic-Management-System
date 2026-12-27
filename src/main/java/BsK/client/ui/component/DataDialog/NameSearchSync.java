package BsK.client.ui.component.DataDialog;

import java.util.function.BooleanSupplier;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * While a new item is being typed, copies its name into the search field after a short pause, so that
 * the list shows items that already exist.
 */
final class NameSearchSync {
    static final int DELAY_MS = 300;

    private final JTextField nameField;
    private final JTextField searchField;
    private final BooleanSupplier addingNew;
    private final Timer timer;
    private String filled = "";

    private NameSearchSync(JTextField nameField, JTextField searchField, BooleanSupplier addingNew) {
        this.nameField = nameField;
        this.searchField = searchField;
        this.addingNew = addingNew;
        timer = new Timer(DELAY_MS, e -> fillSearch());
        timer.setRepeats(false);
    }

    /** addingNew: false while an existing item is selected, whose name must not narrow the list. */
    static void install(JTextField nameField, JTextField searchField, BooleanSupplier addingNew) {
        NameSearchSync sync = new NameSearchSync(nameField, searchField, addingNew);
        nameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { sync.nameChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { sync.nameChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { sync.nameChanged(); }
        });
    }

    private void nameChanged() {
        if (addingNew.getAsBoolean()) {
            timer.restart();
        } else {
            timer.stop();
        }
    }

    private void fillSearch() {
        String name = nameField.getText().trim();
        // An emptied form only clears a search that came from here, not one the user typed.
        if (!addingNew.getAsBoolean() || (name.isEmpty() && !searchField.getText().equals(filled))) {
            return;
        }
        filled = name;
        if (!searchField.getText().equals(name)) {
            searchField.setText(name);
        }
    }
}
