package de.appvpn
import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File
private val BG=Color(0xFF090D0F); private val PANEL=Color(0xFF171D20); private val LINE=Color(0xFF273237); private val CYAN=Color(0xFF20C6C8); private val MUTED=Color(0xFF879398); private val WHITE=Color(0xFFF2F6F7)
class MainActivity: ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { Dashboard(this) } }
 companion object { const val PREFS="appvpn_prefs"; const val SELECTED_APPS="selected_apps"; const val CONFIG_FILE="wireguard.conf" }
}
private data class AppRow(val pkg:String,val label:String)
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Dashboard(activity: Activity) {
 val ctx=activity
 val prefs=remember { ctx.getSharedPreferences(MainActivity.PREFS,Context.MODE_PRIVATE) }
 var selected by remember { mutableStateOf(prefs.getStringSet(MainActivity.SELECTED_APPS,emptySet())?.toSet()?:emptySet()) }
 var config by remember { mutableStateOf(File(ctx.filesDir,MainActivity.CONFIG_FILE).exists()) }
 var running by remember { mutableStateOf(false) }
 var message by remember { mutableStateOf("RTSS läuft – warte auf eine ausgewählte App") }
 var apps by remember { mutableStateOf(emptyList<AppRow>()) }
 fun loadApps() {
  val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
  apps=ctx.packageManager.queryIntentActivities(intent,0).map { AppRow(it.activityInfo.packageName,it.loadLabel(ctx.packageManager).toString()) }.distinctBy { it.pkg }.filter { it.pkg!=ctx.packageName }.sortedBy { it.label.lowercase() }
 }
 fun usageOk():Boolean {
  val ops=ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
  return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),ctx.packageName)==AppOpsManager.MODE_ALLOWED
 }
 fun start() { ContextCompat.startForegroundService(ctx,Intent(ctx,AppMonitorService::class.java)); running=true; message="Automatik aktiv · warte auf App" }
 val vpnRequest=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { if(it.resultCode==Activity.RESULT_OK) start() else message="VPN-Berechtigung abgelehnt" }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri:Uri? ->
  if(uri!=null) try {
   val raw=ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }?:error("Datei nicht lesbar")
   require(raw.contains("[Interface]") && raw.contains("[Peer]")) { "Ungültiges WireGuard-Profil" }
   File(ctx.filesDir,MainActivity.CONFIG_FILE).writeText(raw); config=true; message="WireGuard-Profil importiert"
  } catch(e:Exception) { message="Import fehlgeschlagen: ${e.message}" }
 }
 LaunchedEffect(Unit) { loadApps() }
 MaterialTheme(colorScheme=darkColorScheme(primary=CYAN,background=BG,surface=PANEL,onSurface=WHITE,onBackground=WHITE)) {
  Scaffold(containerColor=BG,topBar={ TopAppBar(title={ Row(verticalAlignment=Alignment.CenterVertically) { Text("APP ",color=MUTED,fontSize=15.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp); Text("VPN DASHBOARD",color=CYAN,fontSize=17.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp) } },colors=TopAppBarDefaults.topAppBarColors(containerColor=BG)) }) { pad ->
   LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(13.dp),contentPadding=PaddingValues(bottom=28.dp)) {
    item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) { Text("AUTOMATIK",color=MUTED,fontSize=12.sp,letterSpacing=2.sp); Text(if(running) "● AKTIV" else "● INAKTIV",color=if(running) CYAN else Color(0xFFE56B72),fontWeight=FontWeight.Bold,fontSize=12.sp) } } 
    item { PanelCard("WIREGUARD TUNNEL") {
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text("VERBINDUNGSSTATUS",color=MUTED,fontSize=11.sp); Text(if(running) "● BEREIT" else "● GETRENNT",color=if(running) CYAN else Color(0xFFE56B72),fontSize=11.sp,fontWeight=FontWeight.Bold) }
     Box(Modifier.fillMaxWidth().height(112.dp),contentAlignment=Alignment.Center) { Surface(shape=RoundedCornerShape(100.dp),color=Color(0xFF202A2E),modifier=Modifier.size(104.dp),border=BorderStroke(3.dp,CYAN)) { Box(contentAlignment=Alignment.Center) { Text("VPN",color=CYAN,fontSize=27.sp,fontWeight=FontWeight.Bold) } } }
     Text(message,color=MUTED,fontSize=12.sp)
    } }
    item { PanelCard("WIREGUARD PROFIL") {
     Text(if(config) "KONFIGURATION GELADEN" else "KEINE KONFIGURATION",color=if(config) CYAN else Color(0xFFE5A45F),fontSize=12.sp,fontWeight=FontWeight.Bold)
     Button(onClick={picker.launch(arrayOf("text/*","application/octet-stream"))},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=CYAN,contentColor=BG)) { Text("KONFIGURATION IMPORTIEREN",fontWeight=FontWeight.Bold) }
    } }
    item { PanelCard("APP-AUTOMATION") {
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text("VPN FÜR AUSGEWÄHLTE APPS",color=MUTED,fontSize=11.sp); Text("${selected.size} AUSGEWÄHLT",color=CYAN,fontSize=11.sp,fontWeight=FontWeight.Bold) }
     OutlinedButton(onClick={loadApps()},modifier=Modifier.fillMaxWidth()) { Text("APP-LISTE AKTUALISIEREN") }
    } }
    items(apps,key={it.pkg}) { app ->
     Row(Modifier.fillMaxWidth().background(PANEL,RoundedCornerShape(12.dp)).padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) { Text(app.label,color=WHITE,fontWeight=FontWeight.Medium); Text(app.pkg,color=MUTED,fontSize=10.sp) }
      Checkbox(checked=selected.contains(app.pkg),onCheckedChange={ checked -> selected=if(checked) selected+app.pkg else selected-app.pkg; prefs.edit().putStringSet(MainActivity.SELECTED_APPS,selected).apply() },colors=CheckboxDefaults.colors(checkedColor=CYAN))
     }
    }
    item { PanelCard("AUTOMATIK STEUERUNG") {
     Button(onClick={
      when {
       !config -> message="Bitte zuerst eine WireGuard-Konfiguration importieren."
       selected.isEmpty() -> message="Bitte mindestens eine App auswählen."
       !usageOk() -> { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); message="Nutzungszugriff für AppVPN erlauben und danach erneut starten." }
       else -> { val p=VpnService.prepare(ctx); if(p!=null) vpnRequest.launch(p) else start() }
      }
     },enabled=!running,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=CYAN,contentColor=BG)) { Text("AUTOMATIK STARTEN",fontWeight=FontWeight.Bold) }
     OutlinedButton(onClick={ctx.stopService(Intent(ctx,AppMonitorService::class.java));running=false;message="Automatik gestoppt"},enabled=running,modifier=Modifier.fillMaxWidth()) { Text("AUTOMATIK STOPPEN") }
     Text("Android benötigt Nutzungszugriff und die VPN-Systemfreigabe. Die permanente Benachrichtigung zeigt die laufende Überwachung.",color=MUTED,fontSize=11.sp)
    } }
   }
  }
 }
}
@Composable private fun PanelCard(title:String,content:@Composable ColumnScope.()->Unit) {
 Card(colors=CardDefaults.cardColors(containerColor=PANEL),shape=RoundedCornerShape(20.dp),border=BorderStroke(1.dp,LINE)) {
  Column(Modifier.fillMaxWidth().padding(17.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { Text(title,color=MUTED,fontSize=12.sp,letterSpacing=1.5.sp,fontWeight=FontWeight.SemiBold); content() }
 }
}
