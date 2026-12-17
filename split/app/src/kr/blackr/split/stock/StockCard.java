package kr.blackr.split.stock;

import java.util.ArrayList;
import java.util.List;

/** What one stock page shows: plain values only, so the mapping from stock data can be unit tested. */
public final class StockCard {
    public String title="",big="",bigUnit="",sub="",footer="",empty="";
    public final List<String[]> rows=new ArrayList<String[]>();
    public StockCard row(String left,String right){if(rows.size()<5 && left!=null && !left.isEmpty())rows.add(new String[]{left,right==null?"":right});return this;}
    public boolean isEmpty(){return big.isEmpty() && sub.isEmpty() && rows.isEmpty();}
}
