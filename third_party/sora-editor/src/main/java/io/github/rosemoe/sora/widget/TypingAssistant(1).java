/*
 * Lumen: added to Sora Editor. Distributed under the LGPL-2.1, like the rest of this module.
 */
package io.github.rosemoe.sora.widget;

import androidx.annotation.NonNull;

/** Lets the host app handle typed text before the editor inserts it. */
public interface TypingAssistant {

    /**
     * @return true if the input was fully handled and must not be inserted by the editor.
     * Implementations that insert text must disable symbol completion to avoid recursion.
     */
    boolean onType(@NonNull CodeEditor editor, @NonNull CharSequence text);
}
