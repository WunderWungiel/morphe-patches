package io.github.wunderwungiel.patches.xianyu.runtime;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/** Static stand-ins for the framework calls that put text on screen; patched call sites invoke these. */
public final class TextSinks {
    private TextSinks() {}

    // Text typed into an input field is user content, not interface text.
    public static void setText(TextView view, CharSequence text) {
        view.setText(view instanceof EditText ? text : UiTranslator.t(text));
    }

    public static void setText(TextView view, CharSequence text, TextView.BufferType type) {
        view.setText(view instanceof EditText ? text : UiTranslator.t(text), type);
    }

    public static void setHint(TextView view, CharSequence hint) {
        view.setHint(UiTranslator.t(hint));
    }

    public static void setContentDescription(View view, CharSequence description) {
        view.setContentDescription(UiTranslator.t(description));
    }

    public static Toast makeText(Context context, CharSequence text, int duration) {
        return Toast.makeText(context, UiTranslator.t(text), duration);
    }

    public static void setToastText(Toast toast, CharSequence text) {
        toast.setText(UiTranslator.t(text));
    }
}
