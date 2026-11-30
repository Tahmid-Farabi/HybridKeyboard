package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG=1; public Paint(){} public Paint(int f){}
 public enum Style {FILL,STROKE,FILL_AND_STROKE} public enum Cap {ROUND,BUTT,SQUARE} public enum Join {ROUND,MITER,BEVEL} public enum Align {LEFT,CENTER,RIGHT}
 public void setStyle(Style s){} public void setStrokeWidth(float w){} public void setStrokeCap(Cap c){} public void setStrokeJoin(Join j){} public void setColor(int c){}
 public void setTextAlign(Align a){} public void setTextSize(float s){} public float getTextSize(){return 0;} public float measureText(String s){return 0;} public float ascent(){return 0;} public float descent(){return 0;}
 public void setShadowLayer(float r,float dx,float dy,int c){} public void clearShadowLayer(){} public void setFakeBoldText(boolean b){} public boolean hasGlyph(String s){return true;} }
