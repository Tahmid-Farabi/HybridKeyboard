package android.view;
public class View { public static final int GONE=8,VISIBLE=0,LAYER_TYPE_SOFTWARE=1;
 public interface OnClickListener { void onClick(View v); }
 public static class MeasureSpec { public static int getSize(int s){return 0;} }
 public View(android.content.Context c){} public int getWidth(){return 0;} public int getHeight(){return 0;} public void invalidate(){} public void requestLayout(){}
 protected void onMeasure(int w,int h){} protected void onSizeChanged(int w,int h,int a,int b){} protected void onDraw(android.graphics.Canvas c){} public boolean onTouchEvent(MotionEvent e){return false;}
 public void computeScroll(){} protected final void setMeasuredDimension(int w,int h){} public void setClickable(boolean b){} public void setFocusable(boolean b){} public ViewParent getParent(){return null;}
 public void setBackgroundColor(int c){} public void setPadding(int a,int b,int c,int d){} public void setVisibility(int v){} public boolean performHapticFeedback(int f){return true;}
 public void getLocationInWindow(int[] l){} public void setLayerType(int t,android.graphics.Paint p){} public void setLayoutParams(ViewGroup.LayoutParams p){} public void setOnClickListener(OnClickListener l){} }
