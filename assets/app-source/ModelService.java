package com.bananalab.lite;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Foreground service for the one download the person asked for, with its progress and a button to pause it. */
public final class ModelService extends Service {
 static final int NOTICE = 6611; static final String CHANNEL = "banana-modelos";
 Thread task;
 Notification notification(String text, int percent) {
  NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
  if (Build.VERSION.SDK_INT >= 26) { NotificationChannel channel = new NotificationChannel(CHANNEL, "Descarga de modelos", NotificationManager.IMPORTANCE_LOW); channel.setSound(null, null); channel.enableVibration(false); manager.createNotificationChannel(channel); }
  int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
  PendingIntent open = PendingIntent.getActivity(this, 11, new Intent(this, StartActivity.class), flags), pause = PendingIntent.getService(this, 12, new Intent(this, ModelService.class).setAction("pause"), flags);
  Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
  b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("Banana · descarga de modelo").setContentText(text).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setPriority(Notification.PRIORITY_LOW).addAction(android.R.drawable.ic_media_pause, "Pausar", pause);
  if (percent >= 0) b.setProgress(100, percent, false);
  return b.build();
 }
 void show(String text, int percent, boolean ongoing) { try { Notification n = notification(text, percent); if (!ongoing) n.flags &= ~Notification.FLAG_ONGOING_EVENT; ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(ongoing ? NOTICE : NOTICE + 1, n); } catch (Exception ignored) {} }
 @Override public int onStartCommand(Intent intent, int flags, int startId) {
  if (intent != null && "pause".equals(intent.getAction())) { Descarga.cancel(this); return START_NOT_STICKY; }
  final Modelos.Model m = Modelos.byId(Modelos.prefs(this).getString("pendiente", ""));
  if (m == null) { stopSelf(); return START_NOT_STICKY; }
  try { Notification note = notification("Preparando " + m.name, 0); if (Build.VERSION.SDK_INT >= 34) startForeground(NOTICE, note, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(NOTICE, note); }
  catch (Exception e) { Descarga.note = "Android no permitió iniciar la descarga visible: " + e.getClass().getSimpleName(); stopSelf(); return START_NOT_STICKY; }
  if (task != null && task.isAlive()) return START_STICKY;
  task = new Thread(new Runnable() { public void run() {
   PowerManager.WakeLock wake = null;
   try {
    PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
    if (power != null) { wake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Banana:modelo"); wake.acquire(6 * 60 * 60 * 1000L); }
    final long[] last = {0};
    Descarga.run(ModelService.this, m, Descarga.NETWORK, new Descarga.Progress() { public void at(long done, long total) {
     long now = System.currentTimeMillis(); if (now - last[0] < 1500) return; last[0] = now;
     show(m.name + ": " + Modelos.size(done) + " de " + Modelos.size(total), (int) (done * 100 / Math.max(1, total)), true);
    } });
   } finally {
    if (wake != null && wake.isHeld()) wake.release();
    stopForeground(true); show(Descarga.note, -1, false); stopSelf();
   }
  } }, "banana-descarga");
  task.start();
  return START_STICKY;
 }
 @Override public IBinder onBind(Intent intent) { return null; }
 @Override public void onDestroy() { if (task != null && task.isAlive()) { Descarga.stop = true; task.interrupt(); } super.onDestroy(); }
 @Override public void onTimeout(int startId, int type) { Descarga.stop = true; if (task != null) task.interrupt(); }
}
