package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.client.ui.component.common.PrescriptionInput;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrescriptionInputTest {

  /** Columns: quantity, price, total. The second row was saved before its price went up. */
  private static JTable table() {
    JTable table = new JTable(new DefaultTableModel(
        new Object[][] {{1, "1000", "1000"}, {"2", "3000", "4000"}, {"1", null, "0"}}, new Object[] {"SL", "Giá", "Tổng"}));
    PrescriptionInput.setUpQuantity(table, 0, 1, 2);
    return table;
  }

  private static void type(JTable table, int row, String text) {
    assertTrue(table.editCellAt(row, 0));
    ((JTextField) table.getEditorComponent()).setText(text);
  }

  @Test
  @DisplayName("a quantity typed without Enter is taken over and updates only the total of its row")
  void typedInTable() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JTable table = table();
      assertTrue(PrescriptionInput.finishEditing(table), "nothing is being typed");
      type(table, 0, " 5 ");
      assertTrue(PrescriptionInput.finishEditing(table));
      assertEquals("5", table.getValueAt(0, 0));
      assertEquals("5000", table.getValueAt(0, 2));
      assertEquals("4000", table.getValueAt(1, 2), "the old total stays while its quantity stays");
      type(table, 1, "2");
      assertTrue(PrescriptionInput.finishEditing(table));
      assertFalse(table.isEditing());
      assertEquals("4000", table.getValueAt(1, 2), "opened, but the quantity was not changed");
      type(table, 1, "3");
      assertTrue(PrescriptionInput.finishEditing(table));
      assertEquals("9000", table.getValueAt(1, 2));
      type(table, 2, "4");
      assertTrue(PrescriptionInput.finishEditing(table));
      assertEquals("0", table.getValueAt(2, 2), "no price");
    });
  }

  @Test
  @DisplayName("a quantity that is not a whole number from 1 is refused and changes nothing")
  void refusedInTable() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JTable table = table();
      for (String text : new String[] {"", "0", "-1", "abc", "1.5", "99999999999"}) {
        type(table, 0, text);
        assertFalse(PrescriptionInput.finishEditing(table), text);
        assertTrue(table.isEditing(), text);
        table.getCellEditor().cancelCellEditing();
        assertEquals(1, table.getValueAt(0, 0));
        assertEquals("1000", table.getValueAt(0, 2));
      }
    });
  }

  @Test
  @DisplayName("amounts are shown in groups of three digits, and anything that is no number as it is")
  void shownAmounts() {
    char comma = java.text.DecimalFormatSymbols.getInstance().getGroupingSeparator();
    assertEquals("320" + comma + "000", PrescriptionInput.amount("320000"));
    assertEquals("1" + comma + "250" + comma + "000", PrescriptionInput.amount("1250000.0"));
    assertEquals("0", PrescriptionInput.amount("0"));
    assertEquals("", PrescriptionInput.amount(""));
    assertEquals("", PrescriptionInput.amount(null));
    assertEquals("abc", PrescriptionInput.amount("abc"));
  }

  @Test
  @DisplayName("a number typed in a spinner is taken over, or refused with a message if it is out of range")
  void typedInSpinner() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JSpinner spinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
      PrescriptionInput.keepTypedText(spinner);
      JTextField field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
      field.setText("7");
      assertNull(PrescriptionInput.commit(spinner, "Số lượng"));
      assertEquals(7, spinner.getValue());
      for (String text : new String[] {"0", "150", "abc", ""}) {
        field.setText(text);
        assertEquals("Số lượng phải là số từ 1 đến 100.", PrescriptionInput.commit(spinner, "Số lượng"), text);
        assertEquals(7, spinner.getValue());
      }
      PrescriptionInput.set(spinner, 7);
      assertEquals("7", field.getText(), "the refused text is gone");
      PrescriptionInput.set(spinner, 120);
      assertNull(PrescriptionInput.commit(spinner, "Số lượng"), "set by the program, not typed");
    });
  }
}
