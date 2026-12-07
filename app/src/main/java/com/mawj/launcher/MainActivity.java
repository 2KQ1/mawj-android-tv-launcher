package com.mawj.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** A small Android TV app launcher. */
public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<ResolveInfo> apps = new ArrayList<>();
    private Screen screen;
    private int selected = 0;
    private int motionPhase = 0;
    private boolean saver = false, reorderMode = false;
    private Runnable pendingOpen;
    private final String[] prayerNamesAr = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private final String[] prayerNamesEn = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
    private final String[] defaultTimes = {"٠٥:٣٢", "١٢:٥٧", "٠٣:٢١", "٠٥:٣٨", "٠٨:١٦"};
    private final Runnable clockTick = new Runnable() { public void run() { if (screen != null) screen.invalidate(); handler.postDelayed(this, 30_000); } };
    private final Runnable motionTick = new Runnable() { public void run() { if(screen!=null && prefs.getBoolean("motion",true)){motionPhase++;screen.invalidate();}handler.postDelayed(this,6_000); } };
    private final Runnable idleSaver = new Runnable() { public void run() { if (!isFinishing() && !saver) { saver = true; if (screen != null) screen.invalidate(); } } };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        prefs = getSharedPreferences("mawj", MODE_PRIVATE);
        refreshApps();
        screen = new Screen();
        setContentView(screen);
        handler.post(clockTick);
        handler.postDelayed(motionTick,6_000);
        if (!prefs.getBoolean("setup_done", false)) screen.post(this::showWelcomeLanguage);
    }
    @Override protected void onResume() { super.onResume(); refreshApps(); handler.removeCallbacks(clockTick); handler.removeCallbacks(motionTick); handler.post(clockTick); handler.postDelayed(motionTick,6_000); resetIdle(); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(clockTick); handler.removeCallbacks(motionTick); handler.removeCallbacks(idleSaver); }
    @Override public void onUserInteraction() { super.onUserInteraction(); if (!saver) resetIdle(); }
    private void resetIdle() { handler.removeCallbacks(idleSaver); handler.postDelayed(idleSaver, prefs.getLong("idle_ms",120_000)); }

    private void refreshApps() {
        apps.clear(); PackageManager pm = getPackageManager(); Set<String> seen = new HashSet<>();
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN); query.addCategory(category);
            for (ResolveInfo ri : pm.queryIntentActivities(query, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
                apps.add(ri);
            }
        }
        Collections.sort(apps, new Comparator<ResolveInfo>() { public int compare(ResolveInfo a, ResolveInfo b) {
            return a.loadLabel(getPackageManager()).toString().compareToIgnoreCase(b.loadLabel(getPackageManager()).toString());
        }});
        String[] saved = prefs.getString("app_order", "").split(",");
        if (saved.length > 0 && !saved[0].isEmpty()) {
            final List<String> order = new ArrayList<>(); Collections.addAll(order, saved);
            Collections.sort(apps, new Comparator<ResolveInfo>() { public int compare(ResolveInfo a, ResolveInfo b) {
                int ia=order.indexOf(a.activityInfo.packageName), ib=order.indexOf(b.activityInfo.packageName);
                if(ia<0) ia=10000; if(ib<0) ib=10000; return Integer.compare(ia,ib);
            }});
        }
        if (selected > apps.size()) selected = apps.size();
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (saver) { saver = false; resetIdle(); screen.invalidate(); return true; }
        if (key == KeyEvent.KEYCODE_MENU || key == KeyEvent.KEYCODE_SETTINGS) { showSettings(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            int direction=key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1;
            if(reorderMode) moveSelected(direction); else selected=Math.max(0,Math.min(apps.size(),selected+direction));
            screen.invalidate();return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_UP && apps.isEmpty()) { showSettings(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            if(reorderMode){reorderMode=false;saveAppOrder();Toast.makeText(this,"تم حفظ ترتيب التطبيقات",Toast.LENGTH_SHORT).show();screen.invalidate();return true;}
            if(event.getRepeatCount()>0){if(!reorderMode && selected<apps.size()){reorderMode=true;if(pendingOpen!=null)handler.removeCallbacks(pendingOpen);pendingOpen=null;Toast.makeText(this,"حرّك التطبيق بالأسهم ثم اضغط OK للحفظ",Toast.LENGTH_SHORT).show();screen.invalidate();}return true;}
            if(pendingOpen==null){pendingOpen=()->{pendingOpen=null;if(!reorderMode)openSelected();};handler.postDelayed(pendingOpen,650);}return true;
        }
        if (key == KeyEvent.KEYCODE_BACK) { finish(); return true; }
        return super.onKeyDown(key, event);
    }

    @Override public boolean onKeyUp(int key,KeyEvent event){
        if((key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)&&pendingOpen!=null){handler.removeCallbacks(pendingOpen);pendingOpen=null;if(!reorderMode)openSelected();return true;}
        return super.onKeyUp(key,event);
    }
    private void moveSelected(int direction){int to=selected+direction;if(selected>=apps.size()||to<0||to>=apps.size())return;Collections.swap(apps,selected,to);selected=to;saveAppOrder();}
    private void saveAppOrder(){StringBuilder b=new StringBuilder();for(ResolveInfo ri:apps){if(b.length()>0)b.append(',');b.append(ri.activityInfo.packageName);}prefs.edit().putString("app_order",b.toString()).apply();}

    private void openSelected() {
        if (selected == apps.size()) { openTvSettings(); return; }
        if (selected == apps.size() + 1) { showSettings(); return; }
        if (selected > apps.size() + 1) return;
        ResolveInfo ri = apps.get(selected);
        Intent launch = new Intent(Intent.ACTION_MAIN).setClassName(ri.activityInfo.packageName, ri.activityInfo.name);
        launch.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(launch); }
        catch (Exception first) {
            Intent fallback = getPackageManager().getLaunchIntentForPackage(ri.activityInfo.packageName);
            if (fallback != null) try { startActivity(fallback); } catch (Exception ignored) { }
        }
    }

    private void openTvSettings() {
        try { startActivity(new Intent("android.settings.SETTINGS")); }
        catch (Exception ignored) { Toast.makeText(this,"تعذر فتح إعدادات التلفاز",Toast.LENGTH_SHORT).show(); }
    }

    private boolean english() { return "en".equals(prefs.getString("language", "ar")); }
    private String tr(String ar, String en) { return english() ? en : ar; }
    private String[] prayerNames() { return english() ? prayerNamesEn : prayerNamesAr; }
    private boolean prayersEnabled() { return prefs.getBoolean("show_prayers", true); }
    private boolean prayersConfigured() {
        for(int i=0;i<5;i++)if(!prefs.contains("prayer"+i)||prayerMinutes(prefs.getString("prayer"+i,""),i)<0)return false;
        return true;
    }

    private void showWelcomeLanguage() {
        new AlertDialog.Builder(this).setTitle("MAWJ")
            .setMessage("اختر لغة التطبيق / Choose your language")
            .setItems(new String[]{"العربية", "English"}, (d, which) -> {
                prefs.edit().putString("language", which == 1 ? "en" : "ar").putBoolean("arabic",which==0).apply();
                askPrayerPreference();
            }).setCancelable(false).show();
    }

    private void askPrayerPreference() {
        new AlertDialog.Builder(this).setTitle(tr("أوقات الصلاة", "Prayer times"))
            .setMessage(tr("هل تريد إظهار أوقات الصلاة على الشاشة؟", "Would you like prayer times on your screen?"))
            .setPositiveButton(tr("نعم، أريدها", "Yes, show them"), (d,w) -> choosePrayerSetup())
            .setNegativeButton(tr("لا", "No"), (d,w) -> {
                prefs.edit().putBoolean("show_prayers", false).putBoolean("setup_done", true).apply();
                screen.invalidate();
            }).setCancelable(false).show();
    }

    private void choosePrayerSetup() {
        new AlertDialog.Builder(this).setTitle(tr("ضبط أوقات الصلاة", "Set prayer times"))
            .setMessage(tr("أدخل أوقات مدينتك من جدول موثوق. لا نعرض حسابًا تلقائيًا غير دقيق.", "Use a trusted local timetable. MAWJ does not guess prayer times automatically."))
            .setPositiveButton(tr("إدخالها الآن", "Enter them now"), (d,w) -> {
                prefs.edit().putBoolean("show_prayers", true).apply();
                askSetupCity();
            })
            .setNegativeButton(tr("لاحقًا من الإعدادات", "Later in Settings"), (d,w) -> {
                prefs.edit().putBoolean("show_prayers", true).putBoolean("setup_done", true).apply();
                screen.invalidate();
            }).setCancelable(false).show();
    }

    private void askSetupCity() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);input.setText(prefs.getString("city", ""));input.setHint(tr("مثال: إسطنبول", "For example: Istanbul"));
        new AlertDialog.Builder(this).setTitle(tr("مدينتك", "Your city")).setMessage(tr("اكتب اسم المدينة التي أخذت منها جدول الصلاة.", "Enter the city used by your prayer timetable."))
            .setView(input).setPositiveButton(tr("التالي", "Next"), (d,w) -> {
                String city=input.getText().toString().trim();
                if(!city.isEmpty())prefs.edit().putString("city",city).apply();
                enterPrayerTime(0);
            }).setNegativeButton(tr("إلغاء", "Cancel"), (d,w) -> finishSetup()).setCancelable(false).show();
    }

    private void enterPrayerTime(int index) {
        if(index>=5){prefs.edit().putBoolean("prayers_configured",true).apply();finishSetup();return;}
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);input.setText(prefs.contains("prayer"+index)?prayerTimes()[index]:"");input.setHint("HH:MM");
        String[] names=prayerNames();
        new AlertDialog.Builder(this).setTitle(names[index]+"  ·  "+(index+1)+"/5")
            .setMessage(tr("أدخل الوقت المحلي بصيغة 24 ساعة، مثل 05:12.", "Enter local time in 24-hour format, for example 05:12."))
            .setView(input).setPositiveButton(tr("التالي", "Next"), (d,w) -> {
                String time=input.getText().toString().trim();
                if(prayerMinutes(time,index)<0){Toast.makeText(this,tr("صيغة الوقت غير صحيحة؛ استخدم ساعة:دقيقة", "Invalid time; use HH:MM"),Toast.LENGTH_SHORT).show();enterPrayerTime(index);return;}
                prefs.edit().putString("prayer"+index,time).apply();enterPrayerTime(index+1);
            }).setNegativeButton(tr("إلغاء", "Cancel"), (d,w) -> finishSetup()).setCancelable(false).show();
    }

    private void finishSetup() {
        prefs.edit().putBoolean("setup_done",true).apply();
        if(screen!=null)screen.invalidate();
    }

    private String[] prayerTimes() { String[] result = new String[5]; for (int i=0;i<5;i++) result[i] = prefs.getString("prayer"+i, defaultTimes[i]); return result; }
    private int prayerMinutes(String raw,int prayerIndex) {
        if(raw==null)return -1;String s=raw.trim();char[] ar="٠١٢٣٤٥٦٧٨٩".toCharArray(),la="0123456789".toCharArray();for(int i=0;i<10;i++)s=s.replace(ar[i],la[i]);
        boolean pm=s.toLowerCase(Locale.ROOT).contains("pm"),am=s.toLowerCase(Locale.ROOT).contains("am");s=s.replaceAll("(?i)\\s*(am|pm)","").trim();String[] a=s.split(":");if(a.length!=2)return -1;
        try{int h=Integer.parseInt(a[0].trim()),m=Integer.parseInt(a[1].trim());if(h<0||h>23||m<0||m>59)return -1;if(pm&&h<12)h+=12;if(am&&h==12)h=0;if(!am&&!pm&&prayerIndex>=2&&h<12)h+=12;return h*60+m;}catch(Exception e){return -1;}
    }
    private int nextPrayerIndex() {
        java.util.Calendar now=java.util.Calendar.getInstance();int minute=now.get(java.util.Calendar.HOUR_OF_DAY)*60+now.get(java.util.Calendar.MINUTE),best=1441,index=0;String[] t=prayerTimes();
        for(int i=0;i<5;i++){int m=prayerMinutes(t[i],i);if(m<0)continue;int delta=(m-minute+1440)%1440;if(delta<best){best=delta;index=i;}}
        return index;
    }
    private void showSettings() {
        String[] options = {tr("لغة التطبيق", "App language"),tr("شكل أرقام الساعة", "Clock digits"),tr("تنسيق الساعة 12 / 24", "12 / 24-hour clock"),tr("المدينة", "City"),tr("إظهار أوقات الصلاة", "Show prayer times"),tr("تعديل أوقات الصلاة", "Edit prayer times"),tr("مدة الخمول قبل شاشة التوقف", "Idle time before screensaver"),tr("معاينة شاشة التوقف", "Preview screensaver"),tr("إعدادات التلفاز الإضافية", "More TV settings")};
        new AlertDialog.Builder(this).setTitle(tr("الإعدادات", "Settings")).setItems(options, (dialog, which) -> {
            if (which == 0) chooseLanguage();
            else if (which == 1) { prefs.edit().putBoolean("arabic", !prefs.getBoolean("arabic", true)).apply(); screen.invalidate(); }
            else if (which == 2) { prefs.edit().putBoolean("24", !prefs.getBoolean("24", false)).apply(); screen.invalidate(); }
            else if (which == 3) editCity();
            else if (which == 4) togglePrayerDisplay();
            else if (which == 5) editPrayerList();
            else if (which == 6) editIdleTimeout();
            else if (which == 7) { saver = true; screen.invalidate(); }
            else showExtraSettings();
        }).setNegativeButton(tr("إغلاق", "Close"), null).show();
    }
    private void chooseLanguage() {
        new AlertDialog.Builder(this).setTitle("Language / اللغة").setItems(new String[]{"العربية", "English"},(d,which)->{
            prefs.edit().putString("language",which==1?"en":"ar").putBoolean("arabic",which==0).apply();screen.invalidate();
        }).show();
    }
    private void togglePrayerDisplay() {
        if(prayersEnabled())prefs.edit().putBoolean("show_prayers",false).apply();
        else if(prayersConfigured())prefs.edit().putBoolean("show_prayers",true).apply();
        else choosePrayerSetup();
        screen.invalidate();
    }
    private void showExtraSettings(){
        String[] actions={"android.settings.SETTINGS","android.settings.WIFI_SETTINGS","android.settings.DISPLAY_SETTINGS","android.settings.SOUND_SETTINGS","android.settings.DEVICE_INFO_SETTINGS","android.settings.APPLICATION_SETTINGS","android.settings.ACCESSIBILITY_SETTINGS","android.settings.SECURITY_SETTINGS","android.settings.INPUT_METHOD_SETTINGS","android.settings.BLUETOOTH_SETTINGS","android.settings.LOCATION_SOURCE_SETTINGS","android.settings.SYSTEM_UPDATE_SETTINGS"};
        String[] titles=english()?new String[]{"TV settings","Network & Internet","Display","Sound","Device info","Apps","Accessibility","Security","Language & keyboard","Bluetooth","Location","System update"}:new String[]{"إعدادات التلفاز","الشبكة والإنترنت","الشاشة","الصوت","معلومات الجهاز","التطبيقات","إمكانية الوصول","الأمان","اللغة ولوحة المفاتيح","Bluetooth","الموقع","تحديث النظام"};
        List<Intent> available=new ArrayList<>();List<String> labels=new ArrayList<>();PackageManager pm=getPackageManager();
        for(int i=0;i<actions.length;i++){Intent intent=new Intent(actions[i]);if(pm.resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY)!=null){available.add(intent);labels.add(titles[i]);}}
        new AlertDialog.Builder(this).setTitle(tr("إعدادات التلفاز المتاحة", "Available TV settings")).setItems(labels.toArray(new String[0]),(dialog,which)->{try{startActivity(available.get(which));}catch(Exception ignored){Toast.makeText(this,tr("تعذر فتح هذه الصفحة", "Could not open this page"),Toast.LENGTH_SHORT).show();}}).setNegativeButton(tr("إغلاق", "Close"),null).show();
    }
    private void editIdleTimeout(){
        final int[] minutes={1,2,3,5,10,15};String[] labels=english()?new String[]{"1 minute","2 minutes","3 minutes","5 minutes","10 minutes","15 minutes"}:new String[]{"دقيقة واحدة","دقيقتان","٣ دقائق","٥ دقائق","١٠ دقائق","١٥ دقيقة"};
        int current=(int)(prefs.getLong("idle_ms",120_000)/60_000);int checked=1;for(int i=0;i<minutes.length;i++)if(minutes[i]==current)checked=i;final int initial=checked;
        new AlertDialog.Builder(this).setTitle(tr("بدء شاشة التوقف بعد", "Start screensaver after")).setSingleChoiceItems(labels,initial,(dialog,which)->{prefs.edit().putLong("idle_ms",minutes[which]*60_000L).apply();resetIdle();dialog.dismiss();}).setNegativeButton(tr("إلغاء", "Cancel"),null).show();
    }
    private void editCity() {
        final android.widget.EditText input = new android.widget.EditText(this); input.setSingleLine(true); input.setText(prefs.getString("city", english()?"":"إسطنبول"));
        new AlertDialog.Builder(this).setTitle(tr("المدينة", "City")).setView(input).setPositiveButton(tr("حفظ", "Save"), (d,w) -> { prefs.edit().putString("city", input.getText().toString()).apply(); screen.invalidate(); }).setNegativeButton(tr("إلغاء", "Cancel"), null).show();
    }
    private void editPrayerList() {
        String[] labels = new String[5]; String[] times = prayerTimes();
        String[] names=prayerNames();
        for (int i=0;i<5;i++) labels[i] = names[i] + "  " + (prefs.contains("prayer"+i)?digits(times[i]):tr("غير مضبوط","Not set"));
        new AlertDialog.Builder(this).setTitle(tr("أوقات الصلاة", "Prayer times")).setMessage(tr("استخدم جدول الصلاة الموثوق لمدينتك.", "Use a trusted prayer timetable for your city.")).setItems(labels, (d,n) -> {
            final android.widget.EditText input = new android.widget.EditText(this); input.setSingleLine(true); input.setText(prefs.contains("prayer"+n)?times[n]:""); input.setHint("HH:MM");
            new AlertDialog.Builder(this).setTitle(names[n]).setView(input).setPositiveButton(tr("حفظ", "Save"), (x,w) -> { String value=input.getText().toString().trim();if(prayerMinutes(value,n)<0){Toast.makeText(this,tr("صيغة الوقت غير صحيحة", "Invalid time format"),Toast.LENGTH_SHORT).show();return;}prefs.edit().putString("prayer"+n, value).putBoolean("prayers_configured",true).putBoolean("show_prayers",true).apply(); screen.invalidate(); }).setNegativeButton(tr("إلغاء", "Cancel"), null).show();
        }).setPositiveButton(tr("تم", "Done"), null).show();
    }

    private String digits(String value) {
        char[] latin = "0123456789".toCharArray(), arabic = "٠١٢٣٤٥٦٧٨٩".toCharArray();
        for (int i=0;i<10;i++) value = value.replace(english()?arabic[i]:latin[i],english()?latin[i]:arabic[i]); return value;
    }
    private String now() {
        String pattern = prefs.getBoolean("24", false) ? "HH:mm" : "h:mm";
        return digits(new SimpleDateFormat(pattern, english()?Locale.ENGLISH:new Locale("ar")).format(new Date()));
    }

    private class Screen extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final int white = 0xffeeeff5, muted = 0xffa3a9b8, gold = 0xffd9bd86, teal = 0xff74bcb9;
        Screen() { super(MainActivity.this); setFocusable(true); setFocusableInTouchMode(true); setLayerType(View.LAYER_TYPE_HARDWARE, null); }
        void fill(Canvas c,int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
        void rect(Canvas c,float l,float t,float r,float b,float radius,int color){fill(c,color);c.drawRoundRect(l,t,r,b,radius,radius,p);}
        void rule(Canvas c,float x1,float y1,float x2,float y2,int color,float width){p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawLine(x1,y1,x2,y2,p);p.setStyle(Paint.Style.FILL);}
        void text(Canvas c,String value,float x,float y,float size,int color,boolean heavy){fill(c,color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",heavy?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.LEFT);c.drawText(value,x,y,p);}
        void center(Canvas c,String value,float x,float y,float size,int color,boolean heavy){fill(c,color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",heavy?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);c.drawText(value,x,y,p);}
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas); float sx=getWidth()/1600f, sy=getHeight()/900f; canvas.save();canvas.scale(sx,sy);
            Paint bg = p; bg.setShader(new LinearGradient(0,0,1600,900,new int[]{0xff090914,0xff241047,0xff550b46,0xff073f49},new float[]{0f,.38f,.72f,1f},Shader.TileMode.CLAMP));canvas.drawRect(0,0,1600,900,bg);bg.setShader(null);
            p.setShader(new android.graphics.RadialGradient(1170,360,570,new int[]{0x4dd01877,0x003c164f},null,Shader.TileMode.CLAMP));canvas.drawRect(560,0,1600,780,p);p.setShader(new android.graphics.RadialGradient(430,770,550,new int[]{0x553b238c,0x00111a35},null,Shader.TileMode.CLAMP));canvas.drawRect(0,340,1000,900,p);p.setShader(null);
            // Saturated violet-magenta ribbon and fine turquoise orbit, matching the supplied reference.
            Path wave=new Path();wave.moveTo(-80,735);wave.cubicTo(265,715,420,675,655,483);wave.cubicTo(875,300,1090,342,1290,332);wave.cubicTo(1425,320,1480,205,1580,158);
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(68);p.setColor(0x753c168d);canvas.drawPath(wave,p);p.setStrokeWidth(43);p.setColor(0x88931582);canvas.drawPath(wave,p);p.setStrokeWidth(2.3f);p.setColor(0xffbd38ee);canvas.drawPath(wave,p);
            Path cool=new Path();cool.moveTo(510,900);cool.cubicTo(710,690,850,530,1070,480);cool.cubicTo(1260,430,1390,450,1510,350);p.setStrokeWidth(1.6f);p.setColor(0xff2b9999);canvas.drawPath(cool,p);p.setStyle(Paint.Style.FILL);
            // Header
            String[] prayer = prayerTimes();int next=nextPrayerIndex();boolean prayerVisible=prayersEnabled()&&prayersConfigured();if(prayerVisible){rect(canvas,1242,42,1524,100,30,0x66304450);text(canvas,tr("الصلاة القادمة", "Next prayer")+"  ·  "+prayerNames()[next]+"  "+digits(prayer[next]),1265,77,14,gold,true);}rule(canvas,76,121,1525,121,0x55494a62,1);
            if(saver){drawIdle(canvas,prayer);canvas.restore();return;}
            text(canvas,new SimpleDateFormat(english()?"EEEE, d MMMM":"EEEE، d MMMM",english()?Locale.ENGLISH:new Locale("ar")).format(new Date()),120,267,18,white,false);
            if(prayerVisible)text(canvas,prefs.getString("city",english()?"":"إسطنبول"),120,235,14,teal,false);
            text(canvas,now(),120,370,88,white,true);
            rect(canvas,120,425,310,480,32,0xffffd994);p.setShader(new LinearGradient(120,425,310,480,0xffffdf9e,0xffff7e91,Shader.TileMode.CLAMP));canvas.drawRoundRect(120,425,310,480,32,32,p);p.setShader(null);p.setColor(0xff251322);Path play=new Path();play.moveTo(151,443);play.lineTo(151,463);play.lineTo(167,453);play.close();canvas.drawPath(play,p);text(canvas,tr("فتح التطبيقات", "Open apps"),179,459,15,0xff281725,true);rect(canvas,322,430,478,476,25,0x443e354e);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x665f566e);canvas.drawRoundRect(322,430,478,476,25,25,p);p.setStyle(Paint.Style.FILL);center(canvas,tr("تخصيص", "Customize"),400,459,14,white,false);
            // Luminous orbital emblem.
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x667ccfd1);canvas.drawCircle(1200,374,165,p);p.setColor(0x884f81bd);p.setPathEffect(new android.graphics.DashPathEffect(new float[]{2,8},0));canvas.drawCircle(1200,374,188,p);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);p.setShader(new android.graphics.RadialGradient(1170,330,135,new int[]{0xfff02575,0xffb61083,0xff64119a},null,Shader.TileMode.CLAMP));canvas.drawCircle(1200,374,102,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xffffeaf5);canvas.drawCircle(1200,374,102,p);p.setColor(0x88ffd7ea);p.setStrokeWidth(1);canvas.drawCircle(1200,374,82,p);p.setStyle(Paint.Style.FILL);if(prayerVisible){center(canvas,tr("الصلاة القادمة", "NEXT PRAYER"),1200,337,14,white,false);center(canvas,prayerNames()[next],1200,374,26,white,true);center(canvas,digits(prayer[next]),1200,418,31,gold,true);}double angle=motionPhase*.32;float dx=1200+(float)Math.cos(angle)*188,dy=374+(float)Math.sin(angle)*188;p.setColor(teal);canvas.drawCircle(dx,dy,5,p);
            // Dynamic row: real installed TV apps, ordered by name and horizontally navigable.
            rect(canvas,76,657,1525,819,38,0xec10101a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x55484660);canvas.drawRoundRect(76,657,1525,819,38,38,p);p.setStyle(Paint.Style.FILL);rule(canvas,76,657,1525,657,0x554b3d60,1);
            int slots=8, total=apps.size()+2;int start=Math.max(0,Math.min(selected-5,total-slots));int visible=Math.min(slots,total-start);float step=180, first=800-(visible-1)*step/2;
            for(int slot=0;slot<visible;slot++){
                int index=start+slot;if(index>=total)break;float x=first+slot*step;boolean focus=index==selected;float size=focus?88:64;
                if(focus){p.setColor(0x66e21b75);canvas.drawCircle(x,727,62,p);}rect(canvas,x-size/2,682,x+size/2,682+size,24,focus?0xff8e117d:0x44212632);
                p.setShader(focus?new LinearGradient(x-size/2,682,x+size/2,682+size,0xffd71773,0xff6316a0,Shader.TileMode.CLAMP):null);canvas.drawRoundRect(x-size/2,682,x+size/2,682+size,24,24,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(focus?3:1);p.setColor(focus?0xffffdf93:0x66534b67);canvas.drawRoundRect(x-size/2,682,x+size/2,682+size,24,24,p);p.setStyle(Paint.Style.FILL);
                if(index<apps.size()){
                    ResolveInfo ri=apps.get(index);Drawable icon=ri.loadIcon(getPackageManager());int inner=focus?48:38;icon.setBounds((int)(x-inner/2),699+(int)((88-size)/2),(int)(x+inner/2),699+(int)((88-size)/2)+inner);icon.draw(canvas);
                    String label=ri.loadLabel(getPackageManager()).toString();if(label.length()>18)label=label.substring(0,17)+"…";center(canvas,label,x,790,focus?15:13,focus?gold:white,focus);
                }else if(index==apps.size()){
                    // Direct shortcut to the TV's system settings, beside installed apps.
                    p.setColor(0xff24313e);canvas.drawCircle(x,722,20,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(focus?gold:0xffb8c8d4);canvas.drawCircle(x,722,12,p);canvas.drawLine(x-18,722,x+18,722,p);canvas.drawLine(x,704,x,740,p);p.setStyle(Paint.Style.FILL);center(canvas,tr("إعدادات التلفاز", "TV settings"),x,790,focus?15:13,focus?gold:white,focus);
                }else{
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(focus?gold:muted);canvas.drawCircle(x,722,17,p);canvas.drawCircle(x,722,5,p);for(int spoke=0;spoke<8;spoke++){double a=spoke*Math.PI/4;canvas.drawLine(x+(float)Math.cos(a)*20,722+(float)Math.sin(a)*20,x+(float)Math.cos(a)*25,722+(float)Math.sin(a)*25,p);}p.setStyle(Paint.Style.FILL);center(canvas,tr("إعدادات MAWJ", "MAWJ settings"),x,790,focus?15:13,focus?gold:white,focus);
                }
            }
            text(canvas,reorderMode?tr("تحريك بالأسهم", "Move with arrows"):"← → "+tr("تنقّل", "Navigate"),80,856,12,reorderMode?gold:muted,false);center(canvas,reorderMode?"OK  "+tr("حفظ الترتيب", "Save order"):"OK  "+tr("فتح التطبيق", "Open app"),800,856,12,reorderMode?gold:muted,false);text(canvas,"MENU  "+tr("الإعدادات", "Settings"),1315,856,12,muted,false);
            canvas.restore();
        }
        float thirtyTwo(){return 34f;}
        void drawIdle(Canvas c,String[] prayer){
            p.setShader(new LinearGradient(0,0,1600,900,new int[]{0xff0b0e20,0xff22114f,0xff132a49,0xff090f20},null,Shader.TileMode.CLAMP));c.drawRect(0,0,1600,900,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(58);p.setColor(0x664b2b9c);Path wave=new Path();wave.moveTo(-80,382);wave.cubicTo(210,95,420,98,615,245);wave.cubicTo(790,387,930,319,1080,175);wave.cubicTo(1245,18,1388,75,1640,216);c.drawPath(wave,p);p.setStrokeWidth(2);p.setColor(0xff9377d5);c.drawPath(wave,p);p.setStrokeWidth(1.5f);p.setColor(0xff36a5ac);Path fine=new Path();fine.moveTo(-10,510);fine.cubicTo(230,300,425,235,600,345);fine.cubicTo(770,458,900,400,1050,326);fine.cubicTo(1260,230,1400,362,1610,445);c.drawPath(fine,p);p.setStyle(Paint.Style.FILL);
            Path hills=new Path();hills.moveTo(0,670);hills.lineTo(170,565);hills.lineTo(290,645);hills.lineTo(430,530);hills.lineTo(560,650);hills.lineTo(710,555);hills.lineTo(850,654);hills.lineTo(1010,520);hills.lineTo(1160,650);hills.lineTo(1320,560);hills.lineTo(1480,666);hills.lineTo(1600,590);hills.lineTo(1600,900);hills.lineTo(0,900);hills.close();p.setColor(0x55352269);c.drawPath(hills,p);p.setColor(0xff090e1f);c.drawOval(-120,690,740,1040,p);c.drawOval(670,690,1710,1030,p);
            for(int i=0;i<34;i++){int x=(i*211+71)%1600,y=(i*137+23)%625;p.setColor((i%5==0)?0xffececf8:0x997d84aa);c.drawCircle(x,y,(i%5==0)?2:1,p);}
            if(prayersEnabled()&&prayersConfigured())text(c,"●",77,86,14,teal,true);
            if(prayersEnabled()&&prayersConfigured())text(c,prefs.getString("city",english()?"":"إسطنبول"),98,84,14,white,false);
            text(c,"MAWJ  ·  "+(english()?"DREAMSCAPE":"DREAMSCAPE"),1360,70,13,teal,true);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(8);p.setColor(0x555c4a94);c.drawCircle(500,395,142,p);p.setStrokeWidth(5);p.setColor(0xffa87bde);c.drawArc(358,253,642,537,-105,255,false,p);p.setStrokeWidth(4);p.setColor(0xff54d3cf);c.drawArc(378,273,622,517,90,92,false,p);p.setStrokeWidth(2);p.setColor(0xffef86c9);c.drawArc(370,265,630,525,-30,120,false,p);p.setStyle(Paint.Style.FILL);center(c,now(),500,415,67,white,true);center(c,new SimpleDateFormat(english()?"EEEE, d MMMM":"EEEE، d MMMM",english()?Locale.ENGLISH:new Locale("ar")).format(new Date()),500,465,14,white,false);double phase=motionPhase*.32;c.drawCircle(500+(float)Math.cos(phase)*142,395+(float)Math.sin(phase)*142,5,tealPaint());
            if(prayersEnabled()&&prayersConfigured()){
                int next=nextPrayerIndex();text(c,tr("الصلاة القادمة", "NEXT PRAYER"),690,385,19,muted,false);text(c,prayerNames()[next]+"  ·  "+digits(prayer[next]),690,438,32,gold,true);rule(c,690,475,1300,475,0x558d7ba8,1);
                rect(c,70,743,1530,854,24,0xc90b101c);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x66515a76);c.drawRoundRect(70,743,1530,854,24,24,p);p.setStyle(Paint.Style.FILL);for(int i=0;i<5;i++){float x=95+i*284;if(i==4)rect(c,x-15,754,x+260,842,20,0x3323a9a1);text(c,prayerNames()[i],x,785,16,i==4?teal:white,false);text(c,digits(prayer[i]),x,823,23,i==4?teal:white,true);if(i<4)rule(c,x+245,773,x+245,827,0x553a3e55,1);}
            }
        }
        Paint tealPaint(){p.setStyle(Paint.Style.FILL);p.setColor(teal);return p;}
    }
}
