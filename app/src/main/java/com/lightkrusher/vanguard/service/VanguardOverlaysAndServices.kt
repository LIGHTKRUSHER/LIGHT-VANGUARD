package com.lightkrusher.vanguard.service

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object VanguardOverlayController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null

    private var crosshairView: View? = null
    private var hudView: TextView? = null
    private var blackScreenView: View? = null
    private var dynamicPillView: TextView? = null
    private var assistiveOrbView: View? = null
    private var iosCcTriggerView: View? = null
    private var iosCcPanelView: View? = null
    private var standByView: TextView? = null
    private var edgeLightView: View? = null

    private var activeEqualizer: Equalizer? = null

    private val hudTicker = object : Runnable {
        override fun run() {
            val view = hudView ?: return
            val ctx = view.context
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val availMb = memInfo.availMem / (1024 * 1024)

            val bmIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempTenth = bmIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val level = bmIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val tempC = tempTenth / 10f

            view.text = String.format(
                Locale.US,
                "⚡ VANGUARD HUD\nRAM Free: %d MB\nTemp: %.1f°C • Bat: %d%%",
                availMb,
                tempC,
                level
            )
            mainHandler.postDelayed(this, 1500L)
        }
    }

    private val pillTicker = object : Runnable {
        override fun run() {
            val view = dynamicPillView ?: return
            val ctx = view.context
            val bmIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = bmIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val status = bmIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            view.text = if (charging) {
                "⚡ $timeStr  •  Charging $level%"
            } else {
                "● $timeStr  •  Vanguard $level%"
            }
            mainHandler.postDelayed(this, 3000L)
        }
    }

    private val standByTicker = object : Runnable {
        override fun run() {
            val view = standByView ?: return
            val ctx = view.context
            val bmIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = bmIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val dateStr = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date())
            view.text = "$timeStr\n$dateStr • $level%\n\n(Ketuk 2x untuk menutup StandBy)"
            mainHandler.postDelayed(this, 5000L)
        }
    }

    fun syncAll(context: Context) {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) {
            removeAll()
            return
        }
        if (wm == null) {
            wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        }
        val windowManager = wm ?: return
        val prefs = appCtx.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
        val bancoMode = prefs.getBoolean("vg_banco_mode", false)
        if (bancoMode) {
            removeAll()
            return
        }

        // 1. Crosshair Overlay (Anti-Sentuh)
        if (prefs.getBoolean("vg_ov_crosshair", false)) {
            showOrUpdateCrosshair(appCtx, windowManager, prefs)
        } else {
            removeViewSafe(crosshairView).also { crosshairView = null }
        }

        // 2. Real-Time RAM & Thermal HUD
        if (prefs.getBoolean("vg_ov_hud", false)) {
            showHud(appCtx, windowManager)
        } else {
            mainHandler.removeCallbacks(hudTicker)
            removeViewSafe(hudView).also { hudView = null }
        }

        // 3. Black Screen Auto-Farming AMOLED
        if (prefs.getBoolean("vg_ov_blackscreen", false)) {
            showBlackScreen(appCtx, windowManager, prefs)
        } else {
            removeViewSafe(blackScreenView).also { blackScreenView = null }
        }

        // 4. Dynamic Pill (Live Activities)
        if (prefs.getBoolean("vg_ui_dynamic_pill", false)) {
            showOrUpdateDynamicPill(appCtx, windowManager, prefs)
        } else {
            mainHandler.removeCallbacks(pillTicker)
            removeViewSafe(dynamicPillView).also { dynamicPillView = null }
        }

        // 5. iOS Control Center Edge Trigger
        if (prefs.getBoolean("vg_ui_ios_cc", false)) {
            showIosControlCenterTrigger(appCtx, windowManager)
        } else {
            removeViewSafe(iosCcTriggerView).also { iosCcTriggerView = null }
            removeViewSafe(iosCcPanelView).also { iosCcPanelView = null }
        }

        // 6. iOS AssistiveTouch Floating Orb
        if (prefs.getBoolean("vg_ui_assistive", false)) {
            showAssistiveTouch(appCtx, windowManager)
        } else {
            removeViewSafe(assistiveOrbView).also { assistiveOrbView = null }
        }

        // 7. StandBy Desk Clock Mode
        if (prefs.getBoolean("vg_ui_standby", false)) {
            showStandByClock(appCtx, windowManager, prefs)
        } else {
            mainHandler.removeCallbacks(standByTicker)
            removeViewSafe(standByView).also { standByView = null }
        }

        // 8. Edge Lighting Glow
        if (prefs.getBoolean("vg_ui_edge_light", false)) {
            showEdgeLighting(appCtx, windowManager)
        } else {
            removeViewSafe(edgeLightView).also { edgeLightView = null }
        }
    }

    fun applyAudioEqPreset(context: Context) {
        val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
        val preset = prefs.getString("vg_audio_eq_preset", "FOOTSTEP") ?: "FOOTSTEP"
        runCatching {
            activeEqualizer?.release()
            val eq = Equalizer(0, 0).apply { enabled = true }
            val bands = eq.numberOfBands.toInt()
            val minLvl = eq.bandLevelRange[0]
            val maxLvl = eq.bandLevelRange[1]
            for (i in 0 until bands) {
                val band = i.toShort()
                val targetLevel: Short = when (preset) {
                    "FOOTSTEP" -> if (i >= bands / 2) (maxLvl * 0.75f).toInt().toShort() else (minLvl * 0.25f).toInt().toShort()
                    "BASS" -> if (i == 0) (maxLvl * 0.85f).toInt().toShort() else 0
                    else -> if (i in 1 until bands - 1) (maxLvl * 0.55f).toInt().toShort() else 0
                }
                eq.setBandLevel(band, targetLevel)
            }
            activeEqualizer = eq
        }
    }

    fun removeAll() {
        mainHandler.removeCallbacks(hudTicker)
        mainHandler.removeCallbacks(pillTicker)
        mainHandler.removeCallbacks(standByTicker)
        removeViewSafe(crosshairView).also { crosshairView = null }
        removeViewSafe(hudView).also { hudView = null }
        removeViewSafe(blackScreenView).also { blackScreenView = null }
        removeViewSafe(dynamicPillView).also { dynamicPillView = null }
        removeViewSafe(assistiveOrbView).also { assistiveOrbView = null }
        removeViewSafe(iosCcTriggerView).also { iosCcTriggerView = null }
        removeViewSafe(iosCcPanelView).also { iosCcPanelView = null }
        removeViewSafe(standByView).also { standByView = null }
        removeViewSafe(edgeLightView).also { edgeLightView = null }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun removeViewSafe(view: View?) {
        if (view != null) {
            runCatching { wm?.removeViewImmediate(view) }
        }
    }

    private fun showOrUpdateCrosshair(
        ctx: Context,
        windowManager: WindowManager,
        prefs: android.content.SharedPreferences
    ) {
        val shape = prefs.getString("vg_ov_crosshair_shape", "CROSS") ?: "CROSS"
        val offsetX = prefs.getInt("vg_ov_crosshair_x", 0)
        val offsetY = prefs.getInt("vg_ov_crosshair_y", 0)

        removeViewSafe(crosshairView)
        val view = object : View(ctx) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                strokeWidth = 5f
              style = Paint.Style.STROKE
}
override fun onDraw(canvas: Canvas) {
super.onDraw(canvas)
val cx = width / 2f
val cy = height / 2f
when (shape) {
"DOT" -> {
paint.style = Paint.Style.FILL
canvas.drawCircle(cx, cy, 8f, paint)
}
"CIRCLE" -> {
paint.style = Paint.Style.STROKE
canvas.drawCircle(cx, cy, 24f, paint)
paint.style = Paint.Style.FILL
canvas.drawCircle(cx, cy, 4f, paint)
}
else -> {
paint.style = Paint.Style.STROKE
canvas.drawLine(cx - 24f, cy, cx - 7f, cy, paint)
canvas.drawLine(cx + 7f, cy, cx + 24f, cy, paint)
canvas.drawLine(cx, cy - 24f, cx, cy - 7f, paint)
canvas.drawLine(cx, cy + 7f, cx, cy + 24f, paint)
}
}
}
}
val params = WindowManager.LayoutParams(
140,
140,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.CENTER
x = offsetX
y = offsetY
}
runCatching {
windowManager.addView(view, params)
crosshairView = view
}
}
private fun showHud(ctx: Context, windowManager: WindowManager) {
if (hudView != null) return
val tv = TextView(ctx).apply {
setTextColor(Color.parseColor("#38BDF8"))
textSize = 10.5f
typeface = Typeface.MONOSPACE
setPadding(24, 16, 24, 16)
background = GradientDrawable().apply {
setColor(Color.parseColor("#CC080D1A"))
cornerRadius = 24f
setStroke(2, Color.parseColor("#6638BDF8"))
}
}
val params = WindowManager.LayoutParams(
WindowManager.LayoutParams.WRAP_CONTENT,
WindowManager.LayoutParams.WRAP_CONTENT,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.TOP or Gravity.START
x = 24
y = 110
}
runCatching {
windowManager.addView(tv, params)
hudView = tv
mainHandler.removeCallbacks(hudTicker)
mainHandler.post(hudTicker)
}
}
    private fun showBlackScreen(
        ctx: Context,
        windowManager: WindowManager,
        prefs: android.content.SharedPreferences
    ) {
        if (blackScreenView != null) return
        var lastTap = 0L
        val tv = TextView(ctx).apply {
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.parseColor("#44FFFFFF"))
            text = "AMOLED AFK SAVER ACTIVE\nKetuk 2x layar untuk membuka"
            gravity = Gravity.CENTER
            textSize = 12f
            setOnClickListener {
                val now = SystemClock.elapsedRealtime()
                if (now - lastTap < 450L) {
                    prefs.edit().putBoolean("vg_ov_blackscreen", false).apply()
                    removeViewSafe(this)
                    blackScreenView = null
                }
                lastTap = now
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        )
        runCatching {
            windowManager.addView(tv, params)
            blackScreenView = tv
        }
    }

    private fun showOrUpdateDynamicPill(
        ctx: Context,
        windowManager: WindowManager,
        prefs: android.content.SharedPreferences
    ) {
        val widthScale = prefs.getFloat("vg_ui_pill_width", 1.0f)
        val offsetY = prefs.getInt("vg_ui_pill_y", 10)
        removeViewSafe(dynamicPillView)
        val tv = TextView(ctx).apply {
            setTextColor(Color.WHITE)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val padH = (28 * widthScale).toInt()
            setPadding(padH, 12, padH, 12)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F0060A14"))
                cornerRadius = 99f
                setStroke(2, Color.parseColor("#8838BDF8"))
            }
            setOnClickListener {
                toggleIosControlCenterPanel(ctx, windowManager)
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (offsetY * ctx.resources.displayMetrics.density).toInt()
        }
        runCatching {
            windowManager.addView(tv, params)
            dynamicPillView = tv
            mainHandler.removeCallbacks(pillTicker)
            mainHandler.post(pillTicker)
        }
    }
    
private fun showIosControlCenterTrigger(ctx: Context, windowManager: WindowManager) {
if (iosCcTriggerView != null) return
val handle = View(ctx).apply {
background = GradientDrawable().apply {
setColor(Color.parseColor("#AA38BDF8"))
cornerRadius = 20f
}
setOnClickListener {
toggleIosControlCenterPanel(ctx, windowManager)
}
}
val params = WindowManager.LayoutParams(
18,
150,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.CENTER_VERTICAL or Gravity.END
x = 6
}
runCatching {
windowManager.addView(handle, params)
iosCcTriggerView = handle
}
}
private fun toggleIosControlCenterPanel(ctx: Context, windowManager: WindowManager) {
if (iosCcPanelView != null) {
removeViewSafe(iosCcPanelView)
iosCcPanelView = null
return
}
val audioMgr = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
val maxVol = audioMgr?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
val curVol = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
val container = LinearLayout(ctx).apply {
orientation = LinearLayout.VERTICAL
setPadding(40, 36, 40, 36)
background = GradientDrawable().apply {
setColor(Color.parseColor("#EA0B1222"))
cornerRadius = 44f
setStroke(2, Color.parseColor("#6638BDF8"))
}
val title = TextView(ctx).apply {
text = "iOS Control Center • Vanguard"
setTextColor(Color.WHITE)
textSize = 13.5f
typeface = Typeface.DEFAULT_BOLD
}
addView(title)
val volLabel = TextView(ctx).apply {
text = "Media Volume: $curVol / $maxVol"
setTextColor(Color.parseColor("#94A3B8"))
textSize = 11.5f
setPadding(0, 20, 0, 8)
}
addView(volLabel)
val volSeek = SeekBar(ctx).apply {
max = maxVol
progress = curVol
setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
if (fromUser) {
audioMgr?.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)
volLabel.text = "Media Volume: $p / $maxVol"
}
}
override fun onStartTrackingTouch(sb: SeekBar?) {}
override fun onStopTrackingTouch(sb: SeekBar?) {}
})
}
addView(volSeek)
val closeBtn = TextView(ctx).apply {
text = "Tutup Panel"
setTextColor(Color.parseColor("#38BDF8"))
textSize = 12f
typeface = Typeface.DEFAULT_BOLD
gravity = Gravity.CENTER
setPadding(0, 28, 0, 4)
setOnClickListener {
removeViewSafe(iosCcPanelView)
iosCcPanelView = null
}
}
addView(closeBtn)
}
val params = WindowManager.LayoutParams(
(ctx.resources.displayMetrics.widthPixels * 0.80f).toInt(),
WindowManager.LayoutParams.WRAP_CONTENT,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.CENTER
}
runCatching {
windowManager.addView(container, params)
iosCcPanelView = container
}
}
private fun showAssistiveTouch(ctx: Context, windowManager: WindowManager) {
if (assistiveOrbView != null) return
val orb = View(ctx).apply {
background = GradientDrawable().apply {
shape = GradientDrawable.OVAL
setColor(Color.parseColor("#CC0F172A"))
setStroke(4, Color.parseColor("#CC38BDF8"))
}
setOnClickListener {
toggleIosControlCenterPanel(ctx, windowManager)
}
}
val params = WindowManager.LayoutParams(
116,
116,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.CENTER_VERTICAL or Gravity.START
x = 18
y = 140
}
var initX = 0
var initY = 0
var touchX = 0f
var touchY = 0f
var moved = false
orb.setOnTouchListener { v, event ->
when (event.action) {
MotionEvent.ACTION_DOWN -> {
initX = params.x
initY = params.y
touchX = event.rawX
touchY = event.rawY
moved = false
true
}
MotionEvent.ACTION_MOVE -> {
val dx = (event.rawX - touchX).toInt()
val dy = (event.rawY - touchY).toInt()
if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
params.x = initX + dx
params.y = initY + dy
runCatching { windowManager.updateViewLayout(v, params) }
true
}
MotionEvent.ACTION_UP -> {
if (!moved) v.performClick()
true
}
else -> false
}
}
runCatching {
windowManager.addView(orb, params)
assistiveOrbView = orb
}
}
private fun showStandByClock(
ctx: Context,
windowManager: WindowManager,
prefs: android.content.SharedPreferences
) {
if (standByView != null) return
var lastTap = 0L
val tv = TextView(ctx).apply {
setBackgroundColor(Color.BLACK)
setTextColor(Color.parseColor("#38BDF8"))
gravity = Gravity.CENTER
textSize = 32f
typeface = Typeface.DEFAULT_BOLD
setOnClickListener {
val now = SystemClock.elapsedRealtime()
if (now - lastTap < 450L) {
prefs.edit().putBoolean("vg_ui_standby", false).apply()
mainHandler.removeCallbacks(standByTicker)
removeViewSafe(this)
standByView = null
}
lastTap = now
}
}
val params = WindowManager.LayoutParams(
WindowManager.LayoutParams.MATCH_PARENT,
WindowManager.LayoutParams.MATCH_PARENT,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.OPAQUE
)
runCatching {
windowManager.addView(tv, params)
standByView = tv
mainHandler.removeCallbacks(standByTicker)
mainHandler.post(standByTicker)
}
}
private fun showEdgeLighting(ctx: Context, windowManager: WindowManager) {
if (edgeLightView != null) return
val edge = object : View(ctx) {
private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
style = Paint.Style.STROKE
strokeWidth = 10f
color = Color.parseColor("#AA38BDF8")
}
override fun onDraw(canvas: Canvas) {
super.onDraw(canvas)
val rect = RectF(5f, 5f, width - 5f, height - 5f)
canvas.drawRoundRect(rect, 56f, 56f, paint)
}
}
val params = WindowManager.LayoutParams(
WindowManager.LayoutParams.MATCH_PARENT,
WindowManager.LayoutParams.MATCH_PARENT,
overlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT
)
runCatching {
windowManager.addView(edge, params)
edgeLightView = edge
}
}
}
class VanguardCommandReceiver : BroadcastReceiver() {
override fun onReceive(context: Context, intent: Intent) {
when (intent.action) {
"com.lightkrusher.vanguard.UPDATE_OVERLAYS" -> {
VanguardOverlayController.syncAll(context)
}
"com.lightkrusher.vanguard.UPDATE_AUDIO_EQ" -> {
VanguardOverlayController.applyAudioEqPreset(context)
}
}
}
}
class VanguardBootReceiver : BroadcastReceiver() {
override fun onReceive(context: Context, intent: Intent) {
if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
val prefs = context.getSharedPreferences("vanguard_prefs", Context.MODE_PRIVATE)
if (!prefs.getBoolean("vg_boot_persist_enabled", true)) return
// Anti-Bootloop 2-Step Guard
if (prefs.getBoolean("vg_boot_in_progress", false)) {
// Boot sebelumnya gagal/terhenti mendadak -> batalkan auto-apply demi keamanan
prefs.edit()
.putBoolean("vg_boot_in_progress", false)
.putBoolean("vg_boot_persist_enabled", false)
.apply()
return
}
prefs.edit().putBoolean("vg_boot_in_progress", true).apply()
Handler(Looper.getMainLooper()).postDelayed({
runCatching { VanguardOverlayController.syncAll(context) }
prefs.edit().putBoolean("vg_boot_in_progress", false).apply()
}, 8000L)
}
}
