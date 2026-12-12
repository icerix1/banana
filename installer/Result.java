package com.bananalab.setup12;

import android.content.*;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

public final class Result extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent result){
  int status=result.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
  Setup ui=Setup.current.get();
  if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
   Intent confirm=result.getParcelableExtra(Intent.EXTRA_INTENT);
   if(confirm!=null){
    try{context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
    catch(Exception ignored){}
   }
  }
  boolean ok=status==PackageInstaller.STATUS_SUCCESS;
  String text=ok?"Banana Full y las 12 IA se instalaron juntas.":
    status==PackageInstaller.STATUS_FAILURE_ABORTED?"Instalación cancelada.":
    status==PackageInstaller.STATUS_FAILURE_STORAGE?"No hay espacio suficiente para instalar. Liberá espacio en el almacenamiento interno y volvé a elegir el paquete.":
    "Android no completó la instalación. "+result.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
  if(ui!=null)ui.done(text,ok);else Toast.makeText(context,text,Toast.LENGTH_LONG).show();
 }
}
