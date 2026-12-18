package kr.blackr.split.hook;

import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;

/** Reversible opaque cover in the existing stock panel window. */
public final class StockPanelCover {
    public interface Listener { void close(); }
    private ViewGroup parent;
    private Cover cover;
    void reserveRight(int pixels){
        if(cover==null || parent==null)return;
        ViewGroup.LayoutParams params=cover.getLayoutParams();
        int width=pixels==0?ViewGroup.LayoutParams.MATCH_PARENT:Math.max(1,parent.getWidth()-pixels);
        if(params.width!=width){params.width=width;cover.setLayoutParams(params);}
    }
    private boolean rounded = true;
    public void setRounded(boolean value) {
        rounded = value;
        if (cover != null) cover.setRounded(value);
    }
    private View windowRoot;
    private final android.graphics.drawable.Drawable seam = new android.graphics.drawable.Drawable() {
        private final android.graphics.Paint clear = new android.graphics.Paint();
        private final int[] windowPosition = new int[2], panelPosition = new int[2];
        { clear.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)); }
        @Override public void draw(android.graphics.Canvas canvas) {
            if (parent == null || cover == null || cover.getVisibility() != View.VISIBLE) return;
            windowRoot.getLocationOnScreen(windowPosition);
            parent.getLocationOnScreen(panelPosition);
            int width = panelPosition[0] - windowPosition[0];
            if (width != 4 || windowRoot.getWidth() - parent.getWidth() != width) return;
            int top = Math.max(0, panelPosition[1] - windowPosition[1]);
            canvas.drawRect(0, top, width, Math.min(windowRoot.getHeight(), top + parent.getHeight()), clear);
        }
        public void setAlpha(int alpha) {}
        public void setColorFilter(android.graphics.ColorFilter filter) {}
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    };
    private void showSeamMask() {
        if (windowRoot != null) {
            seam.setBounds(0, 0, windowRoot.getWidth(), windowRoot.getHeight());
            windowRoot.getOverlay().add(seam);
        }
    }
    private void hideSeamMask() {
        if (windowRoot != null) windowRoot.getOverlay().remove(seam);
    }
    private android.widget.Button restoreButton;

    /** Must be called on the window's UI thread; content must not already have a parent. */
    public boolean attach(ViewGroup root, View content, Listener listener) {
        if (parent != null || root == null || content == null || listener == null
                || content.getParent() != null || root.getWidth() <= 0 || root.getHeight() <= 0) return false;
        for (int i = 0; i < root.getChildCount(); i++) {
            if (root.getChildAt(i) instanceof Cover) return false;
        }
        Cover next = new Cover(root, listener);
        next.setRounded(rounded);
        try {
            next.addView(content, new FrameLayout.LayoutParams(-1, -1));
            root.addView(next, new ViewGroup.LayoutParams(-1, -1));
            parent = root;
            cover = next;
            windowRoot = root.getRootView();
            showSeamMask();
            return true;
        } catch (RuntimeException e) {
            hideSeamMask(); windowRoot = null; parent = null; cover = null;
            if (next.getParent() == root) root.removeView(next);
            if (content.getParent() == next) next.removeView(content);
            return false;
        }
    }

    static android.widget.Button switchButton(android.content.Context context, boolean light, String label){
        android.widget.Button button=new android.widget.Button(context){
            final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            final android.graphics.Path arrows=new android.graphics.Path();
            @Override protected void onDraw(android.graphics.Canvas canvas){
                float scale=Math.min(getWidth()/60f,getHeight()/56f)*31f/28f;
                int save=canvas.save();
                canvas.translate(getWidth()/2f-14*scale,getHeight()/2f-14*scale);
                canvas.scale(scale,scale);
                ink.setColor(getCurrentTextColor());ink.setStyle(android.graphics.Paint.Style.STROKE);
                ink.setStrokeWidth(2.1f);ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                ink.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                arrows.reset();arrows.moveTo(4,9);arrows.lineTo(23,9);
                arrows.moveTo(18,4);arrows.lineTo(23,9);arrows.lineTo(18,14);
                arrows.moveTo(24,19);arrows.lineTo(5,19);
                arrows.moveTo(10,14);arrows.lineTo(5,19);arrows.lineTo(10,24);
                canvas.drawPath(arrows,ink);canvas.restoreToCount(save);
            }
        };
        button.setContentDescription(label);
        button.setTextColor(UiColors.buttonText(light));
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        for(boolean pressed:new boolean[]{true,false}){
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(12);bg.setStroke(1,UiColors.buttonEdge(light));
            bg.setColor(UiColors.button(light,pressed));
            states.addState(pressed?new int[]{android.R.attr.state_pressed}:new int[]{},bg);
        }
        button.setBackground(states);
        return button;
    }

    /** Exposes stock children while keeping a small explicit return control. */
    public boolean showStock() {
        if(!attached()||restoreButton!=null)return false;
        final ViewGroup root=parent; final Cover owned=cover;
        boolean light=(root.getResources().getConfiguration().uiMode & 48)==16;
        android.widget.Button button=switchButton(root.getContext(),light,"커스텀 화면으로 전환");
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(60,56,android.view.Gravity.TOP|android.view.Gravity.RIGHT);
        params.setMargins(0,26,28,0);
        try {
            root.addView(button,params);restoreButton=button;owned.setVisibility(View.GONE);hideSeamMask();
            button.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showCustom();}});
            return true;
        } catch(RuntimeException e){ if(button.getParent()==root)root.removeView(button);restoreButton=null;owned.setVisibility(View.VISIBLE);return false; }
    }
    public void showCustom(){
        android.widget.Button button=restoreButton;restoreButton=null;
        if(button!=null && button.getParent() instanceof ViewGroup)((ViewGroup)button.getParent()).removeView(button);
        if(cover!=null && cover.getVisibility()!=View.VISIBLE){cover.setVisibility(View.VISIBLE);showSeamMask();}
    }
    public void setWarmerDimmed(boolean dimmed) {
        if (cover != null && cover.warmerDimmed != dimmed) {
            cover.warmerDimmed = dimmed;
            cover.invalidate();
        }
    }
    public boolean showingStock(){return restoreButton!=null;}
    public boolean attached() {
        return parent != null && cover != null && cover.getParent() == parent;
    }

    /** Removes only our views, preserving all stock children and their state. */
    public void release() {
        showCustom();
        hideSeamMask(); windowRoot = null;
        ViewGroup old = parent;
        Cover view = cover;
        parent = null;
        cover = null;
        if (view != null) {
            view.cancelGesture();
            if (old != null && view.getParent() == old) { old.requestDisallowInterceptTouchEvent(false); old.removeView(view); }
            view.removeAllViews();
        }
    }

    static final int INSET_X=24, INSET_Y=22, SQUARE_X=12, SQUARE_Y=10;
    private static final class Cover extends FrameLayout {
        private final Listener listener;
        private float startX, startY;
        private int pointer = -1;
        private boolean closing;
        private boolean warmerDimmed;
        Cover(ViewGroup root, Listener listener) {
            super(root.getContext());
            this.listener = listener;
            setBackgroundColor(Color.TRANSPARENT);
            clearEdge.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
            setClickable(true);
        }
        private final android.graphics.Path outline = new android.graphics.Path();
        /**
         * Widget margin inside the stock window. 2026-12-15 (the user): 24 px narrower and 20 px shorter than
         * before, shrunk around the centre. Rounded: 12 -> 24 left/right, 22 top/bottom; square: 12 / 10.
         */
        static final int INSET_X=StockPanelCover.INSET_X, INSET_Y=StockPanelCover.INSET_Y, SQUARE_X=StockPanelCover.SQUARE_X, SQUARE_Y=StockPanelCover.SQUARE_Y;
        private boolean rounded;
        private final android.graphics.Path outside=new android.graphics.Path();
        private final android.graphics.Paint clearEdge=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        void setRounded(boolean value) {
            if (rounded == value) return;
            rounded = value;
            int x = rounded ? INSET_X : SQUARE_X, y = rounded ? INSET_Y : SQUARE_Y;
            setPadding(x,y,x,y);
            updateOutline(getWidth(),getHeight());
            invalidate();
        }
        @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
            super.onSizeChanged(w,h,oldWidth,oldHeight);
            updateOutline(w,h);
        }
        private void updateOutline(int w,int h) {
            outline.reset();
            int x = rounded ? INSET_X : SQUARE_X, y = rounded ? INSET_Y : SQUARE_Y;
            if (w > 2*x && h > 2*y) {
                if (rounded) outline.addRoundRect(new android.graphics.RectF(x, y, w-x, h-y), BluetoothConnectionNotice.WIDGET_CORNER, BluetoothConnectionNotice.WIDGET_CORNER, android.graphics.Path.Direction.CW);
                else outline.addRect(x, y, w-x, h-y, android.graphics.Path.Direction.CW);
            } else {
                outline.addRect(0,0,w,h,android.graphics.Path.Direction.CW);
            }
            outside.reset();
            outside.setFillType(android.graphics.Path.FillType.EVEN_ODD);
            outside.addRect(0,0,w,h,android.graphics.Path.Direction.CW);
            outside.addPath(outline);
        }
        @Override public void draw(android.graphics.Canvas canvas) {
            canvas.drawPath(outside,clearEdge);
            int save=canvas.save();
            canvas.clipPath(outline);
            super.draw(canvas);
            if (warmerDimmed) canvas.drawColor(0x99000000);
            canvas.restoreToCount(save);
        }
        void cancelGesture() { pointer = -1; closing = false; }
        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            ViewParent parent = getParent();
            // The stock sliding container may otherwise take MOVE before this overlay sees it.
            if (action == MotionEvent.ACTION_DOWN && parent != null) parent.requestDisallowInterceptTouchEvent(true);
            boolean handled = super.dispatchTouchEvent(event);
            if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && parent != null)
                parent.requestDisallowInterceptTouchEvent(false);
            return handled;
        }
        static final boolean SWIPE_CLOSES = false;
        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pointer = event.getPointerId(0); startX = event.getX(); startY = event.getY(); closing = false;
                    return false;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    cancelGesture(); return false;
                case MotionEvent.ACTION_MOVE:
                    int index = event.findPointerIndex(pointer);
                    if (index < 0) return false;
                    float dx = event.getX(index) - startX, dy = event.getY(index) - startY;
                    // the user 2026-12-16: only the handle stows the widget; a sideways swipe belongs to the page (sub screens).
                    if (SWIPE_CLOSES && dx >= 48 && dx > Math.abs(dy) * 1.5f) { closing = true; return true; }
                    return false;
                case MotionEvent.ACTION_UP:
                    cancelGesture(); return false;
                default: return false;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                pointer = event.getPointerId(0); startX = event.getX(); startY = event.getY(); closing = false;
                return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE && !closing) {
                int index = event.findPointerIndex(pointer);
                if (index >= 0) {
                    float dx = event.getX(index) - startX, dy = event.getY(index) - startY;
                    closing = SWIPE_CLOSES && dx >= 48 && dx > Math.abs(dy) * 1.5f;
                }
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                boolean close = closing;
                cancelGesture();
                if (close) listener.close();
            } else if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) cancelGesture();
            return true;
        }
        @Override protected void onDetachedFromWindow() {
            ViewParent parent = getParent();
            if (parent != null) parent.requestDisallowInterceptTouchEvent(false);
            cancelGesture(); super.onDetachedFromWindow();
        }
    }
}
