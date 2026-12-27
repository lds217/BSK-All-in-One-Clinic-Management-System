package BsK.client.ui.component.common.AddDialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import BsK.common.packet.req.AddPatientRequest;
import BsK.common.packet.res.PatientMatch;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DuplicatePatientPromptTest {
  private static final AddPatientRequest ENTERED =
      new AddPatientRequest("An", "Lê", 0L, "0911111111", "Street", "Nam", null);

  private static PatientMatch match(int id, boolean phone, boolean cccd, boolean name) {
    return new PatientMatch(id, "Lê An", 0L, "0911111111", "Old street", "Nam", "", phone, cccd, name);
  }

  private static AddPatientRequest answer(int overwriteId, boolean createAnyway) {
    return new AddPatientRequest("An", "Lê", 0L, "0911111111", "Street", "Nam", null, overwriteId, createAnyway);
  }

  @Test
  @DisplayName("adding a new patient is offered only when just the name and birth year match")
  void offeredButtons() {
    var create = DuplicatePatientPrompt.CREATE;
    assertEquals(true, DuplicatePatientPrompt.buttons(List.of(match(5, false, false, true))).contains(create));
    assertEquals(false, DuplicatePatientPrompt.buttons(List.of(match(5, true, false, true))).contains(create));
    assertEquals(false, DuplicatePatientPrompt.buttons(List.of(match(5, false, true, false))).contains(create));
    assertEquals(false, DuplicatePatientPrompt.buttons(
        List.of(match(5, false, false, true), match(6, true, false, false))).contains(create));
  }

  @Test
  @DisplayName("the answer keeps the entered data and names exactly the selected patient")
  void decisions() {
    var matches = List.of(match(5, false, false, true), match(6, false, false, true));
    assertEquals(answer(5, false), DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.OVERWRITE, 1));
    assertEquals(answer(6, false), DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.OVERWRITE, 2));
    assertEquals(answer(0, true), DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.CREATE, 1));
    assertNull(DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.CANCEL, 1));
    assertNull(DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.OVERWRITE, 0), "entered data");
    assertNull(DuplicatePatientPrompt.decide(ENTERED, matches, DuplicatePatientPrompt.OVERWRITE, -1), "no selection");
  }

  @Test
  @DisplayName("the table compares the entered data with the matches, and only a match can be selected")
  void table() {
    var table = DuplicatePatientPrompt.createTable(ENTERED, List.of(match(5, true, false, true), match(6, false, true, false)));
    assertEquals(3, table.getRowCount());
    assertEquals("Lê An", table.getValueAt(0, 1));
    assertEquals("SĐT, họ tên + năm sinh", table.getValueAt(1, 7));
    assertEquals("CCCD", table.getValueAt(2, 7));
    assertEquals(1, table.getSelectedRow());
    table.setRowSelectionInterval(0, 0);
    assertEquals(1, table.getSelectedRow());
    table.setRowSelectionInterval(2, 2);
    assertEquals(2, table.getSelectedRow());
  }
}
