package kr.blackr.split.compass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/**
 * Compass rose for the "나침반" page (the user 2026-12-16: not text only). Heading-up like a car compass:
 * the rose turns so the heading sits under the fixed marker at the top. bearing < 0 → no heading yet
 * (north up, marker dimmed).
 */
public final class CompassDial {
    private CompassDial(){}
    private static final String[] CARDINAL={"N","E","S","W"};

    public static Bitmap draw(int size,float bearing,int ink,int muted,int accent){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        float cx=size/2f,cy=size/2f,r=size/2f-size*0.07f;
        boolean known=bearing>=0;
        Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);ring.setStyle(Paint.Style.STROKE);ring.setColor(muted);ring.setStrokeWidth(size*0.008f);
        c.drawCircle(cx,cy,r,ring);
        // Fixed marker on top: where the car is heading.
        Paint marker=new Paint(Paint.ANTI_ALIAS_FLAG);marker.setColor(known?accent:muted);
        Path tip=new Path();float m=size*0.045f;
        tip.moveTo(cx,cy-r+m*1.6f);tip.lineTo(cx-m,cy-r-m*0.6f);tip.lineTo(cx+m,cy-r-m*0.6f);tip.close();
        c.drawPath(tip,marker);
        c.save();
        c.rotate(known?-bearing:0,cx,cy);
        Paint tick=new Paint(Paint.ANTI_ALIAS_FLAG);tick.setStrokeCap(Paint.Cap.ROUND);
        for(int d=0;d<360;d+=5){
            boolean major=d%30==0,cardinal=d%90==0;
            tick.setColor(cardinal?ink:muted);tick.setStrokeWidth(size*(major?0.012f:0.006f));
            float len=size*(cardinal?0.075f:major?0.055f:0.03f);
            c.save();c.rotate(d,cx,cy);c.drawLine(cx,cy-r+size*0.03f,cx,cy-r+size*0.03f+len,tick);c.restore();
        }
        Paint letter=new Paint(Paint.ANTI_ALIAS_FLAG);letter.setTextAlign(Paint.Align.CENTER);letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setTextSize(size*0.095f);
        float textR=r-size*0.19f;
        for(int i=0;i<4;i++){
            letter.setColor(i==0?accent:ink);
            c.save();c.rotate(i*90,cx,cy);
            // Keep the letter upright on screen whatever the rose's angle.
            float lx=cx,ly=cy-textR;
            c.rotate(-(i*90)+(known?bearing:0),lx,ly);
            c.drawText(CARDINAL[i],lx,ly-(letter.descent()+letter.ascent())/2f,letter);
            c.restore();
        }
        // Needle: red half points north on the rose.
        Paint north=new Paint(Paint.ANTI_ALIAS_FLAG);north.setColor(accent);
        Paint south=new Paint(Paint.ANTI_ALIAS_FLAG);south.setColor(muted);
        float n=r*0.42f,w=size*0.04f;
        Path up=new Path();up.moveTo(cx,cy-n);up.lineTo(cx-w,cy);up.lineTo(cx+w,cy);up.close();
        Path down=new Path();down.moveTo(cx,cy+n);down.lineTo(cx-w,cy);down.lineTo(cx+w,cy);down.close();
        c.drawPath(down,south);c.drawPath(up,north);
        c.restore();
        Paint hub=new Paint(Paint.ANTI_ALIAS_FLAG);hub.setColor(ink);c.drawCircle(cx,cy,size*0.022f,hub);
        return b;
    }

    /** Heading tape: a strip of degrees sliding under a fixed centre mark, with the heading large below. */
    public static Bitmap tape(int size,float bearing,int ink,int muted,int accent){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        boolean known=bearing>=0;float head=known?bearing:0;
        float cy=size*0.34f,span=120f,px=size/span;
        Paint tick=new Paint(Paint.ANTI_ALIAS_FLAG);tick.setStrokeCap(Paint.Cap.ROUND);
        Paint letter=new Paint(Paint.ANTI_ALIAS_FLAG);letter.setTextAlign(Paint.Align.CENTER);letter.setTypeface(Typeface.DEFAULT_BOLD);letter.setTextSize(size*0.085f);
        int first=(int)Math.floor((head-span/2)/5)*5;
        for(int d=first;d<=head+span/2;d+=5){
            float x=size/2f+(d-head)*px;int n=((d%360)+360)%360;
            boolean major=n%30==0,card=n%90==0;
            float edge=Math.abs(x-size/2f)/(size/2f);int alpha=(int)(255*Math.max(0,1-edge*edge));
            tick.setColor(card?ink:muted);tick.setAlpha(alpha);tick.setStrokeWidth(size*(major?0.012f:0.006f));
            float len=size*(card?0.08f:major?0.06f:0.035f);
            c.drawLine(x,cy,x,cy+len,tick);
            if(major){letter.setColor(n==0?accent:ink);letter.setAlpha(alpha);
                String t=card?CARDINAL[n/90]:String.valueOf(n);letter.setTextSize(size*(card?0.085f:0.06f));
                c.drawText(t,x,cy-size*0.04f,letter);}
        }
        Paint mark=new Paint(Paint.ANTI_ALIAS_FLAG);mark.setColor(known?accent:muted);
        Path tip=new Path();float m=size*0.035f;tip.moveTo(size/2f,cy+size*0.1f);tip.lineTo(size/2f-m,cy+size*0.1f+m*1.5f);tip.lineTo(size/2f+m,cy+size*0.1f+m*1.5f);tip.close();
        c.drawPath(tip,mark);
        Paint big=new Paint(Paint.ANTI_ALIAS_FLAG);big.setTextAlign(Paint.Align.CENTER);big.setTypeface(Typeface.DEFAULT_BOLD);big.setColor(ink);big.setTextSize(size*0.2f);
        c.drawText(known?Math.round(head)%360+"°":"—",size/2f,size*0.82f,big);
        return b;
    }
    /** Arrow: one large arrow pointing to north from the car's heading, inside a plain ring. */
    public static Bitmap arrow(int size,float bearing,int ink,int muted,int accent){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        float cx=size/2f,cy=size/2f,r=size/2f-size*0.08f;
        boolean known=bearing>=0;
        Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);ring.setStyle(Paint.Style.STROKE);ring.setColor(muted);ring.setStrokeWidth(size*0.02f);
        c.drawCircle(cx,cy,r,ring);
        c.save();c.rotate(known?-bearing:0,cx,cy);
        Paint arrow=new Paint(Paint.ANTI_ALIAS_FLAG);arrow.setColor(known?accent:muted);
        Path p=new Path();p.moveTo(cx,cy-r*0.78f);p.lineTo(cx-r*0.3f,cy+r*0.38f);p.lineTo(cx,cy+r*0.18f);p.lineTo(cx+r*0.3f,cy+r*0.38f);p.close();
        c.drawPath(p,arrow);
        Paint n=new Paint(Paint.ANTI_ALIAS_FLAG);n.setTextAlign(Paint.Align.CENTER);n.setTypeface(Typeface.DEFAULT_BOLD);n.setColor(ink);n.setTextSize(size*0.09f);
        c.save();c.rotate(known?bearing:0,cx,cy-r+size*0.1f);c.drawText("N",cx,cy-r+size*0.1f-(n.descent()+n.ascent())/2f,n);c.restore();
        c.restore();
        return b;
    }
}
