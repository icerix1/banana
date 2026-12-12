package com.bananalab.setup12;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.Arrays;

public final class Setup extends Activity {
 static final String TARGET="com.bananalab.full12";
 static WeakReference<Setup> current=new WeakReference<>(null);
 private TextView state;
 private ProgressBar progress;
 private Button start;
 private Thread worker;
 private boolean working,installed;
 private int previous=-1;
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private TextView line(LinearLayout box,String value,int sp,int color){
  TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(sp);
  t.setPadding(0,dp(8),0,dp(8));box.addView(t);return t;
 }
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);current=new WeakReference<>(this);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff141922);scroll.setFitsSystemWindows(true);
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(dp(24),dp(38),dp(24),dp(30));scroll.addView(box);setContentView(scroll);
  line(box,"BANANA  /  FULL",16,0xfff6cf66);
  line(box,"12 modelos sin conexión",29,Color.WHITE);
  line(box,"8 para conversar y 4 para audio, recuerdos, imágenes y herramientas.",17,0xffdee4ee);
  line(box,"1. Elegí Banana-Full-12.apks de la carpeta que extrajiste. Dejá el archivo entero.\n\n2. Mantené la pantalla abierta mientras se verifica cada parte.\n\n3. Confirmá la instalación de Banana Full en Android.",16,0xffdee4ee);
  line(box,"Este asistente solo acepta el paquete incluido en esta descarga. No necesita internet. Después podés desinstalar el asistente sin borrar Banana Full.",14,0xffb8c7da);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  progress.setMax(100);box.addView(progress,new LinearLayout.LayoutParams(-1,dp(20)));
  state=line(box,spaceAdvice(),15,0xfff6cf66);
  start=new Button(this);start.setAllCaps(false);start.setText("Elegir paquete e instalar");
  start.setOnClickListener(v->choose());box.addView(start,new LinearLayout.LayoutParams(-1,dp(56)));
  if(!Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a")){
   state.setText("Esta edición necesita Android ARM64.");start.setEnabled(false);
  }
 }
 private String spaceAdvice(){
  long free=getFilesDir().getUsableSpace();
  String available=String.format(java.util.Locale.ROOT,"%.1f",free/1e9).replace('.',',');
  return "Espacio interno libre · "+available+" GB. Recomendamos 15 GB libres después de extraer el ZIP. Android necesita espacio temporal mientras instala.";
 }
 private boolean allowed(){return Build.VERSION.SDK_INT<26||getPackageManager().canRequestPackageInstalls();}
 private void choose(){
  if(working)return;
  if(installed){
   Intent launch=getPackageManager().getLaunchIntentForPackage(TARGET);
   if(launch!=null)startActivity(launch);else state.setText("Abrí Banana Full desde el menú del teléfono.");
   return;
  }
  try{
   if(!allowed()){
    state.setText("Android te va a pedir permiso para instalar desde esta app. Podés revocarlo al terminar.");
    startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())),2);return;
   }
   startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1);
  }catch(Exception problem){done("No se pudo abrir el selector o el permiso de instalación.",false);}
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==2){
   if(allowed())choose();else state.setText("Falta el permiso de instalación de Android.");return;
  }
  if(code!=1||result!=RESULT_OK||data==null||data.getData()==null||working)return;
  final Uri file=data.getData();
  working=true;start.setEnabled(false);previous=-1;progress.setProgress(0);
  state.setText("Preparando la instalación…");
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  worker=new Thread(()->install(file),"banana-install");worker.start();
 }
 private void install(Uri uri){
  PackageInstaller pi=getPackageManager().getPackageInstaller();
  boolean submitted=false;int id=-1;
  try{
   BundleReader bundle=new BundleReader(getAssets().open("parts.tsv"));
   PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
   params.setSize(bundle.total);params.setAppPackageName(TARGET);
   if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
   id=pi.createSession(params);
   try(PackageInstaller.Session session=pi.openSession(id);InputStream in=getContentResolver().openInputStream(uri)){
    if(in==null)throw new IOException("No se pudo abrir el archivo.");
    bundle.copy(in,new BundleReader.Writer(){
     public OutputStream open(String name,long length)throws IOException{return session.openWrite(name,0,length);}
     public void sync(OutputStream out)throws IOException{session.fsync(out);}
     public void progress(long copied,long total){
      int percent=(int)(copied*100/total);
      if(percent==previous)return;
      previous=percent;
      runOnUiThread(()->{progress.setProgress(percent);state.setText("Verificando la app y los modelos · "+percent+" %");});
     }
    });
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    int flags=PendingIntent.FLAG_UPDATE_CURRENT;
    if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
    Intent callback=new Intent(this,Result.class).setAction("com.bananalab.setup12.RESULT");
    PendingIntent token=PendingIntent.getBroadcast(this,id,callback,flags);
    runOnUiThread(()->state.setText("Confirmá la instalación en Android."));
    session.commit(token.getIntentSender());submitted=true;
   }
  }catch(Exception error){
   String reason=error.getMessage();
   runOnUiThread(()->done("No se pudo instalar. Revisá el espacio y el archivo elegido. "+(reason==null?"":reason),false));
  }finally{if(id!=-1&&!submitted)try{pi.abandonSession(id);}catch(Exception ignored){}}
 }
 void done(String message,boolean success){
  getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  working=false;installed=success;state.setText(message);start.setEnabled(true);
  start.setText(success?"Abrir Banana Full":"Elegir paquete e instalar");
 }
 @Override public void onDestroy(){
  if(worker!=null)worker.interrupt();
  if(current.get()==this)current.clear();
  super.onDestroy();
 }
}
