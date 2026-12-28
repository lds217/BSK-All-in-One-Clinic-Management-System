package BsK.server.service;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the template that the notes of a visit were written from. A template is mostly fixed text that the
 * doctor completes, so the right one shares most of its words with the notes.
 */
final class TemplateMatcher {

    /** Share of common words needed for a match. */
    private static final double MIN_SIMILARITY = 0.6;
    /** Shorter notes say too little. */
    private static final int MIN_WORDS = 8;

    private static final Pattern UNICODE = Pattern.compile("\\\\u(-?\\d+)\\??");
    private static final Pattern HEX = Pattern.compile("\\\\'([0-9a-fA-F]{2})");
    private static final Pattern HEADER = Pattern.compile("\\{\\\\(fonttbl|colortbl|stylesheet|info).*?\\}\\}?", Pattern.DOTALL);
    private static final Pattern CONTROL = Pattern.compile("\\\\[a-z]+-?\\d* ?|[{}]");
    private static final Pattern WORD = Pattern.compile("\\w{2,}", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Charset WINDOWS = Charset.forName("windows-1252");

    private record Entry(int templateId, Set<String> words) {}

    private final List<Entry> templates = new ArrayList<>();

    void add(int templateId, String content) {
        Set<String> words = words(content);
        if (!words.isEmpty()) {
            templates.add(new Entry(templateId, words));
        }
    }

    /** The ID of the most similar template, or null if none is similar enough or two are equally similar. */
    Integer match(String notes) {
        Set<String> words = words(notes);
        if (words.size() < MIN_WORDS) {
            return null;
        }
        Integer best = null;
        double bestSimilarity = 0;
        for (Entry template : templates) {
            long common = template.words().stream().filter(words::contains).count();
            double similarity = common / (double) (words.size() + template.words().size() - common);
            if (similarity > bestSimilarity) {
                bestSimilarity = similarity;
                best = template.templateId();
            } else if (similarity == bestSimilarity) {
                best = null;
            }
        }
        return bestSimilarity >= MIN_SIMILARITY ? best : null;
    }

    /** The different words of a text, which may be RTF. */
    static Set<String> words(String text) {
        String plain = text == null ? "" : text;
        if (plain.startsWith("{\\rtf")) {
            plain = UNICODE.matcher(plain).replaceAll(m ->
                    Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(m.group(1)))));
            plain = HEX.matcher(plain).replaceAll(m -> Matcher.quoteReplacement(
                    new String(new byte[] {(byte) Integer.parseInt(m.group(1), 16)}, WINDOWS)));
            plain = HEADER.matcher(plain).replaceAll("");
            plain = CONTROL.matcher(plain).replaceAll(" ");
        }
        Set<String> words = new HashSet<>();
        Matcher matcher = WORD.matcher(plain.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }
}
