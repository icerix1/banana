package com.bananalab.lite;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;

public final class OfflineModelActivity extends Activity {
 private LinearLayout box; private TextView status; private boolean importing; private Thread worker;
 @Override public void onCreate(Bundle state){super.onCreate(state);render();}
 private void render(){
  box=new LinearLayout(this);box.setOrientation(1);box.setPadding(24,20,24,20);
  ScrollView pane=new ScrollView(this);pane.addView(box);setContentView(pane);
  int count=OfflineModels.PACKS.length;
  int embedded=0;
  long weight=0;
  for(OfflineModels.Pack p:OfflineModels.PACKS){
   if(EmbeddedModels.has(this,p))embedded++;
   weight+=p.bytes;
  }
  if(FullExtras.INCLUDED)for(OfflineModels.Pack p:FullExtras.FILES)weight+=p.bytes;
  String variant=ExperimentalEdition.ENABLED?"Full Experimental · Built with Llama":"Hybrid";
  TextView intro=new TextView(this);
  intro.setText("Banana · "+variant+"\n"+(FullExtras.INCLUDED?"12 modelos locales":count+" modelos de chat")+" · "+
    String.format(java.util.Locale.ROOT,"%.2f GB",weight/1e9)+" de pesos aprox.\n"+
    (embedded==count?"Todos vienen incluidos. No hace falta descargar archivos adicionales.":
     embedded+" incluidos. Podés descargar los que faltan o importar sus archivos GGUF.")+
    (ExperimentalEdition.ENABLED?"\nLa cuantización experimental puede reducir la precisión.":"")+
    "\nEl chat abre un modelo por vez. Reservá espacio temporal para el más grande.");
  box.addView(intro);
  if(ExperimentalEdition.EXTENDED){
   TextView terms=new TextView(this);
   terms.setText("Los modelos Gemma están sujetos a los términos de Gemma y las restricciones de uso de su sección 3.2. Consultá Notice.txt y las condiciones incluidas en licenses/.");
   box.addView(terms);
  }
  if(FullExtras.INCLUDED){
   TextView more=new TextView(this);
   more.setText("\nBanana Full · 8 modelos de chat y 4 especializados\n"+OfflineSkills.list(this)+
       "\n\nAbrí IA local en el chat para dictar, analizar una foto, buscar recuerdos o usar herramientas.");
   box.addView(more);
  }
  status=new TextView(this);status.setText(OfflineModels.available()?"Motor llama.cpp disponible":"Falta compilar el motor llama.cpp en esta APK.");box.addView(status);
  if(!FullExtras.DIRECT){
  long missing=OfflineModels.missingBytes(this);
  Button all=new Button(this);all.setText(missing==0?"Todos los modelos disponibles":"Instalar todas las IA desde Banana · "+String.format(java.util.Locale.ROOT,"%.2f GB",missing/1e9));all.setEnabled(missing>0);box.addView(all);
  all.setOnClickListener(v->{if(importing)return;long need=OfflineModels.missingBytes(this);
   new AlertDialog.Builder(this).setTitle("Instalación automática").setMessage("Banana descargará aproximadamente "+String.format(java.util.Locale.ROOT,"%.2f GB",need/1e9)+" directamente de Hugging Face. Se recomienda Wi-Fi. Los archivos se verifican y guardan en la app, sin navegador ni importación manual. Revisá las licencias en los enlaces de cada modelo. Mantené esta pantalla abierta.").setNegativeButton("Cancelar",null).setPositiveButton("Instalar",(d,w)->startAll()).show();});
  }
  CheckBox enabled=new CheckBox(this);enabled.setText("Priorizar chat offline (sin envío remoto de la consulta)");enabled.setChecked(OfflineModels.enabled(this));box.addView(enabled);
  enabled.setOnCheckedChangeListener((b,on)->OfflineModels.prefs(this).edit().putBoolean("enabled",on).apply());
  CheckBox kv=new CheckBox(this);kv.setText("Caché de atención Q8 experimental (puede variar las respuestas)");kv.setChecked(OfflineModels.prefs(this).getBoolean("compactKV",false));box.addView(kv);kv.setOnCheckedChangeListener((b,on)->OfflineModels.prefs(this).edit().putBoolean("compactKV",on).apply());
  String[] modes=new String[count+3],labels=new String[count+3];
  modes[0]="auto";labels[0]="Automático · según la consulta";
  modes[1]="review";labels[1]="Contrastar dos respuestas y revisar";
  modes[2]="council";labels[2]="Consejo de todos los disponibles · lento";
  for(int i=0;i<count;i++){
   OfflineModels.Pack pack=OfflineModels.PACKS[i];
   modes[3+i]=pack.id;
   labels[3+i]=pack.name+" · "+OfflineChat.role(pack.id);
  }
  Spinner mode=new Spinner(this);
  ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
  a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  mode.setAdapter(a);
  String stored=OfflineModels.prefs(this).getString("mode","auto");for(int i=0;i<modes.length;i++)if(modes[i].equals(stored))mode.setSelection(i);box.addView(mode);
  mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int pos,long id){OfflineModels.prefs(OfflineModelActivity.this).edit().putString("mode",modes[pos]).apply();}public void onNothingSelected(android.widget.AdapterView<?> p){}});
  if(FullExtras.DIRECT)return;
  TextView archiveInfo=new TextView(this);archiveInfo.setText("\nBanco BNC experimental: "+(OfflineModels.bank(this).isFile()?String.format(java.util.Locale.ROOT,"%.2f GB",OfflineModels.bank(this).length()/1e9):"no instalado")+". Reconstruye un GGUF temporalmente al usarlo; conserva sus bytes exactos.");box.addView(archiveInfo);
  Button archive=new Button(this);archive.setText("Importar banco BNC verificado");box.addView(archive);
  archive.setOnClickListener(v->{if(importing)return;new AlertDialog.Builder(this).setMessage("El banco reemplaza los GGUF coincidentes sólo después de verificar cada modelo. Para inferencia hace falta espacio temporal para un GGUF completo. Conservá la copia original hasta probarlo.").setNegativeButton("Cancelar",null).setPositiveButton("Elegir archivo",(d,w)->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("*/*");pick.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(pick,250);}).show();});
  if(OfflineModels.bank(this).isFile()){Button drop=new Button(this);drop.setText("Eliminar banco BNC completo");box.addView(drop);drop.setOnClickListener(v->{if(importing)return;new AlertDialog.Builder(this).setMessage("¿Eliminar todos los modelos almacenados en el banco? Los GGUF independientes no se borran.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{try{OfflineModels.removeBank(this);render();}catch(Exception e){status.setText(e.getMessage());}}).show();});}
  for(int i=0;i<OfflineModels.PACKS.length;i++){
   final int n=i;OfflineModels.Pack pack=OfflineModels.PACKS[i];
   TextView info=new TextView(this);info.setText("\n"+pack.name+" · "+OfflineChat.role(pack.id)+"\n"+String.format(java.util.Locale.ROOT,"%.2f GB",pack.bytes/1e9)+(OfflineModels.rawInstalled(this,pack)?" · GGUF instalado":OfflineModels.archived(this,pack)?" · archivado en BNC":EmbeddedModels.has(this,pack)?" · incluido en la APK":" · no instalado"));box.addView(info);
   Button download=new Button(this);download.setText("Descarga / licencia");box.addView(download);download.setOnClickListener(v->{if(!importing)try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(pack.page())));}catch(Exception e){status.setText("No hay navegador disponible.");}});
   Button install=new Button(this);install.setText("Importar GGUF y verificar SHA-256");box.addView(install);install.setOnClickListener(v->{if(importing)return;Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("*/*");pick.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(pick,200+n);}catch(Exception e){status.setText("No hay selector de archivos.");}});
   if(OfflineModels.rawInstalled(this,pack)||OfflineModels.archived(this,pack)){Button remove=new Button(this);remove.setText("Eliminar pesos");box.addView(remove);remove.setOnClickListener(v->{if(importing)return;new AlertDialog.Builder(this).setMessage("¿Eliminar "+pack.name+"? Si está en un banco compartido se desactiva su acceso; el espacio se libera al eliminar el banco completo.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{try{OfflineModels.remove(this,pack);render();}catch(Exception e){status.setText(e.getMessage());}}).show();});}
  }
  Button cancel=new Button(this);cancel.setText("Cancelar descarga o importación");box.addView(cancel);cancel.setOnClickListener(v->{if(worker!=null)worker.interrupt();});
  TextView hint=new TextView(this);hint.setText("Prueba: modelo offline: explicame qué es la gravedad. Para funciones originales, escribí herramientas banana: seguido de la orden (esa ruta puede usar internet). GPT-OSS no forma parte de este paquete móvil.");box.addView(hint);
 }
 private void startAll(){
  if(importing)return;
  importing=true;status.setText("Preparando instalación automática…");
  getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  worker=new Thread(()->{String outcome;
   try{
    ModelDownload.all(getApplicationContext(),(pack,bytes,index,count)->runOnUiThread(()->{
     if(!isDestroyed())status.setText("Modelo "+index+"/"+count+" · "+pack.name+" · "+(bytes/1000000)+" / "+(pack.bytes/1000000)+" MB");
    }));
    if(OfflineModels.missingBytes(getApplicationContext())==0){
     OfflineModels.prefs(getApplicationContext()).edit().putBoolean("enabled",true).apply();
     outcome="Los "+OfflineModels.PACKS.length+" modelos están disponibles. Chat offline activado.";
    }else outcome="Instalación incompleta.";
   }catch(Exception e){outcome="Descarga interrumpida: "+(e.getMessage()==null?"operación cancelada":e.getMessage())+". Los modelos ya verificados quedan instalados. Volvé a pulsar Instalar para continuar con los faltantes.";}
   final String message=outcome;runOnUiThread(()->{importing=false;worker=null;if(!isDestroyed()){getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);render();status.setText(message);}});
  },"banana-model-download");worker.start();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);int index=request-200;
  if(request==250&&result==RESULT_OK&&data!=null&&data.getData()!=null&&!importing){
   final Uri uri=data.getData();importing=true;status.setText("Importando y verificando banco BNC…");
   worker=new Thread(()->{String outcome;try{outcome=OfflineModels.installBank(getApplicationContext(),getContentResolver().openInputStream(uri),n->runOnUiThread(()->{if(!isDestroyed())status.setText("Copiando banco · "+(n/1000000)+" MB");}));}catch(Exception e){outcome="Banco no instalado: "+e.getMessage();}final String message=outcome;runOnUiThread(()->{importing=false;worker=null;if(!isDestroyed()){render();status.setText(message);}});},"banana-bnc-import");worker.start();return;
  }
  if(index<0||index>=OfflineModels.PACKS.length||result!=RESULT_OK||data==null||data.getData()==null||importing)return;
  Uri uri=data.getData();OfflineModels.Pack pack=OfflineModels.PACKS[index];importing=true;status.setText("Importando "+pack.name+"…");
  worker=new Thread(()->{String outcome;try{OfflineModels.install(getApplicationContext(),pack,getContentResolver().openInputStream(uri),n->runOnUiThread(()->{if(!isDestroyed())status.setText("Verificando "+pack.name+" · "+(n/1000000)+" MB");}));outcome="Paquete verificado e instalado.";}catch(Exception e){outcome="No instalado: "+(e.getMessage()==null?"operación cancelada":e.getMessage());}final String message=outcome;runOnUiThread(()->{importing=false;worker=null;if(!isDestroyed()){render();status.setText(message);}});},"banana-gguf-import");
  worker.start();
 }
 @Override protected void onDestroy(){if(worker!=null)worker.interrupt();super.onDestroy();}
}
