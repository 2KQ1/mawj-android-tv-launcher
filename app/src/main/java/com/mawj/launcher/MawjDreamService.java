package com.mawj.launcher;

import android.service.dreams.DreamService;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.os.Handler;
import android.os.Looper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Android system dream, selected from the TV's Screen saver settings. */
public class MawjDreamService extends DreamService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private DreamView view;
    private final Runnable tick = new Runnable() { public void run() { if (view != null) { view.motionPhase++;view.invalidate();handler.postDelayed(this,6_000); } } };
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow(); setInteractive(false); setFullscreen(true); setScreenBright(false);
        view = new DreamView(); setContentView(view);
    }
    @Override public void onDreamingStarted() { super.onDreamingStarted(); handler.removeCallbacks(tick); handler.post(tick); }
    @Override public void onDreamingStopped() { handler.removeCallbacks(tick); view = null; super.onDreamingStopped(); }

    private class DreamView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final SharedPreferences prefs = getSharedPreferences("mawj", MODE_PRIVATE);
        private final String[] names = {"الفجر","الظهر","العصر","المغرب","العشاء"};
        private final String[] defaults={"٠٥:٣٢","١٢:٥٧","٠٣:٢١","٠٥:٣٨","٠٨:١٦"};
        private int motionPhase=0;
        DreamView() { super(MawjDreamService.this); setLayerType(View.LAYER_TYPE_HARDWARE,null); }
        private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold,Paint.Align align){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(align);c.drawText(s,x,y,p);}
        private String clock(){String pattern=prefs.getBoolean("24",false)?"HH:mm":"h:mm";String s=new SimpleDateFormat(pattern,Locale.getDefault()).format(new Date());if(prefs.getBoolean("arabic",true)){char[] a="0123456789".toCharArray(),b="٠١٢٣٤٥٦٧٨٩".toCharArray();for(int i=0;i<10;i++)s=s.replace(a[i],b[i]);}return s;}
        private int minutes(String raw,int index){if(raw==null)return -1;String s=raw.trim();char[] a="٠١٢٣٤٥٦٧٨٩".toCharArray(),b="0123456789".toCharArray();for(int i=0;i<10;i++)s=s.replace(a[i],b[i]);boolean pm=s.toLowerCase(Locale.ROOT).contains("pm"),am=s.toLowerCase(Locale.ROOT).contains("am");s=s.replaceAll("(?i)\\s*(am|pm)","").trim();String[] h=s.split(":");if(h.length!=2)return -1;try{int hh=Integer.parseInt(h[0].trim()),mm=Integer.parseInt(h[1].trim());if(hh<0||hh>23||mm<0||mm>59)return -1;if(pm&&hh<12)hh+=12;if(am&&hh==12)hh=0;if(!am&&!pm&&index>=2&&hh<12)hh+=12;return hh*60+mm;}catch(Exception e){return -1;}}
        private int nextPrayer(){java.util.Calendar c=java.util.Calendar.getInstance();int now=c.get(java.util.Calendar.HOUR_OF_DAY)*60+c.get(java.util.Calendar.MINUTE),best=1441,index=0;for(int i=0;i<5;i++){int m=minutes(prefs.getString("prayer"+i,defaults[i]),i);if(m<0)continue;int d=(m-now+1440)%1440;if(d<best){best=d;index=i;}}return index;}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float sx=getWidth()/1600f,sy=getHeight()/900f;canvas.save();canvas.scale(sx,sy);
            p.setShader(new LinearGradient(0,0,1600,900,new int[]{0xff0b0e20,0xff281250,0xff112d4b,0xff090f20},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,1600,900,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(62);p.setColor(0x774b2b9c);android.graphics.Path wave=new android.graphics.Path();wave.moveTo(-80,382);wave.cubicTo(210,95,420,98,615,245);wave.cubicTo(790,387,930,319,1080,175);wave.cubicTo(1245,18,1388,75,1640,216);canvas.drawPath(wave,p);p.setStrokeWidth(2);p.setColor(0xffa584ea);canvas.drawPath(wave,p);p.setStrokeWidth(1.5f);p.setColor(0xff39b4b1);android.graphics.Path cool=new android.graphics.Path();cool.moveTo(-10,510);cool.cubicTo(230,300,425,235,600,345);cool.cubicTo(770,458,900,400,1050,326);cool.cubicTo(1260,230,1400,362,1610,445);canvas.drawPath(cool,p);p.setStyle(Paint.Style.FILL);
            android.graphics.Path hills=new android.graphics.Path();hills.moveTo(0,670);hills.lineTo(170,565);hills.lineTo(290,645);hills.lineTo(430,530);hills.lineTo(560,650);hills.lineTo(710,555);hills.lineTo(850,654);hills.lineTo(1010,520);hills.lineTo(1160,650);hills.lineTo(1320,560);hills.lineTo(1480,666);hills.lineTo(1600,590);hills.lineTo(1600,900);hills.lineTo(0,900);hills.close();p.setColor(0x77352269);canvas.drawPath(hills,p);p.setColor(0xff090e1f);canvas.drawOval(-120,690,740,1040,p);canvas.drawOval(670,690,1710,1030,p);
            for(int i=0;i<34;i++){int x=(i*211+71)%1600,y=(i*137+23)%625;p.setColor((i%5==0)?0xffececf8:0x997d84aa);canvas.drawCircle(x,y,(i%5==0)?2:1,p);}
            String city=prefs.getString("city","إسطنبول");text(canvas,"●",77,86,14,0xff74d9d0,true,Paint.Align.LEFT);text(canvas,city,98,84,14,0xfff1eff9,false,Paint.Align.LEFT);text(canvas,"MAWJ  ·  DREAMSCAPE",1520,70,13,0xff8ee0d7,true,Paint.Align.RIGHT);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(8);p.setColor(0x665c4a94);canvas.drawCircle(500,395,142,p);p.setStrokeWidth(5);p.setColor(0xffac79df);canvas.drawArc(358,253,642,537,-105,255,false,p);p.setStrokeWidth(4);p.setColor(0xff54ded7);canvas.drawArc(378,273,622,517,90,92,false,p);p.setStrokeWidth(2);p.setColor(0xffef86c9);canvas.drawArc(370,265,630,525,-30,120,false,p);p.setStyle(Paint.Style.FILL);text(canvas,clock(),500,415,67,0xfff4efff,true,Paint.Align.CENTER);text(canvas,new SimpleDateFormat("EEEE، d MMMM",new Locale("ar")).format(new Date()),500,465,14,0xfff1eff9,false,Paint.Align.CENTER);double angle=motionPhase*.32;p.setStyle(Paint.Style.FILL);p.setColor(0xff54ded7);canvas.drawCircle(500+(float)Math.cos(angle)*142,395+(float)Math.sin(angle)*142,5,p);
            int next=nextPrayer();text(canvas,"الصلاة القادمة",690,390,19,0xffc2bfd2,false,Paint.Align.LEFT);text(canvas,names[next]+"  ·  "+prefs.getString("prayer"+next,defaults[next]),690,438,31,0xffffd88c,true,Paint.Align.LEFT);p.setColor(0x558d7ba8);p.setStrokeWidth(1);canvas.drawLine(690,475,1300,475,p);
            for(int i=0;i<5;i++){float x=95+i*284;p.setStyle(Paint.Style.FILL);p.setColor(i==next?0x66307983:0xc90b101c);canvas.drawRoundRect(i==next?x-15:x, i==next?754:743,i==next?x+260:x+270,i==next?842:854,22,22,p);text(canvas,names[i],x,785,16,i==next?0xff71ddd3:0xfff1eff9,false,Paint.Align.LEFT);text(canvas,prefs.getString("prayer"+i,defaults[i]),x,823,23,i==next?0xff71ddd3:0xfff1eff9,true,Paint.Align.LEFT);if(i<4){p.setColor(0x553a3e55);canvas.drawLine(x+245,773,x+245,827,p);}}
            canvas.restore();}
    }
}
