package kr.blackr.split.climate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Seat and steering controls. Values come from confirmed climate callbacks. */
public final class ClimateCard extends LinearLayout {
    public interface Actions { void request(int action); }
    private final Tile[] seats = new Tile[8];
    private final Tile wheel;
    private final LinearLayout rearCool;
    private final TextView status;

    public ClimateCard(Context context, boolean light, final Actions actions) {this(context,light,actions,light?0xff45545f:0xff20242b);}
    public ClimateCard(Context context,boolean light,Actions actions,int surface){
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(surface);
        labelColor=android.graphics.Color.red(surface)*299+android.graphics.Color.green(surface)*587+android.graphics.Color.blue(surface)*114>145000?0xff162027:0xfff3f5f4;
        TextView title = label(context, "열선 / 통풍", 34);
        title.setGravity(Gravity.CENTER);
        addView(title, new LayoutParams(-1, 102));
        View divider = new View(context);
        divider.setBackgroundColor(0x668899aa);
        LayoutParams line = new LayoutParams(-1, 1);
        line.setMargins(36, 0, 36, 0);
        addView(divider, line);
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(VERTICAL);
        body.setGravity(Gravity.CENTER);body.setPadding(36,0,36,0);
        addView(body, new LayoutParams(-1, 0, 1));
        int background = tileColor(surface,light);
        addNames(body, "운전석", "동승석");
        addRow(body, context, actions, background, 0, 2);
        LinearLayout wheelRow = row(context);
        wheel = new Tile(context, background, true, true);
        wheel.setContentDescription("핸들 열선");
        wheel.setOnClickListener(new OnClickListener(){public void onClick(View view){actions.request(9);}});
        addTile(wheelRow, wheel);
        body.addView(wheelRow,new LayoutParams(-1,-2));
        addRow(body, context, actions, background, 1, 3);
        addNames(body, "뒷좌석 왼쪽", "뒷좌석 오른쪽");
        addRow(body, context, actions, background, 4, 6);
        rearCool=addRow(body, context, actions, background, 5, 7);
        status = label(context, "연결 중", 15);
        status.setGravity(Gravity.CENTER);
        addView(status, new LayoutParams(-1, 32));
        render(null);
    }

    private static LinearLayout row(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        return row;
    }
    private final int labelColor;
    private TextView label(Context c, String text, int size) {
        TextView view = new TextView(c);view.setText(text);view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);view.setTextColor(labelColor);
        try {view.setTypeface(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"));}
        catch(RuntimeException ignored) { }
        return view;
    }
    private void addNames(LinearLayout body, String left, String right) {
        LinearLayout row=row(body.getContext());
        for(String value:new String[]{left,right}) {
            TextView text=label(body.getContext(),value,24);text.setGravity(Gravity.CENTER);
            row.addView(text,new LayoutParams(0,40,1));
        }
        body.addView(row,new LayoutParams(-1,-2));
    }
    private static void addTile(LinearLayout row, Tile tile) {
        LinearLayout cell=row(row.getContext());
        row.addView(cell,new LayoutParams(0,-2,1));
        float side=tile.wheel?.325f:.15f;
        cell.addView(new View(row.getContext()),new LayoutParams(0,1,side));
        LayoutParams p=new LayoutParams(0,76,1-2*side);p.setMargins(0,6,0,6);cell.addView(tile,p);
        cell.addView(new View(row.getContext()),new LayoutParams(0,1,side));
    }
    private LinearLayout addRow(LinearLayout body,Context c,final Actions actions,int color,int left,int right) {
        LinearLayout row=row(c);
        for(final int i:new int[]{left,right}) {
            final boolean heat=(i%2)==0;
            Tile tile=new Tile(c,color,heat,false);seats[i]=tile;tile.faceRight=i%4>=2;
            String[] names={"운전석 열선","운전석 통풍","동승석 열선","동승석 통풍",
                    "뒷좌석 왼쪽 열선","뒷좌석 왼쪽 통풍","뒷좌석 오른쪽 열선","뒷좌석 오른쪽 통풍"};
            tile.setContentDescription(names[i]);
            tile.setOnClickListener(new OnClickListener(){public void onClick(View view){actions.request(i+1);}});
            addTile(row,tile);
        }
        body.addView(row,new LayoutParams(-1,-2));
        return row;
    }
    public void render(int[] state) {
        boolean valid=state!=null&&state.length==12;
        status.setVisibility(valid?GONE:VISIBLE);
        for(int i=0;i<seats.length;i++) {
            boolean rear=i>=4;
            int side=(i%4)/2;
            int option=valid?(rear?state[8+side]:state[side]):0;
            int current=valid?(rear?state[10+side]:state[2+side]):0;
            boolean heat=i%2==0;
            boolean supported=valid&&(!rear||state[7]==1)&&(heat?(option==1||option==2||option==5||option==6):(option==3||option==4||option==5||option==6));
            seats[i].setVisibility(!valid||supported?VISIBLE:INVISIBLE);
            seats[i].setEnabled(supported);
            seats[i].render(current,option,rear&&heat);
        }
        rearCool.setVisibility(valid && (seats[5].isEnabled() || seats[7].isEnabled()) ? VISIBLE : GONE);
        wheel.setEnabled(valid&&state[4]==1);
        wheel.setVisibility(!valid||state[4]==1?VISIBLE:INVISIBLE);
        wheel.on=valid&&state[5]==1;
        wheel.invalidate();
    }

    /**
     * 2026-12-17: the tiles were always ccNC slate, also on the white Pleos panel (dark slate buttons on white).
     * They follow the panel colour now: a pale panel gets pale tiles with dark symbols, the neutral dark
     * Pleos panel gets neutral dark tiles, a ccNC palette keeps the slate.
     */
    static boolean pale(int color){return android.graphics.Color.red(color)*299+android.graphics.Color.green(color)*587+android.graphics.Color.blue(color)*114>145000;}
    static int tileColor(int surface,boolean light){
        int r=android.graphics.Color.red(surface),g=android.graphics.Color.green(surface),b=android.graphics.Color.blue(surface);
        if(pale(surface))return android.graphics.Color.rgb(Math.max(0,r-15),Math.max(0,g-15),Math.max(0,b-12));
        boolean neutral=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=8;
        if(neutral && r<48)return 0xff313236;
        return light?0xff50616d:0xff354651;
    }
    /** Pleos: rounder tiles with a thin edge line, like the other Pleos cards (2026-12-17). */
    public void setPleos(boolean pleos){
        if(wheel!=null){wheel.round=pleos;wheel.invalidate();}
        for(Tile tile:seats)if(tile!=null){tile.round=pleos;tile.invalidate();}
    }
    private static final class Tile extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final int background;final boolean heat,wheel;
        int level,steps=3;boolean on,faceRight,round;
        Tile(Context c,int background,boolean heat,boolean wheel){super(c);this.background=background;this.heat=heat;this.wheel=wheel;setClickable(true);}
        @Override public void setPressed(boolean pressed) {
            if (isPressed() == pressed) return;
            super.setPressed(pressed);
            float scale = pressed ? 0.95f : 1f;
            animate().scaleX(scale).scaleY(scale).setDuration(pressed ? 80 : 130).start();
            invalidate();
        }
        void render(int state,int option,boolean rearHeat){
            steps=option==1||option==3||option==5?2:3;
            int raw=heat?state-5:state-2;
            level=raw<1||raw>3?0:steps==2?(raw==1?1:raw==3?2:0):raw;
            if(rearHeat){steps=2;level=Math.min(level,2);}
            invalidate();
        }
        private final RectF iconBounds = new RectF();
        private void drawClimateSymbol(Canvas canvas, Paint paint, float x, float y, float size, boolean heat, boolean wheel) {
            iconBounds.set(x-size/2, y-size/2, x+size/2, y+size/2);
            paint.setStyle(Paint.Style.FILL);
            paint.setFilterBitmap(true);
            canvas.drawBitmap(wheel ? ClimateArtwork.WHEEL : heat ? ClimateArtwork.HEAT : ClimateArtwork.COOL, null, iconBounds, paint);
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float w=getWidth(),h=getHeight();
            boolean paleTile=pale(background);
            paint.setStyle(Paint.Style.FILL);paint.setColor(isPressed()?(paleTile?0xffd9dade:0xff283840):background);
            float corner=round?Math.min(24f,h/2f):h*.12f;
            canvas.drawRoundRect(new RectF(0,0,w,h),corner,corner,paint);
            if(round){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setColor(paleTile?0xffe4e4e8:0xff444549);
                canvas.drawRoundRect(new RectF(.5f,.5f,w-.5f,h-.5f),corner,corner,paint);}
            int ink=(wheel?on:level>0)?(heat?(paleTile?0xffe46a1f:0xffffbc88):(paleTile?0xff1795c4:0xff8ee2fa)):(paleTile?0xff1b1e22:0xfff3f5f4);
            paint.setColor(ink);paint.setAlpha(isEnabled()?255:100);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2,h*.045f));paint.setStrokeCap(Paint.Cap.ROUND);
            float x=w*.40f,y=h*.5f,r=21;
            canvas.save();
            if(faceRight)canvas.scale(-1f,1f,x,y);
            drawClimateSymbol(canvas,paint,x,y,r*2,heat,wheel);
            canvas.restore();
            paint.setStyle(Paint.Style.FILL);
            int count=wheel?1:steps;
            int active=wheel?(on?1:0):level;
            for(int i=0;i<count;i++){paint.setColor(i<active?ink:(paleTile?0xffb4b8bf:0xff82919a));paint.setAlpha(isEnabled()?255:100);float p=y+(count-1)*4-i*8;canvas.drawRoundRect(new RectF(x+r+15,p-2.5f,x+r+31,p+2.5f),h*.035f,h*.035f,paint);}
        }
    }
    static final class ClimateArtwork {
        private static android.graphics.Bitmap mask(String encoded) {
            byte[] data = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT);
            return android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length).extractAlpha();
        }
        static final android.graphics.Bitmap SEAT = mask("iVBORw0KGgoAAAANSUhEUgAAABoAAAAaCAYAAACpSkzOAAABqElEQVR42tWWvUoDQRDHf/Eu3kWREBCEYKGWomBrbxOw8XksBPExLPUtRKy1kEBqCSJBQRENyXlgXJtdGM/Zu42g4MByM7e7859vtmaM4S9ohj8iH1Ak+FbJ/UYoUM0TugiYiO+veTQpfMtocRqgtrK3HGjs4zRAA2XvborIaLnaBY6BDYDY/kyA3KMgU/giZUo0ToCmNbjnPMoDFGQBFepoxYJUFkNDeFpFWsGYsqpLFOvzH1bdLfDgA3r3KFqqqESt6jrAwpdCM8bI1RZ8UtgrW5Hgt4wxI7vujTGbxphvORoo3mrJTjx5WgNOxf8n4KZqqGZKsl0+Zj3Ah8A6MLTyNTAqAkVTTIFhASS302UHGAMpMAd0tWKommtyis8L3lXmqgVwRoyBnjsUe6a21pTPQh4pZ9tA3fJ1oC89iiua7wjYc3GuIOflm50KF7KX4pKLHWDfhiCUZO4upeFlQAPgRVjpKBVykU9Ffrqhb4au7YmmUJIqSiXvwtZ3/RP6ODkAruzlurIoyG7snBXzWgt4brWAbatoogzlDyHHwCtwHvo4+b/vuk8IJa5ZA8o4BwAAAABJRU5ErkJggg==");
        static final android.graphics.Bitmap WHEEL = mask("iVBORw0KGgoAAAANSUhEUgAAAB0AAAAdCAYAAABWk2cPAAACmUlEQVR42sWXPWgUQRTHf+cJuSQm4TAaIggnKAQloATkxEIURPws0igohMNKAhYWdsJBGhsLOYKNlZ3aqcHC5gohJn4cFidWBsTiFIULh0aL8Ld5S96tu3t7GOPAMLtvZ+b/vv5vZjOS2Oi2aR32yG40aBF4BeRD8hpQ+Vegd4Ah4HlIkSHgNLBzvUFLtjlAr4EFigTt0d+CDgLbXRxvRFhddIpgz8Vw3NOAHgFmgXlgCTgIrAIzwLLNmQOu2Pc5ky3bnCWbv9YkxfW8pLuSvmutNSRN2PespA/WB9y6kslqcXvHWbrbkuMy0GfaXwLGgdcR8/fZ2JMqUBGa7JFUd5ZNJnij4qzqcR4KPFAyj7Sti9po0QDrkgoJgEjqdwDFGGXoBHrNWTjWATDoNQOoONmIUyYxpnmLIZZ177vk7Rv3vMtlcCJPDwN7gXfAvS7KYMDLZyHOpqq9R22cB1opQS86nn6KOADOdsreJxbPqZSx9LzsDcmKocRq65sd/hYbGzFWjQGnLAQ54DOwYKFYDc19kZanAVVORvB21jI6aL5KLUq6EGHRdaPdRBJl7tsm0/Y+LOmmpKYDath7MDadAlVJ591+9bhwZdx15Qzw2NyWs6z8YUn1Efhirv/lHDUM9BtFClYygzUDQB04FHa/j+lT4KXV0Zad/AvAW+ArsJJwXRm0A/sAcNwM6AMeRsT7j4o05SrSeJdZHPQZV0ZH05TBrIttQ9KxLgFvuQSLPSiihCOmZZA401EnRagXnLKSVE6an7RJNUSLq5L2S9ohaatR6YSk2yE6lTt5pJO7yhH8bJgnmmpvVVOiYxgyKW74BWASOGdVKWfyn8A3u+M+iLv5RbVMl78V24BRo1rLivxKt3fXzP/4l/kNLnDFGPhvkiUAAAAASUVORK5CYII=");
        static final android.graphics.Bitmap HEAT = mask("iVBORw0KGgoAAAANSUhEUgAAABoAAAAaCAYAAACpSkzOAAACLElEQVR42t2WPWuUQRDHf5fnNHcGOQ5ShRDEUgQ1IJwoqbQ4zkbQKtV9Ab+ARUStbJRckUaw0i8gFkKQFAFBwSOF2EgIKYIBBTXkDTzHwln4Z9m9e6oUDiw7+99nZnbn7dmKmXEcNMYxUWyoC7SAQrAm0EvI9oB6aUtmpmPdR+Hrwsx6jrXku65jvUg+O8aiEwZ66vNloOP8kuzf9bkDTJa5UMWTYQpYjfbmgFdAQ7CHwKwYB/gJXCoboxkXUOEbie9nE9jJTKxuAs+A8xqjcfF7X3xbl7jVBe871s3EZNrMftg/uq8xOsyc9oLw+4n9z1GGBjoTufxIMnz0uSGu6Mt+K6FwHhikknlYHb2UOD2Wm75OZN3iiKzbBLZzhn6LgmuCP5KbTjv/XA61kDDUBk47vxUbGgBvROm489uiVDNRy0HjdBF4IrLvUi1oJnHbIgo+cgg9JMBZ4IXg34H1lKF5qaN96Q4hg75I7XQkiYLhB8A5YEeSaTc2VIjwouBLkt7fnL8dJdGhd5frwB5QA04Ba7mm2k00ypZjTcEmHNNGe9WL9KvPu2bWDvuxoSJT6UUJ7I4rD0Y+mdlU2K9mgqqpfSv4eQRN+HzgMV3RWqoOEWwD99znZWlH+Pd68GGGtqR+DgSvyTrma87vHUmEEW+GNa+JhiipJZQqH9y2Eeqn7ONkAfjgwicSg2gd2s5yHNdKiedWE7jiigaJpvxH1lXgF/A29yv/f951fwESYbRA8Jj0fQAAAABJRU5ErkJggg==");
        static final android.graphics.Bitmap COOL = mask("iVBORw0KGgoAAAANSUhEUgAAABsAAAAbCAYAAACN1PRVAAACI0lEQVR42r3WP2tUQRQF8N+6RncjEhALxT8xXSyCIGoliI2ChSJYiCIWljHfQKvoB7CwEcVORBQRLWxERLRSMBoV0kUIRJAghOwaojybGxgf7+2+LIsDl3kzb2bO3HPPzJ1almX+V1nX4d+WsL6V9QV9w7iJkWh/wkUs99uzYTxKgGAMJ1DvJ1g9PGqWjP3TT7CdOY/aSf28YO5QPwXSLACG03iGF1Hv6QVsFl+7jL+Ha8FAM+qHJaodw20cLvPsDKYKJm6ORfeVMDCe66vjDi5hohON54KqqYS+l9jbweNTufYu7K4as5kAPRDtedzPxa7dATxbq0A2RoxWhTIZ4FcKBDSTmzuLb2h1A9uK83iTxGgkDjw8jkOeHo3LuTUOBo2D+FF2XV3F2RJP98eOV3d+DEfwCgvJuBE8DVG1UsGlYNsLgNoJXYO5fwvhZZ76uwG0En3vi2hcLgh6GpdWhXM7Ht4uYgBz+FIEtoAnJYu0g65OpY6Tub7p1IG8QCZDbe2cAK7n4lKW/0bxHY2g/d0/2SLLsjLbFqaijWZZtpRl2c+wpSzLjqdjal2eBRO4UPGe3YQd+BUC+YxD3TJ1mkgnI5W0KgIuBoXwscqzIFXnXKhqsSJYIzwbwuu1XFfzuBGBbgQ1aZ3/biQZooUPawGDW3gQO10JL1frtAwkJpLqdH6xWoV3YxNHsQG/KyTjZbwtor7W4yO13ssDaJ3eSk8vrb9+NcZxKqZcYwAAAABJRU5ErkJggg==");
    }

}
