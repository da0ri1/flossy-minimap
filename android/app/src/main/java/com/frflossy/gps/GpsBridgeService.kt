package com.frflossy.gps

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.hardware.*
import android.location.*
import android.net.Uri
import android.os.*
import android.webkit.*
import java.util.Locale

class GpsBridgeService : Service(), LocationListener, SensorEventListener {
    companion object { @Volatile var status = "Stopped"; private set
        var displayPage: WebView? = null
            private set
    }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var lock: PowerManager.WakeLock
    private lateinit var locations: LocationManager
    private lateinit var sensors: SensorManager
    private var page: WebView? = null
    private var endpoint: Uri? = null
    private var fix: Location? = null
    private var heading: Double? = null
    private var ready = false
    private var startedAt = 0L
    private var lastResponse = 0L
    private var epoch = 0
    private var lastGps = -100000L
    private val bridge by lazy { assets.open("bridge.js").bufferedReader().use { it.readText() } }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { page?.onResume();page?.resumeTimers();push() }
    }
    override fun onBind(intent:Intent?) = null
    override fun onCreate(){
        super.onCreate()
        locations=getSystemService(LocationManager::class.java)
        sensors=getSystemService(SensorManager::class.java)
        lock=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"FR_FLOSSY:GPS")
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("gps","GPS stream",NotificationManager.IMPORTANCE_LOW))
        val filter=IntentFilter(Intent.ACTION_SCREEN_OFF)
        if(Build.VERSION.SDK_INT>=33) registerReceiver(screen,filter,RECEIVER_NOT_EXPORTED) else registerReceiver(screen,filter)
    }
    @SuppressLint("MissingPermission","WakelockTimeout")
    override fun onStartCommand(intent:Intent?, flags:Int, startId:Int):Int{
        if(intent?.action=="STOP"){stopSelf();return START_NOT_STICKY}
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,1,Intent(this,GpsBridgeService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
        val note=Notification.Builder(this,"gps").setContentTitle("Flossy MiniMap Active").setContentText("Location streaming service is running")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null,"Stop stream",stop).build()).build()
        try {startForeground(1,note)} catch(e:SecurityException){status="Location permission required";stopSelf();return START_NOT_STICKY}
        val prefs=getSharedPreferences("hud",MODE_PRIVATE)
        val target=Uri.parse(prefs.getString("url","")).buildUpon().clearQuery().fragment(null)
            .appendQueryParameter("mode","sender").appendQueryParameter("room",prefs.getString("room","")).build()
        if(target.scheme!="https" || target.host.isNullOrEmpty()){stopSelf();return START_NOT_STICKY}
        if(target==endpoint && page!=null)return START_REDELIVER_INTENT
        endpoint=target
        if(!lock.isHeld)lock.acquire()
        for(provider in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER)){
            try {locations.requestLocationUpdates(provider,1000L,0f,this,Looper.getMainLooper())}
            catch (_:IllegalArgumentException){} catch(_:SecurityException){stopSelf();return START_NOT_STICKY}
        }
        sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {sensors.registerListener(this,it,SensorManager.SENSOR_DELAY_GAME)}
        openPage()
        handler.removeCallbacks(tick);handler.post(tick)
        return START_REDELIVER_INTENT
    }
    private fun allowed(uri: Uri?):Boolean = uri!=null && uri.scheme=="https" && uri.host.equals(endpoint?.host,true) && uri.port==endpoint?.port && uri.userInfo==null
    @SuppressLint("SetJavaScriptEnabled")
    private fun openPage(){
        pendingTurn=false;ready=false;epoch++;startedAt=SystemClock.elapsedRealtime()
        page?.let { (it.parent as? android.view.ViewGroup)?.removeView(it); it.destroy() }
        val web=WebView(this);page=web;displayPage=web
        web.settings.apply {javaScriptEnabled=true;domStorageEnabled=true;allowFileAccess=false;allowContentAccess=false}
        val targetPage=endpoint
        web.webViewClient=object:WebViewClient(){
            override fun shouldInterceptRequest(v:WebView,r:WebResourceRequest):WebResourceResponse? {
                if(r.isForMainFrame && r.url.scheme=="https" && r.url.encodedQuery==targetPage?.encodedQuery && r.url.host==targetPage?.host && r.url.port==targetPage?.port && r.url.encodedPath.orEmpty().ifEmpty { "/" }==targetPage?.encodedPath.orEmpty().ifEmpty { "/" })
                    return WebResourceResponse("text/html","utf-8",assets.open("sender.html"))
                return null
            }
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=r.isForMainFrame && !allowed(r.url)
            override fun onPageStarted(v:WebView,url:String,icon:android.graphics.Bitmap?){ready=false;epoch++}
            override fun onPageFinished(v:WebView,url:String){
                if(v!==page || !allowed(Uri.parse(url)))return
                val generation=epoch
                v.evaluateJavascript(bridge){
                    handler.postDelayed({
                        if(v===page && generation==epoch && allowed(Uri.parse(v.url))){
                            v.evaluateJavascript("""(function(){const b=document.getElementById('btnToggleSender');if(!b||!window.__pushNativeTelemetry)return false;if(!b.classList.contains('active'))b.click();return true})()"""){ result ->
                                if(v===page && generation==epoch){ready=result=="true";lastResponse=SystemClock.elapsedRealtime();push()}
                            }
                        }
                    },1200)
                }
            }
            override fun onRenderProcessGone(v:WebView,detail:RenderProcessGoneDetail):Boolean{
                if(page===v){page=null;displayPage=null;ready=false;epoch++;(v.parent as? android.view.ViewGroup)?.removeView(v);v.destroy();handler.post {if(endpoint!=null)openPage()}}
                return true
            }
        }
        status="Connecting to HUD…";web.onResume();web.resumeTimers();web.loadUrl(endpoint.toString())
    }
    private val tick=object:Runnable {
        override fun run(){
            val now=SystemClock.elapsedRealtime()
            if((!ready && now-startedAt>45000) || (ready && now-lastResponse>30000))openPage() else push()
            handler.postDelayed(this,1000)
        }
    }
    private fun push(){
        val web=page ?: return
        if(!ready || !allowed(Uri.parse(web.url)))return
        if(SystemClock.elapsedRealtimeNanos()-lastTurn>1500000000L)heading=null
        val position=fix?.takeIf {(SystemClock.elapsedRealtimeNanos()-it.elapsedRealtimeNanos)<15000000000L}
        val args=listOf(position?.latitude,position?.longitude,position?.accuracy,position?.takeIf{it.hasSpeed()}?.speed,heading,position?.time,position?.takeIf{it.hasBearing()}?.bearing)
        val generation=epoch
        web.evaluateJavascript("window.__pushNativeTelemetry?.("+args.joinToString(","){it?.toString()?:"null"}+")"){ result ->
            if(page!==web || generation!=epoch)return@evaluateJavascript
            lastResponse=SystemClock.elapsedRealtime()
            val linked=result.contains("PEER: CONNECTED") || result=="\"LIVE\""
            status=when {
                !linked -> "Waiting for OBS room connection"
                result.contains("|home") -> "OBS connected · 300 m home shield active"
                result.contains("|uncertain") -> "OBS connected · GPS overlaps home zone"
                result.contains("|storage") -> "Check saved home settings"
                result.contains("|paused") -> "Sharing paused · tap Resume below"
                result.contains("|panic") -> "Radar hidden by panic control"
                result.contains("|waiting") || result.contains("|stale") -> "OBS connected · waiting for accurate GPS"
                position==null -> "OBS connected · waiting for fresh GPS"
                else -> "LIVE · GPS ±"+position.accuracy.toInt()+" m · ready to lock screen"
            }
        }
    }
    override fun onLocationChanged(value:Location){
        val now=SystemClock.elapsedRealtime()
        if(value.provider==LocationManager.GPS_PROVIDER) lastGps=now else if(now-lastGps<5000)return
        fix=value;push()
    }
    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
    override fun onProviderDisabled(provider:String){}
    override fun onProviderEnabled(provider:String){}
    private val matrix=FloatArray(9)
    private val orientation=FloatArray(3)
    private var lastTurn=0L
    private var pendingTurn=false
    override fun onSensorChanged(event:SensorEvent){
        if(event.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE || event.values.getOrNull(4)?.let { it>0.78f }==true){
            heading=null
            return
        }
        val web=page ?: return
        if(!ready || pendingTurn || event.timestamp-lastTurn<30000000L || !allowed(Uri.parse(web.url)))return
        lastTurn=event.timestamp
        SensorManager.getRotationMatrixFromVector(matrix,event.values)
        heading=(Math.toDegrees(SensorManager.getOrientation(matrix,orientation)[0].toDouble())+360)%360
        pendingTurn=true
        web.evaluateJavascript("window.__pushNativeTelemetry?.(null,null,null,null,$heading,null,null)") {
            if(page===web)pendingTurn=false
        }
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
    override fun onDestroy(){
        endpoint=null;epoch++;handler.removeCallbacksAndMessages(null)
        unregisterReceiver(screen);locations.removeUpdates(this);sensors.unregisterListener(this)
        val old=page;page=null;displayPage=null;(old?.parent as? android.view.ViewGroup)?.removeView(old);old?.destroy()
        if(lock.isHeld)lock.release()
        stopForeground(STOP_FOREGROUND_REMOVE);status="Stopped";super.onDestroy()
    }
}