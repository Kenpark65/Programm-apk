package de.appvpn
import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.*
import kotlinx.coroutines.currentCoroutineContext
import java.io.File
class AppMonitorService : Service() {
 private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
 private var tunnel: WgTunnel? = null
 private var connected = false
 private var lastPackage: String? = null
 override fun onCreate() {
  super.onCreate()
  if (Build.VERSION.SDK_INT >= 26) {
   val ch = NotificationChannel("appvpn", "AppVPN Automatik", NotificationManager.IMPORTANCE_LOW)
   getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
  }
  startForeground(72, notification("Automatik aktiv · warte auf App"))
  tunnel = WgTunnel(this)
  scope.launch { loop() }
 }
 private suspend fun loop() {
  val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
  val conf = File(filesDir, MainActivity.CONFIG_FILE)
  while (currentCoroutineContext().isActive) {
   try {
    val selected = prefs.getStringSet(MainActivity.SELECTED_APPS, emptySet()) ?: emptySet()
    val pkg = foregroundPackage()
    val wants = pkg != null && selected.contains(pkg) && conf.exists()
    if (wants && !connected) { tunnel?.connect(conf.readText()); connected = true; update("WireGuard verbunden") }
    if (!wants && connected) { tunnel?.disconnect(); connected = false; update("VPN getrennt · Automatik aktiv") }
   } catch (_: Exception) {
    if (connected) runCatching { tunnel?.disconnect() }
    connected = false
    update("Verbindungsfehler · Profil prüfen")
   }
   delay(900)
  }
 }
 private fun foregroundPackage(): String? {
  val mgr = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
  val now = System.currentTimeMillis()
  val events = mgr.queryEvents(now - 8000, now)
  val e = UsageEvents.Event()
  var newest = 0L
  var current = lastPackage
  while (events.hasNextEvent()) {
   events.getNextEvent(e)
   val resume = if (Build.VERSION.SDK_INT >= 29) e.eventType == UsageEvents.Event.ACTIVITY_RESUMED else e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
   val pause = if (Build.VERSION.SDK_INT >= 29) e.eventType == UsageEvents.Event.ACTIVITY_PAUSED else e.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
   if ((resume || pause) && e.timeStamp >= newest) { newest = e.timeStamp; current = if (resume) e.packageName else null }
  }
  if (newest > 0) lastPackage = current
  return current
 }
 private fun notification(s: String): Notification {
  val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "appvpn") else Notification.Builder(this)
  return b.setContentTitle("AppVPN").setContentText(s).setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
 }
 private fun update(s: String) { getSystemService(NotificationManager::class.java).notify(72, notification(s)) }
 override fun onDestroy() { scope.cancel(); if (connected) runCatching { tunnel?.disconnect() }; super.onDestroy() }
 override fun onBind(intent: Intent?): IBinder? = null
}
