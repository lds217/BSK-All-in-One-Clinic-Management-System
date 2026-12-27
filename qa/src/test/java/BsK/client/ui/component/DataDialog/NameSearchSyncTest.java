package BsK.client.ui.component.DataDialog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NameSearchSyncTest {
  private final JTextField name = new JTextField();
  private final JTextField search = new JTextField();
  private volatile boolean addingNew = true;

  @BeforeEach
  void install() {
    NameSearchSync.install(name, search, () -> addingNew);
  }

  private void type(JTextField field, String text) throws Exception {
    SwingUtilities.invokeAndWait(() -> field.setText(text));
  }

  private String searchAfterPause() throws Exception {
    Thread.sleep(NameSearchSync.DELAY_MS + 400);
    String[] text = new String[1];
    SwingUtilities.invokeAndWait(() -> text[0] = search.getText());
    return text[0];
  }

  @Test
  @DisplayName("the name of a new item is copied to the search field, trimmed, and cleared with the form")
  void copiesName() throws Exception {
    type(name, " Para ");
    assertEquals("Para", searchAfterPause());
    type(name, "");
    assertEquals("", searchAfterPause());
  }

  @Test
  @DisplayName("clearing the form keeps a search that the user typed")
  void keepsOwnSearch() throws Exception {
    type(name, "Para");
    searchAfterPause();
    type(search, "Vitamin");
    type(name, "");
    assertEquals("Vitamin", searchAfterPause());
  }

  @Test
  @DisplayName("selecting an existing item does not change the search, even just after typing")
  void ignoresSelectedItem() throws Exception {
    type(search, "vita");
    type(name, "Para");
    addingNew = false;
    type(name, "Vitamin C");
    assertEquals("vita", searchAfterPause());
  }
}
