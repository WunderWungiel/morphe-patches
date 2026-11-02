package io.github.wunderwungiel.patches.xianyu.runtime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Exact-match interface dictionary with numbered templates. Pure Java so it can be tested on the JVM.
 *
 * <p>Format: one {@code chinese<TAB>english} pair per line; blank lines and lines starting with {@code #}
 * are ignored; {@code \t}, {@code \n} and {@code \\} are escapes. In a template, {@code {#1}} matches a
 * number, {@code {*1}} matches any text and {@code {~1}} matches text that is itself translated when it is
 * a dictionary entry. The English side reuses the same markers. Text captured by {@code {*n}} is copied
 * through unchanged, so user content is never translated.
 */
public final class TranslationTable {
    private static final String ZERO_WIDTH_SPACE = "​";
    private static final int CACHE_SIZE = 4096;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([#*~])(\\d)\\}");
    private static final Object MISS = new Object();

    private final Map<String, String> exact = new HashMap<>();
    private final List<Template> templates = new ArrayList<>();
    private final Map<String, Object> cache = new LinkedHashMap<String, Object>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Object> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    private static final class Template {
        final Pattern pattern;
        final String english;
        final int[] groupOfNumber = new int[10];
        final boolean[] translated = new boolean[10];
        final int literalLength;

        Template(String chinese, String english) {
            this.english = english;
            StringBuilder regex = new StringBuilder();
            Matcher matcher = PLACEHOLDER.matcher(chinese);
            int last = 0;
            int group = 0;
            int literal = 0;
            while (matcher.find()) {
                String text = chinese.substring(last, matcher.start());
                literal += text.length();
                regex.append(Pattern.quote(text));
                int number = matcher.group(2).charAt(0) - '0';
                groupOfNumber[number] = ++group;
                translated[number] = "~".equals(matcher.group(1));
                regex.append("#".equals(matcher.group(1)) ? "([0-9][0-9.,]*)" : "(.+?)");
                last = matcher.end();
            }
            String tail = chinese.substring(last);
            literal += tail.length();
            regex.append(Pattern.quote(tail));
            this.pattern = Pattern.compile(regex.toString(), Pattern.DOTALL);
            this.literalLength = literal;
        }

        String apply(String text, TranslationTable table) {
            Matcher matcher = pattern.matcher(text);
            if (!matcher.matches()) return null;
            Matcher marker = PLACEHOLDER.matcher(english);
            StringBuffer out = new StringBuffer();
            while (marker.find()) {
                int number = marker.group(2).charAt(0) - '0';
                int group = groupOfNumber[number];
                String value = group == 0 ? marker.group() : matcher.group(group);
                if (translated[number]) {
                    String inner = table.lookupSegment(value);
                    if (inner != null) value = inner;
                }
                marker.appendReplacement(out, Matcher.quoteReplacement(value));
            }
            marker.appendTail(out);
            return out.toString();
        }
    }

    public static TranslationTable parse(InputStream input) throws IOException {
        TranslationTable table = new TranslationTable();
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            int tab = line.indexOf('\t');
            if (tab <= 0 || tab == line.length() - 1) continue;
            table.add(unescape(line.substring(0, tab)), unescape(line.substring(tab + 1)));
        }
        Collections.sort(table.templates, new Comparator<Template>() {
            @Override
            public int compare(Template a, Template b) {
                return b.literalLength - a.literalLength;
            }
        });
        return table;
    }

    private void add(String chinese, String english) {
        if (PLACEHOLDER.matcher(chinese).find()) templates.add(new Template(chinese, english));
        else exact.put(chinese, english);
    }

    private static String unescape(String raw) {
        if (raw.indexOf('\\') < 0) return raw;
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char next = raw.charAt(++i);
                out.append(next == 't' ? '\t' : next == 'n' ? '\n' : next);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** True when the text has a CJK ideograph; everything else is returned untouched without lookup. */
    public static boolean hasCjk(CharSequence text) {
        for (int i = 0, n = text.length(); i < n; i++) {
            char c = text.charAt(i);
            if (c >= 0x4e00 && c <= 0x9fff) return true;
        }
        return false;
    }

    /** Returns the English text, or {@code null} when the input is not interface text in this dictionary. */
    public String translate(String text) {
        if (text == null || !hasCjk(text)) return null;
        Object cached;
        synchronized (cache) {
            cached = cache.get(text);
        }
        if (cached == null) {
            String result = lookup(text);
            cached = result == null ? MISS : result;
            synchronized (cache) {
                cache.put(text, cached);
            }
        }
        return cached == MISS ? null : (String) cached;
    }

    private String lookup(String raw) {
        String text = raw.contains(ZERO_WIDTH_SPACE) ? raw.replace(ZERO_WIDTH_SPACE, "") : raw;
        String whole = lookupSegment(text);
        if (whole != null) return whole;
        String segments = translateSegments(text);
        if (segments != null) return segments;
        // Strings in resources often carry stray leading or trailing blanks; match the core and keep them.
        String core = trimBlanks(text);
        if (core.length() == text.length() || core.isEmpty()) return null;
        String inner = lookupSegment(core);
        if (inner == null) inner = translateSegments(core);
        if (inner == null) return null;
        int lead = text.indexOf(core);
        return text.substring(0, lead) + inner + text.substring(lead + core.length());
    }

    private static String trimBlanks(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isBlank(text.charAt(start))) start++;
        while (end > start && isBlank(text.charAt(end - 1))) end--;
        return text.substring(start, end);
    }

    private static boolean isBlank(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u3000' || c == '\u00a0';
    }

    private String lookupSegment(String text) {
        String hit = exact.get(text);
        if (hit != null) return hit;
        for (Template template : templates) {
            String result = template.apply(text, this);
            if (result != null) return result;
        }
        return null;
    }

    /** Translates {@code a|b|c} tag lists and multi-line labels piecewise; unmatched pieces are kept as they are. */
    private String translateSegments(String text) {
        if (text.indexOf('|') < 0 && text.indexOf('\uff5c') < 0 && text.indexOf('\n') < 0) return null;
        StringBuilder out = new StringBuilder();
        boolean changed = false;
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '|' || text.charAt(i) == '\uff5c' || text.charAt(i) == '\n') {
                String piece = text.substring(start, i);
                String core = piece.trim();
                String translated = core.isEmpty() ? null : lookupSegment(core);
                if (translated == null) {
                    out.append(piece);
                } else {
                    int lead = piece.indexOf(core);
                    out.append(piece, 0, lead).append(translated).append(piece, lead + core.length(), piece.length());
                    changed = true;
                }
                if (i < text.length()) out.append(text.charAt(i));
                start = i + 1;
            }
        }
        return changed ? out.toString() : null;
    }

    /** Result of translating the runs between span boundaries; {@code mapped[i]} is the new position of boundary i. */
    public static final class Runs {
        public final String text;
        public final int[] mapped;

        Runs(String text, int[] mapped) {
            this.text = text;
            this.mapped = mapped;
        }
    }

    /**
     * Translates each run between consecutive boundaries (ascending, first 0, last text length) on its own, keeping
     * surrounding whitespace. Returns {@code null} when no run changed. Used for styled text, where each run
     * has its own spans.
     */
    public Runs translateRuns(String text, int[] boundaries) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        int[] mapped = new int[boundaries.length];
        boolean changed = false;
        for (int i = 0; i + 1 < boundaries.length; i++) {
            mapped[i] = out.length();
            String run = text.substring(boundaries[i], boundaries[i + 1]);
            String core = run.trim();
            String translated = core.isEmpty() ? null : translate(core);
            if (translated == null) {
                out.append(run);
            } else {
                int lead = run.indexOf(core);
                out.append(run, 0, lead).append(translated).append(run, lead + core.length(), run.length());
                changed = true;
            }
        }
        mapped[boundaries.length - 1] = out.length();
        return changed ? new Runs(out.toString(), mapped) : null;
    }
}
