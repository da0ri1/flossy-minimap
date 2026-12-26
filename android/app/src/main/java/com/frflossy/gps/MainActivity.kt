package com.frflossy.gps

import android.Manifest.permission.*
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.graphics.Color
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import java.net.URI

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("hud", MODE_PRIVATE) }
    private lateinit var url: EditText
    private lateinit var room: EditText
    private lateinit var status: TextView
    private lateinit var preview: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() { status.text = GpsBridgeService.status
            val web = GpsBridgeService.displayPage
            updateButtons(web!=null)
            if(web != null && web.parent !== preview){
                (web.parent as? ViewGroup)?.removeView(web)
                preview.removeAllViews()
                preview.addView(web)
                web.setOnTouchListener { view,event ->
                    view.parent?.requestDisallowInterceptTouchEvent(event.actionMasked != android.view.MotionEvent.ACTION_UP && event.actionMasked != android.view.MotionEvent.ACTION_CANCEL)
                    false
                }
            }
             handler.postDelayed(this, 750) }
    }
    private fun granted(p: String) = checkSelfPermission(p) == PERMISSION_GRANTED
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
        fun glass(first:String,last:String,r:Int)=android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(Color.parseColor(first),Color.parseColor(last))).apply {
            cornerRadius=dp(r).toFloat()
            if(r>0)setStroke(dp(1),0x33ffffff)
        }
        window.statusBarColor=0xff101b30.toInt()
        window.navigationBarColor=0xff151c30.toInt()
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=glass("#101B30","#284654",0)
        }
        setContentView(root)
        val panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(12),dp(8),dp(12),dp(6))
        }
        val scroll=ScrollView(this).apply {addView(panel)}
        root.addView(scroll,-1,-2)
        val top=LinearLayout(this).apply {gravity=android.view.Gravity.CENTER_VERTICAL}
        panel.addView(top)
        top.addView(TextView(this).apply {
            text="Flossy MiniMap";textSize=21f;setTextColor(Color.WHITE)
            typeface=android.graphics.Typeface.create("sans-serif-medium",0)
        },LinearLayout.LayoutParams(0,-2,1f))
        fun action(title:String,bg:String,fg:String)=Button(this).apply {
            text=title; isAllCaps=false;textSize=14f;minWidth=0;minimumWidth=0
            setPadding(dp(14),0,dp(14),0)
            background=glass(bg,bg,22);setTextColor(Color.parseColor(fg))
        }
        val settings=action("Room","#20FFFFFF","#ECF7FF")
        top.addView(settings,-2,dp(44))
        val fields=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=glass("#25FFFFFF","#10FFFFFF",20)
            setPadding(dp(14),dp(10),dp(14),dp(10))
        }
        panel.addView(fields,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(8)})
        fun field(key:String,title:String,fallback:String):EditText {
            fields.addView(TextView(this).apply{text=title;setTextColor(0xffb8dded.toInt());textSize=13f})
            return EditText(this).also {
                it.setSingleLine();it.setText(prefs.getString(key,fallback));it.textSize=15f
                it.setTextColor(Color.WHITE);fields.addView(it)
            }
        }
        url=field("url","HUD address","")
        room=field("room","OBS room code","")
        settings.setOnClickListener {
            fields.visibility=if(fields.visibility==0)8 else 0
        }
        status=TextView(this).apply {
            text=GpsBridgeService.status;textSize=14f;setTextColor(0xffbee8f2.toInt())
            setPadding(dp(4),dp(6),dp(4),dp(6))
        }
        panel.addView(status)
        val startButton=action("GPS unavailable in beta","#9EF1DF","#0B3033")
        val stopButton=action("Stop","#553044","#FFDDE7")
        top.addView(startButton,LinearLayout.LayoutParams(-2,dp(44)).apply{leftMargin=dp(6)})
        top.addView(stopButton,LinearLayout.LayoutParams(-2,dp(44)).apply{leftMargin=dp(6)})
        startButton.isEnabled=false
        startButton.setOnClickListener{status.text="Native sender is disabled in the community preview."}
        stopButton.setOnClickListener{stopService(Intent(this,GpsBridgeService::class.java))}
        preview=FrameLayout(this)
        root.addView(preview,LinearLayout.LayoutParams(-1,0,1f))
        var previous:Boolean?=null
        updateButtons={active->
            if(previous!=active){
                previous=active
                fields.visibility=if(active)8 else 0
                startButton.visibility=if(active)8 else 0
                stopButton.visibility=if(active)0 else 8
                room.isEnabled=!active;url.isEnabled=!active
            }
        }
        updateButtons(GpsBridgeService.displayPage!=null)
    }
    private var updateButtons:(Boolean)->Unit={}
    override fun onDestroy(){ preview.removeAllViews();super.onDestroy() }
    override fun onResume(){super.onResume();handler.post(refresh)}
    override fun onPause(){handler.removeCallbacks(refresh);super.onPause()}
    private fun prepare(){
        val address=url.text.toString().trim()
        val uri=runCatching { URI(address) }.getOrNull()
        if(uri?.scheme!="https" || uri.host==null || uri.userInfo!=null){url.error="Enter an HTTPS HUD address";return}
        val code=room.text.toString().trim()
        if(!Regex("[a-zA-Z0-9_-]{1,64}").matches(code)){room.error="Enter the exact OBS room code";return}
        prefs.edit().putString("url",address).putString("room",code).apply()
        if(!granted(ACCESS_FINE_LOCATION)){
            requestPermissions(arrayOf(ACCESS_FINE_LOCATION,ACCESS_COARSE_LOCATION),1);return
        }
        notifications()
    }
    private fun notifications(){
        if(Build.VERSION.SDK_INT>=33 && !granted(POST_NOTIFICATIONS))
            requestPermissions(arrayOf(POST_NOTIFICATIONS),2)
        else background()
    }
    private fun background(){
        if(Build.VERSION.SDK_INT>=29 && !granted(ACCESS_BACKGROUND_LOCATION) && !prefs.getBoolean("askedBackground",false)){
            prefs.edit().putBoolean("askedBackground",true).apply()
            if(Build.VERSION.SDK_INT==29){requestPermissions(arrayOf(ACCESS_BACKGROUND_LOCATION),3);return}
            AlertDialog.Builder(this).setTitle("Background location").setMessage("To allow background access, choose Permissions → Location → Allow all the time in Settings. You can also start a foreground stream with precise location while this app is open.")
                .setPositiveButton("Open Settings"){_,_->startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+packageName)))}
                .setNegativeButton("Start stream"){_,_->start()}.show();return
        }
        start()
    }
    private fun start(){ContextCompat.startForegroundService(this,Intent(this,GpsBridgeService::class.java))}
    override fun onRequestPermissionsResult(code:Int, names:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,names,results)
        when(code){
            1 -> if(granted(ACCESS_FINE_LOCATION)) notifications() else Toast.makeText(this,"Enable precise location to stream GPS.",Toast.LENGTH_LONG).show()
            2 -> background()
            3 -> start()
        }
    }
}