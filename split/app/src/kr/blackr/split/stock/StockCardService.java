package kr.blackr.split.stock;

import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

/** A built-in page that draws one kind of stock split data with the shared card layout. */
public abstract class StockCardService extends BuiltinWidgetService {
    private final StockStatusStore.Listener listener=new StockStatusStore.Listener(){public void changed(String k){if(kind().equals(k))refresh();}};
    protected abstract String kind();
    protected abstract StockCard card(Bundle data,long ageMs);
    @Override protected void onStartFeed(){StockStatusStore.listen(listener);}
    @Override protected void onStopFeed(){StockStatusStore.unlisten(listener);}
    @Override protected long refreshEveryMs(){return 60000;}
    /** A drawn picture for screen {@code screen} of the page; null keeps the text card. */
    protected android.graphics.Bitmap art(Bundle data,int fg,int muted,int screen){return null;}
    /** How many screens the page has; swiping sideways moves between them, as on the stock widgets. */
    protected int screens(Bundle data){return 1;}
    /** Title above the picture (place name, …); the card title by default. */
    protected String artTitle(Bundle data,StockCard c,int screen){return c.title;}
    /** Text under the picture; empty hides it. */
    protected String artText(Bundle data,StockCard c,int screen){return "";}
    static final String ACTION_SCREEN="kr.blackr.customsplit.action.PAGE_SCREEN";
    private int screen;
    /** Current sub screen (0-based). */
    protected int screen(){return screen;}
    /** Moves to another screen as the ‹ › buttons do. */
    protected void step(int delta){int count=Math.max(1,screens(StockStatusStore.get(kind())));screen=((screen+delta)%count+count)%count;refresh();}
    @Override public int onStartCommand(android.content.Intent intent,int flags,int startId){
        if(intent!=null&&ACTION_SCREEN.equals(intent.getAction())){
            int count=Math.max(1,screens(StockStatusStore.get(kind())));
            screen=((screen+intent.getIntExtra("delta",1))%count+count)%count;
            refresh();
        }
        return START_NOT_STICKY;
    }
    protected android.app.PendingIntent move(int delta){
        android.content.Intent i=new android.content.Intent(this,getClass()).setAction(ACTION_SCREEN).putExtra("delta",delta);
        return android.app.PendingIntent.getService(this,getClass().getName().hashCode()+delta,i,android.app.PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static final int ACCENT=0xff2f9bff;
    private RemoteViews renderArt(){
        int layout=id("widget_stock_art","layout"),root=id("sa_root","id"),title=id("sa_title","id"),image=id("sa_image","id"),text=id("sa_text","id"),footer=id("sa_footer","id"),
            prev=id("sa_prev","id"),next=id("sa_next","id"),dots=id("sa_dots","id");
        if(layout==0||root==0||title==0||image==0||text==0||footer==0||prev==0||next==0||dots==0)return null;
        Bundle data=StockStatusStore.get(kind());
        int count=Math.max(1,screens(data));if(screen>=count)screen=0;
        android.graphics.Bitmap picture;
        try{picture=art(data,palette.foreground,muted(),screen);}catch(RuntimeException | OutOfMemoryError e){android.util.Log.w("CustomSplitStock",kind()+" art failed",e);picture=null;}
        if(picture==null)return null;
        StockCard c=card(data,StockStatusStore.age(kind()));
        RemoteViews v=new RemoteViews(getPackageName(),layout);
        v.setInt(root,"setBackgroundColor",palette.background);
        v.setTextColor(title,palette.foreground);v.setTextColor(text,palette.foreground);v.setTextColor(footer,muted());
        v.setTextViewText(title,artTitle(data,c,screen));
        v.setImageViewBitmap(image,picture);
        String body=artText(data,c,screen);
        StringBuilder marks=new StringBuilder();for(int i=0;i<count;i++)marks.append(i==screen?"●":"○").append(i+1<count?" ":"");
        v.setTextViewText(dots,marks.toString());
        int shown=count>1?View.VISIBLE:View.GONE;
        v.setViewVisibility(prev,shown);v.setViewVisibility(next,shown);v.setViewVisibility(dots,shown);
        v.setTextColor(prev,muted());v.setTextColor(next,muted());v.setTextColor(dots,muted());
        if(count>1){v.setOnClickPendingIntent(prev,move(-1));v.setOnClickPendingIntent(next,move(1));}
        v.setTextViewText(text,body);v.setViewVisibility(text,body.isEmpty()?View.GONE:View.VISIBLE);
        v.setTextViewText(footer,c.footer);
        return v;
    }
    @Override protected RemoteViews render(){
        RemoteViews drawn=renderArt();if(drawn!=null)return drawn;
        int layout=id("widget_stock_card","layout"),root=id("sc_root","id"),title=id("sc_title","id"),big=id("sc_big","id"),unit=id("sc_unit","id"),sub=id("sc_sub","id"),footer=id("sc_footer","id");
        if(layout==0||root==0||title==0||big==0||unit==0||sub==0||footer==0)return null;
        StockCard c=card(StockStatusStore.get(kind()),StockStatusStore.age(kind()));
        RemoteViews v=new RemoteViews(getPackageName(),layout);
        v.setInt(root,"setBackgroundColor",palette.background);
        v.setTextColor(title,palette.foreground);v.setTextColor(big,palette.foreground);v.setTextColor(sub,palette.foreground);
        v.setTextColor(unit,muted());v.setTextColor(footer,muted());
        v.setTextViewText(title,c.title);
        boolean empty=c.isEmpty();
        v.setTextViewText(big,empty?"":c.big);v.setTextViewText(unit,empty?"":c.bigUnit);
        v.setViewVisibility(big,empty||c.big.isEmpty()?View.GONE:View.VISIBLE);v.setViewVisibility(unit,empty||c.bigUnit.isEmpty()?View.GONE:View.VISIBLE);
        v.setTextViewText(sub,empty?(c.empty.isEmpty()?"차량에서 아직 정보를 받지 못했어요.":c.empty):c.sub);
        v.setViewVisibility(sub,empty||!c.sub.isEmpty()?View.VISIBLE:View.GONE);
        for(int i=1;i<=5;i++){
            int row=id("sc_row"+i,"id"),l=id("sc_l"+i,"id"),r=id("sc_r"+i,"id");if(row==0||l==0||r==0)continue;
            String[] cell=!empty&&i<=c.rows.size()?c.rows.get(i-1):null;
            v.setViewVisibility(row,cell==null?View.GONE:View.VISIBLE);
            if(cell!=null){v.setTextViewText(l,cell[0]);v.setTextViewText(r,cell[1]);v.setTextColor(l,muted());v.setTextColor(r,palette.foreground);}
        }
        v.setTextViewText(footer,c.footer);
        return v;
    }
}
