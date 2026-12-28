package BsK.server.service;

import BsK.common.util.text.TextUtils;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds patients by name. SQLite cannot compare Vietnamese letters, so the names are read and compared in Java
 * with {@link TextUtils#nameKey}: accents, upper/lower case and extra spaces do not matter.
 */
public final class PatientNames {

    private PatientNames() {
    }

    /**
     * The IDs of the patients found, as JSON arrays for use in SQL: {@code customer_id IN (SELECT value FROM json_each(?))}.
     *
     * @param all       every typed word is a word of the name or the start of one: "duy" finds Duy and Duyên,
     *                  "an" does not find Lan, "nguyen duy" finds Nguyễn Văn Duy
     * @param wholeWord those of them where every typed word is a whole word, for showing Duy before Duyên
     */
    public record Found(String all, String wholeWord) {
    }

    public static Found search(Connection conn, String typed) throws SQLException {
        String[] words = TextUtils.nameKey(typed).split(" ");
        List<Integer> all = new ArrayList<>();
        List<Integer> wholeWord = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(
                "SELECT customer_id, customer_last_name, customer_first_name FROM Customer")) {
            while (rs.next()) {
                String name = " " + TextUtils.nameKey(rs.getString(2) + " " + rs.getString(3)) + " ";
                if (Arrays.stream(words).allMatch(word -> name.contains(" " + word))) {
                    all.add(rs.getInt(1));
                    if (Arrays.stream(words).allMatch(word -> name.contains(" " + word + " "))) {
                        wholeWord.add(rs.getInt(1));
                    }
                }
            }
        }
        return new Found(all.toString(), wholeWord.toString());
    }
}
