package ir.mahdi.carlauncher;
import android.Manifest;import android.app.*;import android.bluetooth.BluetoothAdapter;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;import android.location.*;import android.net.wifi.WifiManager;import android.os.*;import android.provider.Settings;import android.text.*;import android.view.*;import android.widget.*;
import java.io.File;import java.util.*;
public class MainActivity extends Activity implements LocationListener {
 private SharedPreferences prefs; private TextView clock,date,speed,avg,max,dist,status; private LinearLayout root; private Handler handler=new Handler(Looper.getMainLooper());
 private Location last; private double distanceM=0,maxKmh=0,movingSec=0; private long lastTime=0; private int accent; private boolean light;
 private final int[] accents={0xFF19C2FF,0xFF00E0A4,0xFFFFB020,0xFFFF5C7A,0xFF8B7CFF};
 private final String[][] cards={
  {"neshan","نشان","مسیریابی","➤"},{"bt","بلوتوث","تماس و موسیقی","♫"},{"radio","رادیو","پخش زنده","◉"},
  {"bazaar","کافه‌بازار","نصب برنامه","▦"},{"files","فایل‌ها","حافظه دستگاه","▤"},{"apps","همه برنامه‌ها","جست‌وجو","☰"}};
 private final Map<String,String[]> keys=new HashMap<>();
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("car",0);accent=accents[prefs.getInt("accent",0)%accents.length];
  keys.put("neshan",new String[]{"neshan","نشان"});keys.put("bt",new String[]{"com.syu.bt","com.fyt.bt","bluetooth","بلوتوث"});keys.put("radio",new String[]{"com.syu.radio","com.fyt.radio","radio","رادیو"});
  keys.put("bazaar",new String[]{"ir.cafebazaar","cafebazaar","کافه‌بازار","بازار"});keys.put("files",new String[]{"filemanager","file manager","files","فایل"});
  buildUi();requestLoc();tick();}
 private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 private GradientDrawable bg(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private TextView tv(String s,float size,int color,int style){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans",style));t.setGravity(Gravity.CENTER);return t;}
 private void buildUi(){
  int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);light=prefs.getBoolean("lightAuto",true)?(hour>=7&&hour<19):prefs.getBoolean("light",false);
  int bgc=light?0xFFEAF2F8:0xFF05080D, panel=light?0xCCFFFFFF:0xB3121D2B, text=light?0xFF102033:0xFFFFFFFF, muted=light?0xFF52677C:0xFF9FB3C8;
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(12),dp(18),dp(14));
  GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{bgc,light?0xFFDCEBF7:0xFF0A1626,light?0xFFF4F8FC:0xFF03060A});root.setBackground(grad);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout timeBox=new LinearLayout(this);timeBox.setOrientation(LinearLayout.VERTICAL);timeBox.setGravity(Gravity.RIGHT);
  clock=tv("",34,text,Typeface.BOLD);clock.setGravity(Gravity.RIGHT);date=tv("",15,muted,Typeface.NORMAL);date.setGravity(Gravity.RIGHT);
  timeBox.addView(clock);timeBox.addView(date);top.addView(timeBox,new LinearLayout.LayoutParams(0,-2,1));
  status=tv("",14,muted,Typeface.NORMAL);status.setPadding(dp(14),dp(8),dp(14),dp(8));status.setBackground(bg(panel,18,0x33FFFFFF));
  status.setOnClickListener(v->showTheme());top.addView(status);root.addView(top);
  LinearLayout body=new LinearLayout(this);body.setPadding(0,dp(12),0,0);
  LinearLayout speedPanel=new LinearLayout(this);speedPanel.setOrientation(LinearLayout.VERTICAL);speedPanel.setGravity(Gravity.CENTER);speedPanel.setPadding(dp(18),dp(10),dp(18),dp(10));speedPanel.setBackground(bg(panel,28,accent));
  speedPanel.addView(tv("سرعت لحظه‌ای",16,muted,Typeface.NORMAL));
  speed=tv("۰",92,text,Typeface.BOLD);speed.setIncludeFontPadding(false);speedPanel.addView(speed);
  speedPanel.addView(tv("کیلومتر بر ساعت",16,accent,Typeface.BOLD));
  LinearLayout stats=new LinearLayout(this);stats.setPadding(0,dp(12),0,0);
  avg=stat(stats,"میانگین","۰",text,muted);max=stat(stats,"بیشینه","۰",text,muted);dist=stat(stats,"مسافت","۰",text,muted);
  speedPanel.addView(stats);speedPanel.setOnLongClickListener(v->{distanceM=0;maxKmh=0;movingSec=0;last=null;updateSpeed(0);toast("سفر صفر شد");return true;});
  body.addView(speedPanel,new LinearLayout.LayoutParams(0,-1,1.05f));
  Space sp=new Space(this);body.addView(sp,new LinearLayout.LayoutParams(dp(14),1));
  GridLayout grid=new GridLayout(this);grid.setColumnCount(3);grid.setRowCount(2);
  for(String[] c:cards){View card=card(c,panel,text,muted);GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=0;lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.rowSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(5),dp(5),dp(5),dp(5));grid.addView(card,lp);}
  body.addView(grid,new LinearLayout.LayoutParams(0,-1,1.65f));
  root.addView(body,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);updateClock();updateStatus();
 }
 private TextView stat(LinearLayout parent,String label,String value,int text,int muted){LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);TextView v=tv(value,20,text,Typeface.BOLD);box.addView(v);box.addView(tv(label,12,muted,Typeface.NORMAL));parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));return v;}
 private View card(String[] c,int panel,int text,int muted){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);box.setPadding(dp(8),dp(8),dp(8),dp(8));box.setBackground(bg(panel,24,0x2AFFFFFF));box.setClickable(true);
  TextView icon=tv(c[3],34,accent,Typeface.BOLD);box.addView(icon);box.addView(tv(c[1],21,text,Typeface.BOLD));box.addView(tv(c[2],13,muted,Typeface.NORMAL));
  box.setOnClickListener(v->{if(c[0].equals("apps"))showApps(null);else launch(c[0],c[1]);});
  box.setOnLongClickListener(v->{if(!c[0].equals("apps"))showApps(c[0]);return true;});return box;
 }
 private void tick(){handler.postDelayed(new Runnable(){public void run(){updateClock();updateStatus();handler.postDelayed(this,1000);}},1000);}
 private void updateClock(){Calendar c=Calendar.getInstance();clock.setText(fa(String.format(Locale.US,"%02d:%02d",c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE))));
  String[] days={"یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه"};int[] j=jalali(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
  String[] months={"فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند"};
  date.setText(days[c.get(Calendar.DAY_OF_WEEK)-1]+"  •  "+fa(j[2]+" "+months[j[1]-1]+" "+j[0]));}
 private int[] jalali(int gy,int gm,int gd){int[] gdm={0,31,59,90,120,151,181,212,243,273,304,334};int gy2=gm>2?gy+1:gy;long days=355666L+365L*gy+(gy2+3)/4-(gy2+99)/100+(gy2+399)/400+gd+gdm[gm-1];int jy=(int)(-1595+33*(days/12053));days%=12053;jy+=4*(days/1461);days%=1461;if(days>365){jy+=(days-1)/365;days=(days-1)%365;}int jm,jd;if(days<186){jm=1+(int)(days/31);jd=1+(int)(days%31);}else{jm=7+(int)((days-186)/30);jd=1+(int)((days-186)%30);}return new int[]{jy,jm,jd};}
 private String fa(Object s){String x=String.valueOf(s);StringBuilder b=new StringBuilder();for(char ch:x.toCharArray())b.append(ch>='0'&&ch<='9'?(char)('۰'+ch-'0'):ch);return b.toString();}
 private void updateStatus(){boolean wifi=false,bt=false,gps=false;try{wifi=((WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).isWifiEnabled();}catch(Exception ignored){}
  try{BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();bt=a!=null&&a.isEnabled();}catch(Exception ignored){}
  try{gps=((LocationManager)getSystemService(LOCATION_SERVICE)).isProviderEnabled(LocationManager.GPS_PROVIDER);}catch(Exception ignored){}
  long free=new File(Environment.getDataDirectory().getPath()).getFreeSpace()/1073741824L;
  status.setText("GPS "+(gps?"●":"○")+"   وای‌فای "+(wifi?"●":"○")+"   بلوتوث "+(bt?"●":"○")+"   آزاد "+fa(free)+" گیگ  ⚙");}
 private void requestLoc(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},7);return;}startLoc();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startLoc();else toast("برای نمایش سرعت، مجوز موقعیت را فعال کن");}
 private void startLoc(){try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,500,1,this);}catch(Exception e){toast("GPS در دسترس نیست");}}
 public void onLocationChanged(Location loc){double kmh=loc.hasSpeed()?loc.getSpeed()*3.6:0;long now=System.currentTimeMillis();
  if(last!=null&&lastTime>0){double d=loc.distanceTo(last);double dt=(now-lastTime)/1000.0;if(d<500&&dt>0&&dt<10){distanceM+=d;if(kmh>2)movingSec+=dt;if(!loc.hasSpeed())kmh=d/dt*3.6;}}
  last=loc;lastTime=now;if(kmh>maxKmh)maxKmh=kmh;updateSpeed(kmh);}
 private void updateSpeed(double kmh){speed.setText(fa(String.valueOf(Math.round(kmh))));double a=movingSec>0?(distanceM/movingSec*3.6):0;avg.setText(fa(String.valueOf(Math.round(a))));max.setText(fa(String.valueOf(Math.round(maxKmh))));dist.setText(fa(String.format(Locale.US,"%.1f",distanceM/1000)).replace('.', '٫'));}
 public void onStatusChanged(String p,int s,Bundle b){}public void onProviderEnabled(String p){updateStatus();}public void onProviderDisabled(String p){updateStatus();}
 private List<ResolveInfo> launchables(){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> list=getPackageManager().queryIntentActivities(i,0);Collections.sort(list,(a,b)->label(a).compareToIgnoreCase(label(b)));return list;}
 private String label(ResolveInfo r){return String.valueOf(r.loadLabel(getPackageManager()));}
 private void launch(String id,String title){String pkg=prefs.getString("pkg_"+id,null);Intent intent=pkg==null?null:getPackageManager().getLaunchIntentForPackage(pkg);
  if(intent==null){for(ResolveInfo r:launchables()){String hay=(r.activityInfo.packageName+" "+label(r)).toLowerCase(Locale.ROOT);for(String k:keys.get(id))if(hay.contains(k.toLowerCase(Locale.ROOT))){intent=getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName);break;}if(intent!=null)break;}}
  if(intent==null&&id.equals("files"))intent=new Intent(Intent.ACTION_VIEW).setType("*/*");
  if(intent==null){toast("برنامه «"+title+"» پیدا نشد؛ روی کارت نگه دار و برنامه‌اش را انتخاب کن");return;}
  intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(intent);}catch(Exception e){toast("باز کردن «"+title+"» ممکن نشد");}}
 private void showApps(String assignId){
  List<ResolveInfo> all=launchables();LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(10),dp(16),dp(10));
  EditText search=new EditText(this);search.setHint("جست‌وجوی برنامه");search.setTextColor(Color.WHITE);search.setHintTextColor(Color.GRAY);box.addView(search);
  ListView list=new ListView(this);box.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));
  final List<ResolveInfo> shown=new ArrayList<>(all);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<String>());list.setAdapter(adapter);
  Runnable refresh=()->{adapter.clear();shown.clear();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);for(ResolveInfo r:all){if(q.isEmpty()||label(r).toLowerCase(Locale.ROOT).contains(q)||r.activityInfo.packageName.contains(q)){shown.add(r);adapter.add(label(r));}}adapter.notifyDataSetChanged();};
  refresh.run();search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){refresh.run();}public void afterTextChanged(Editable s){}});
  AlertDialog dialog=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle(assignId==null?"همه برنامه‌ها":"انتخاب برنامه این کارت").setView(box).setNegativeButton("بستن",null).create();
  list.setOnItemClickListener((p,v,pos,id)->{ResolveInfo r=shown.get(pos);if(assignId!=null){prefs.edit().putString("pkg_"+assignId,r.activityInfo.packageName).apply();toast("برنامه کارت تنظیم شد");}else{Intent i=getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName);if(i!=null)startActivity(i);}dialog.dismiss();});
  dialog.show();
 }
 private void showTheme(){String[] items={"تغییر رنگ تأکیدی","حالت روشن/تیره خودکار","حالت روشن","حالت تیره","تنظیمات اندروید","انتخاب لانچر پیش‌فرض"};
  new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("تنظیمات لانچر").setItems(items,(d,w)->{
   if(w==0){int n=(prefs.getInt("accent",0)+1)%accents.length;prefs.edit().putInt("accent",n).apply();accent=accents[n];buildUi();}
   else if(w==1){prefs.edit().putBoolean("lightAuto",true).apply();buildUi();}
   else if(w==2){prefs.edit().putBoolean("lightAuto",false).putBoolean("light",true).apply();buildUi();}
   else if(w==3){prefs.edit().putBoolean("lightAuto",false).putBoolean("light",false).apply();buildUi();}
   else if(w==4)startActivity(new Intent(Settings.ACTION_SETTINGS));
   else startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
  }).show();}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 public void onBackPressed(){}
 protected void onDestroy(){handler.removeCallbacksAndMessages(null);try{((LocationManager)getSystemService(LOCATION_SERVICE)).removeUpdates(this);}catch(Exception ignored){}super.onDestroy();}
}
