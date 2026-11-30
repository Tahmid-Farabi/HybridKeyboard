package android.inputmethodservice;
public class InputMethodService extends android.content.Context { public void onCreate(){} public boolean onEvaluateFullscreenMode(){return false;} public android.view.View onCreateInputView(){return null;}
 public void onStartInputView(android.view.inputmethod.EditorInfo i,boolean r){} public void onFinishInputView(boolean f){} public void onCurrentInputMethodSubtypeChanged(android.view.inputmethod.InputMethodSubtype s){}
 public void onUpdateSelection(int a,int b,int c,int d,int e,int f){} public android.view.inputmethod.InputConnection getCurrentInputConnection(){return null;} public void sendDownUpKeyEvents(int k){} }
