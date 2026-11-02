package io.github.wunderwungiel.patches.xianyu.runtime;

import android.app.Application;
import android.text.Editable;
import android.text.Spanned;
import android.text.SpannableString;
import android.text.style.ClickableSpan;
import android.util.Log;

import java.io.InputStream;
import java.util.Arrays;
import java.util.TreeSet;

/**
 * Entry point for translated interface text. Strings (and whole-string styled text) found in the dictionary
 * are replaced; everything else, including user-editable text, is returned unchanged. Any failure leaves
 * the app untouched.
 */
public final class UiTranslator {
    private static final String TAG = "XianyuTranslator";
    private static final String ASSET = "morphe/xianyu/en.tsv";
    private static volatile TranslationTable table;
    private static volatile boolean failed;

    private UiTranslator() {}

    public static CharSequence t(CharSequence text) {
        if (text instanceof String) {
            TranslationTable current = table();
            if (current == null) return text;
            String translated = current.translate((String) text);
            return translated == null ? text : translated;
        }
        // Editable is what users type; it must never be rewritten.
        if (text instanceof Spanned && !(text instanceof Editable)) return translateSpanned((Spanned) text);
        return text;
    }

    /**
     * Translates styled text. A whole-string match keeps spans covering the whole text; otherwise each run between
     * span boundaries is translated on its own and every span is moved onto its translated run, so colored
     * fragments and clickable links keep working.
     */
    private static CharSequence translateSpanned(Spanned spanned) {
        if (!TranslationTable.hasCjk(spanned)) return spanned;
        TranslationTable current = table();
        if (current == null) return spanned;
        String plain = spanned.toString();
        int length = spanned.length();
        Object[] spans = spanned.getSpans(0, length, Object.class);
        String whole = current.translate(plain);
        if (whole != null && !hasPartialClickable(spanned, spans, length)) {
            SpannableString result = new SpannableString(whole);
            for (Object span : spans) {
                if (spanned.getSpanStart(span) == 0 && spanned.getSpanEnd(span) == length) {
                    result.setSpan(span, 0, whole.length(), spanned.getSpanFlags(span));
                }
            }
            return result;
        }
        TreeSet<Integer> points = new TreeSet<Integer>();
        points.add(0);
        points.add(length);
        for (Object span : spans) {
            points.add(spanned.getSpanStart(span));
            points.add(spanned.getSpanEnd(span));
        }
        int[] boundaries = new int[points.size()];
        int index = 0;
        for (int point : points) boundaries[index++] = point;
        TranslationTable.Runs runs = current.translateRuns(plain, boundaries);
        if (runs == null) return spanned;
        SpannableString result = new SpannableString(runs.text);
        for (Object span : spans) {
            int start = runs.mapped[Arrays.binarySearch(boundaries, spanned.getSpanStart(span))];
            int end = runs.mapped[Arrays.binarySearch(boundaries, spanned.getSpanEnd(span))];
            result.setSpan(span, start, end, spanned.getSpanFlags(span));
        }
        return result;
    }

    private static boolean hasPartialClickable(Spanned spanned, Object[] spans, int length) {
        for (Object span : spans) {
            if (span instanceof ClickableSpan
                && (spanned.getSpanStart(span) != 0 || spanned.getSpanEnd(span) != length)) return true;
        }
        return false;
    }

    private static TranslationTable table() {
        TranslationTable current = table;
        if (current != null || failed) return current;
        synchronized (UiTranslator.class) {
            if (table != null || failed) return table;
            try {
                Application application = (Application) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
                if (application == null) return null; // Too early; try again on the next call.
                try (InputStream input = application.getAssets().open(ASSET)) {
                    table = TranslationTable.parse(input);
                }
            } catch (Throwable error) {
                failed = true;
                Log.w(TAG, "Interface translation disabled", error);
            }
            return table;
        }
    }
}
