package android.view.inputmethod;
public interface InputConnection { CharSequence getTextBeforeCursor(int n,int f); CharSequence getSelectedText(int f); boolean deleteSurroundingText(int a,int b); boolean commitText(CharSequence t,int p);
 boolean beginBatchEdit(); boolean endBatchEdit(); boolean performEditorAction(int a); int getCursorCapsMode(int r); }
