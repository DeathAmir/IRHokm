package ir.deathamir.hokm;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.*;
import java.io.InputStream;
import org.json.JSONObject;

public class Main extends Activity {
    static final int GOLD=0xffffcf76, LIGHT=0xfffff6dc, DARK=0xff0a1927, PANEL=0xff183646, MINT=0xff7ce5cf;
    static final int[] VALUES={1000,5000,10000,50000,100000,500000,1000000,-1};
    static final String[] LABEL={"1K","5K","10K","50K","100K","500K","1M","∞"};
    static final String SERVER="https://irautox.ir:4676";
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler handler=new Handler();
    SharedPreferences prefs;
    Board board;
    Match game;
    int page,lesson,chip,face,generation;
    boolean busy,paused,ready,polling;
    Runnable pending;
    Bitmap art,deck,felt,logo;
    String key,name,base;
    long points,online;
    Bitmap load(String file)throws Exception{
        try(InputStream in=getAssets().open(file+".webp")){return BitmapFactory.decodeStream(in);}
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("hokm",MODE_PRIVATE);
        key=prefs.getString("id",UUID.randomUUID().toString().replace("-",""));
        prefs.edit().putString("id",key).apply();
        chip=prefs.getInt("chip",0);face=prefs.getInt("face",0);
        name=prefs.getString("name","بازیکن");
        base=prefs.getString("server",SERVER);
        if(!base.equals(SERVER))key=prefs.getString("id:"+base,UUID.randomUUID().toString().replace("-",""));
        points=prefs.getLong("points",0);online=prefs.getLong("online",0);
        board=new Board();
        setContentView(board);
        worker.execute(()->{
            try{
                art=load("art");deck=load("deck");felt=load("felt");logo=load("logo");
                runOnUiThread(()->{ready=true;board.invalidate();});
            }catch(Exception e){runOnUiThread(()->toast("خطا در خواندن تصاویر"));}
        });
    }
    protected void onPause(){paused=true;handler.removeCallbacks(tick);super.onPause();}
    protected void onResume(){super.onResume();paused=false;schedule();}
    protected void onDestroy(){generation++;worker.shutdownNow();handler.removeCallbacks(tick);super.onDestroy();}
    void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    void show(int p){page=p;board.invalidate();}
    void home(){generation++;busy=false;pending=null;polling=false;game=null;handler.removeCallbacks(tick);show(0);}
    public void onBackPressed(){
        if(game!=null)new AlertDialog.Builder(this).setMessage("از میز خارج می‌شوی؟")
            .setPositiveButton("خروج",(d,i)->{if(game==null||game.room.isEmpty())home();else if(busy)pending=()->request("leave","",0);else request("leave","",0);})
            .setNegativeButton("ادامه",null).show();
        else if(page!=0||busy)home();else super.onBackPressed();
    }
    void input(int mode){
        EditText e=new EditText(this);
        e.setSingleLine();
        e.setText(mode==0?name:mode==1?base:"");
        new AlertDialog.Builder(this).setTitle(mode==0?"نام بازیکن":mode==1?"سرور HTTPS":"کد میز خصوصی")
        .setView(e).setPositiveButton("تأیید",(d,i)->{
            String s=e.getText().toString().trim();
            if(s.isEmpty())return;
            if(mode==0){name=s.substring(0,Math.min(s.length(),14));prefs.edit().putString("name",name).apply();}
            if(mode==1){
                if(!s.matches("https://[a-zA-Z0-9.-]+(:[0-9]+)?")){toast("نشانی معتبر نیست");return;}
                base=s;key=prefs.getString("id:"+base,base.equals(SERVER)?prefs.getString("id",""):UUID.randomUUID().toString().replace("-",""));
                online=prefs.getLong("balance:"+base,0);
                prefs.edit().putString("server",base).putString("id:"+base,key).putLong("online",online).apply();
            }
            if(mode==2)request("join",s,0);
            board.invalidate();
        }).setNegativeButton("لغو",null).show();
    }
    long day(){return (System.currentTimeMillis()+12600000L)/86400000L;}
    void daily(){
        long today=day();
        if(prefs.getLong("day",0)>=today){toast("هدیهٔ تمرین را امروز گرفتی");return;}
        if(points>=0)points+=5000;
        prefs.edit().putLong("day",today).putLong("points",points).apply();
        toast("هدیهٔ تمرین ثبت شد");board.invalidate();
    }
    void start(String action){
        if(chip==7)new AlertDialog.Builder(this).setMessage("با ورود به میز سیاه، امتیازت برای همیشه بی‌نهایت می‌شود.")
            .setPositiveButton("ادامه",(d,i)->begin(action)).setNegativeButton("لغو",null).show();
        else begin(action);
    }
    void begin(String action){
        if(action.equals("join")){input(2);return;}
        if(!action.equals("practice")){request(action,"",0);return;}
        game=new Match();game.faces[0]=face;game.names[0]=name;game.chip=VALUES[chip];
        if(chip==7){points=-1;prefs.edit().putLong("points",points).apply();}
        game.deal();show(4);
    }
    final Runnable tick=()->{
        if(game==null||paused||busy)return;
        if(!game.room.isEmpty())request("state","",0);
        else if(game.turn!=0&&game.win<0)move(game.bot());
    };
    void schedule(){
        handler.removeCallbacks(tick);
        if(!paused&&game!=null&&game.win<0&&(!game.room.isEmpty()||game.turn!=0))
            handler.postDelayed(tick,game.last.isEmpty()?720:1250);
    }
    void move(int c){
        if(game==null||game.win>=0||busy)return;
        if(!game.room.isEmpty()){request("play","",c);return;}
        game.play(c);
        if(game.win==0&&points>=0){
            points+=game.chip;prefs.edit().putLong("points",points).apply();
        }
        board.invalidate();schedule();
    }
    void request(String action,String code,int card){
        if(busy)return;
        polling=game!=null&&action.equals("state");
        busy=true;
        handler.removeCallbacks(tick);
        int token=generation;
        int step=game==null?0:game.step;
        if(game==null&&!action.equals("daily"))show(5);
        worker.execute(()->{
            try{
                JSONObject o=Online.send(base,new JSONObject().put("key",key).put("action",action)
                    .put("avatar",face+1).put("name",name).put("card",card).put("code",code)
                    .put("step",step).put("chip",VALUES[chip]));
                Match next=Online.parse(o);
                long total=o.getLong("points");
                runOnUiThread(()->{
                    if(token!=generation)return;
                    busy=false;online=total;
                    prefs.edit().putLong("online",online).putLong("balance:"+base,online).apply();
                    if(action.equals("daily")){
                        toast(!o.has("reward")?"سرور به‌روزرسانی نشده":o.optInt("reward")==0?"هدیهٔ آنلاین را امروز گرفتی":"هدیهٔ آنلاین ثبت شد");
                        board.invalidate();return;
                    }
                    if(next==null){home();if(action.equals("state"))toast("میز فعالی نداری");return;}
                    boolean redraw=game==null||game.waiting!=next.waiting||game.host!=next.host||game.step!=next.step||!java.util.Arrays.equals(game.names,next.names);
                    game=next;
                    Runnable queued=pending;pending=null;polling=false;
                    if(redraw)show(4);
                    else if(queued!=null){queued.run();if(busy)return;}
                    schedule();
                });
            }catch(Exception error){
                runOnUiThread(()->{
                    if(token!=generation)return;
                    busy=false;
                    if(!action.equals("daily"))home();
                    toast(error instanceof IllegalArgumentException?"کد، چیپ یا حرکت معتبر نیست":"اتصال برقرار نشد؛ برای ادامه بازیابی میز را بزن");
                });
            }
        });
    }

    class Board extends View {
        Canvas canvas;
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        ArrayList<RectF> zones=new ArrayList<>();
        ArrayList<Runnable> taps=new ArrayList<>();
        float scale,ox,oy;
        Board(){super(Main.this);setBackgroundColor(DARK);setFitsSystemWindows(true);}
        void rect(float x,float y,float w,float h,float r,int color){
            paint.setColor(color);canvas.drawRoundRect(new RectF(x,y,x+w,y+h),r,r,paint);
        }
        void text(String s,float x,float y,float size,int color){
            paint.setColor(color);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(size);
            paint.setTypeface(Typeface.DEFAULT_BOLD);canvas.drawText(s,x,y-(paint.ascent()+paint.descent())/2,paint);
        }
        void pic(Bitmap b,Rect src,float x,float y,float w,float h){
            paint.setColor(Color.WHITE);canvas.drawBitmap(b,src,new RectF(x-w/2,y-h/2,x+w/2,y+h/2),paint);
        }
        void art(int i,float x,float y,float w){
            if(i<0)return;
            int l=i%4*256,t=i/4*256;
            pic(art,new Rect(l,t,l+256,t+256),x,y,w,w);
        }
        void hit(float x,float y,float w,float h,Runnable fn){
            zones.add(new RectF(x-w/2,y-h/2,x+w/2,y+h/2));taps.add(fn);
        }
        void button(String s,int x,int y,int width,boolean gold,Runnable fn){
            rect(x-width/2,y-23,width,46,15,gold?GOLD:PANEL);
            text(s,x,y,15,gold?DARK:LIGHT);hit(x,y,width,46,fn);
        }
        public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_UP&&scale>0&&(!busy||polling)){
                for(int i=zones.size()-1;i>=0;i--)if(zones.get(i).contains((e.getX()-ox)/scale,(e.getY()-oy)/scale)){
                    performClick();if(busy)pending=taps.get(i);else taps.get(i).run();zones.clear();invalidate();break;
                }
            }
            return true;
        }
        public boolean performClick(){super.performClick();return true;}
        String money(long v){return v<0?"∞":String.format(java.util.Locale.US,"%,d",v);}
        void lobby(){
            rect(12,9,356,65,21,PANEL);
            art(8+face,332,41,54);
            text(name,237,29,14,LIGHT);text("ویرایش نام",237,53,11,MINT);
            hit(268,41,195,63,()->input(0));
            text("آنلاین   "+money(online),87,29,13,GOLD);text("تمرین   "+money(points),87,53,13,MINT);
            pic(logo,null,190,126,82,82);text("حکم ایرانی",190,188,28,GOLD);
            for(int i=0;i<5;i++){
                final int k=i;int x=54+i*68;
                if(i==face)rect(x-29,208,58,58,19,0xff395466);
                art(i+8,x,236,48);hit(x,236,58,58,()->{face=k;prefs.edit().putInt("face",face).apply();});
            }
            button("هدیهٔ روزانه",103,302,168,false,()->show(2));art(13,44,300,38);
            button("آموزش با آوا",277,302,168,false,()->{lesson=0;show(1);});art(8,216,301,38);
            text("جایزهٔ میز را انتخاب کن",190,351,14,MINT);
            for(int i=0;i<8;i++){
                final int k=i;int x=64+(i%4)*84,y=401+i/4*76;
                if(i==chip)rect(x-36,y-36,72,72,22,GOLD);
                art(i,x,y,64);text(LABEL[i],x,y,i==7?24:13,i==6?DARK:Color.WHITE);
                hit(x,y,72,72,()->{chip=k;prefs.edit().putInt("chip",chip).apply();});
            }
            button("بازی آنلاین",190,548,344,true,()->start("quick"));
            button("میز خصوصی",278,605,168,false,()->start("private"));
            button("ورود با کد",102,605,168,false,()->start("join"));
            button("تمرین با ربات",278,662,168,false,()->start("practice"));
            button("بازیابی میز",102,662,168,false,()->request("state","",0));
            text("تنظیم سرور",190,718,14,MINT);hit(190,718,150,46,()->input(1));
        }
        void extras(){
            boolean gift=page==2;
            text(gift?"هدیهٔ روزانه":"آوا  •  درس "+(lesson+1)+" از ۶",190,67,24,GOLD);
            art(gift?13:8,190,222,230);
            rect(16,338,348,171,24,PANEL);
            if(gift){
                text("۵٬۰۰۰ امتیاز",190,376,25,GOLD);
                text("هر شب ساعت ۱۲ به وقت ایران",190,418,16,LIGHT);
                text("تمرین "+money(points)+"     آنلاین "+money(online),190,467,15,MINT);
                button(prefs.getLong("day",0)>=day()?"تمرین • دریافت شد":"هدیهٔ تمرین",190,552,310,true,()->daily());
                button("هدیهٔ آنلاین",190,610,310,false,()->request("daily","",0));
            }else{
                String[][] lessons={
                    {"سلام، من آوا هستم!","یار تو روبه‌رویت می‌نشیند.","با هم ۷ دست بگیرید تا دور را ببرید."},
                    {"حاکم پنج کارت اول را می‌بیند.","یک خال قوی را حکم می‌کند.","بعد هر نفر ۱۳ کارت خواهد داشت."},
                    {"خال اولین کارت، زمینه است.","اگر از آن داری باید همان خال را بدهی.","آس بالاترین ورق است و ۲ پایین‌ترین."},
                    {"اگر خال زمینه را نداری، آزادی.","با حکم ببُر یا ورقی دیگر رد کن.","برنده، دست بعد را شروع می‌کند."},
                    {"برد عادی یک امتیاز دارد.","کوت ۲ و حاکم‌کوت ۳ امتیاز دارد.","با ۷ امتیاز مسابقه را می‌برید."},
                    {"پیک حکم است. حریف آس دل زده.","دل نداری. کدام کارت برنده می‌شود؟","روی کارت درست بزن."}};
                for(int i=0;i<3;i++)text(lessons[lesson][i],190,378+44*i,16,LIGHT);
                if(lesson<5)button("ادامه",190,568,300,true,()->lesson++);
                else{
                    card(0,136,587,84);card(38,244,587,84);
                    hit(136,587,84,118,()->{toast("آفرین! حالا تو حاکمی");start("practice");});
                    hit(244,587,84,118,()->toast("حتی ۲ پیک هم آس دل را می‌بُرد"));
                }
            }
            button("بازگشت",190,703,200,false,()->home());
        }
        void card(int c,float x,float y,float w){
            int l=c%13*160,t=c/13*224;
            pic(deck,new Rect(l,t,l+160,t+224),x,y,w,w*1.4f);
        }
        void table(){
            Match m=game;
            pic(felt,null,190,290,370,546);
            if(m.waiting){
                text("منتظر هم‌بازی‌ها",190,160,23,GOLD);
                text(m.room,190,221,28,LIGHT);
                text("کد میز را برای دوستانت بفرست",190,266,16,MINT);
                for(int i=0;i<4;i++){
                    if(m.faces[i]>=0)art(m.faces[i]+8,61+i*86,359,65);
                    text(shortName(m.names[i]),61+i*86,410,12,LIGHT);
                }
                if(m.host)button("تکمیل با ربات",190,603,300,true,()->request("bots","",0));
                button("خروج",190,671,200,false,()->onBackPressed());return;
            }
            int a=m.me%2;
            rect(9,8,362,59,18,PANEL);
            text("ما "+m.score[a]+"   •   حریف "+m.score[1-a],265,26,15,GOLD);
            text("دست‌ها   "+m.tricks[a]+" – "+m.tricks[1-a],265,49,13,LIGHT);
            text("حکم "+(m.trump<0?"؟":new String[]{"پیک","دل","خشت","گشنیز"}[m.trump]),122,37,14,MINT);
            text("خروج",43,37,14,LIGHT);hit(43,37,63,55,()->onBackPressed());
            int[] xs={190,53,190,327},ys={456,276,110,276};
            for(int i=0;i<4;i++){
                int k=(i+m.me)%4,x=xs[i],y=ys[i];
                if(k==m.turn)rect(x-32,y-32,64,64,32,GOLD);
                art(8+m.faces[k],x,y,55);
                text((k==m.king?"♛ ":"")+shortName(m.names[k]),x,y+44,13,LIGHT);
            }
            if(m.pile.isEmpty()&&m.last.isEmpty())art(14,190,291,100);
            for(int[] pair:m.pile.isEmpty()?m.last:m.pile){
                int i=(pair[0]+4-m.me)%4;
                card(pair[1],190+(xs[i]-190)*.46f,286+(ys[i]-286)*.37f,65);
            }
            if(m.win>=0){
                text(m.win==a?"پیروز شدید!":"حریف برنده شد",190,601,25,GOLD);
                button("بازگشت به خانه",190,683,270,true,()->{if(m.room.isEmpty())home();else request("leave","",0);});return;
            }
            boolean select=m.trump<0&&m.turn==m.me;
            if(select){
                for(int j=0;j<4;j++){
                    final int k=j;
                    button(new String[]{"♠ پیک","♥ دل","♦ خشت","♣ گشنیز"}[j],58+88*j,544,81,true,()->move(k));
                }
            }else text(m.trump<0?"حاکم در حال انتخاب حکم است":m.turn==m.me?"نوبت توست":"نوبت "+shortName(m.names[m.turn]),190,538,17,GOLD);
            int size=m.hand.size();
            for(int i=0;i<size;i++){
                final int c=m.hand.get(i);
                boolean ok=!select&&m.allowed.contains(c);
                int cols=i<7?Math.min(size,7):size-7;
                float x=190+(i%7-(cols-1)/2f)*52,y=(select?654:i<7?619:697);
                card(c,x,y,50);
                if(ok)hit(x,y,51,74,()->move(c));
                else if(m.turn==m.me&&!select)rect(x-25,y-35,50,70,4,0x99031623);
            }
        }
        String shortName(String s){return s.length()>8?s.substring(0,8):s;}
        protected void onDraw(Canvas c){
            super.onDraw(c);canvas=c;
            scale=Math.min(getWidth()/380f,(getHeight()-getPaddingTop()-getPaddingBottom())/754f);
            ox=(getWidth()-380*scale)/2;oy=(getHeight()+getPaddingTop()-getPaddingBottom()-754*scale)/2;
            c.save();c.translate(ox,oy);c.scale(scale,scale);zones.clear();taps.clear();
            if(!ready)text("حکم ایرانی",190,377,27,GOLD);
            else if(page==0)lobby();
            else if(page==4)table();
            else if(page==5){art(14,190,289,166);text("در حال اتصال به میز…",190,438,21,GOLD);}
            else extras();
            c.restore();
        }
    }
}
