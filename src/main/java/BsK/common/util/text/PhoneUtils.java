package BsK.common.util.text;

/** Helpers for comparing phone numbers. The number is still stored the way it was typed. */
public final class PhoneUtils {

    private PhoneUtils() {
    }

    /**
     * Returns only the digits, with the country code +84 written as 0, or null when there is no real
     * number (blank or only zeros), so that such placeholders never count as the same phone.
     */
    public static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.matches("84\\d{9}")) {
            digits = "0" + digits.substring(2);
        }
        return digits.matches("0*") ? null : digits;
    }
}
