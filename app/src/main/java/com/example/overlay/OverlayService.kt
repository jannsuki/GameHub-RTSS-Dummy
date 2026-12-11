package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.managers.FontManager
import com.example.managers.OverlayRuntimeBus
import com.example.managers.OverlayRuntimeState
import com.example.ui.theme.GameHubRtssTheme
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class OverlayService : Service() {

  companion object {
    const val CHANNEL_ID = "gamehub_rtss_overlay_channel"
    const val NOTIFICATION_ID = 1001

    const val ACTION_START = "com.example.overlay.ACTION_START"
    const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
    const val ACTION_TOGGLE_HIDE = "com.example.overlay.ACTION_TOGGLE_HIDE"
    const val ACTION_TOGGLE_LOCK = "com.example.overlay.ACTION_TOGGLE_LOCK"

    fun start(context: Context) {
      val intent = Intent(context, OverlayService::class.java).apply { action = ACTION_START }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, OverlayService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }
  }

  private lateinit var windowManager: WindowManager
  private lateinit var fontManager: FontManager
  private var overlayView: ComposeView? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var lifecycleOwner: OverlayLifecycleOwner? = null

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    fontManager = FontManager(applicationContext)
    createNotificationChannel()
    startForegroundWithNotification()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        OverlayRuntimeBus.setServiceRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_HIDE -> {
        val current = OverlayRuntimeBus.state.value.isHidden
        OverlayRuntimeBus.setHidden(!current)
        updateNotification()
      }
      ACTION_TOGGLE_LOCK -> {
        val current = OverlayRuntimeBus.state.value.isLocked
        OverlayRuntimeBus.setLocked(!current)
        updateNotification()
      }
      else -> {
        if (!Settings.canDrawOverlays(this)) {
          OverlayRuntimeBus.setServiceRunning(false)
          stopSelf()
          return START_NOT_STICKY
        }
        if (overlayView == null) {
          attachOverlayWindow()
        }
        OverlayRuntimeBus.setServiceRunning(true)
        updateNotification()
      }
    }
    return START_STICKY
  }

  private fun attachOverlayWindow() {
    val current = OverlayRuntimeBus.state.value
    val owner = OverlayLifecycleOwner().also {
      it.performRestore()
      it.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
      it.handleLifecycleEvent(Lifecycle.Event.ON_START)
      it.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }
    lifecycleOwner = owner

    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        computeWindowFlags(current),
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = current.config.windowState.x
        y = current.config.windowState.y
      }
    layoutParams = params

    val composeView =
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setViewTreeLifecycleOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        setViewTreeViewModelStoreOwner(owner)
        setContent {
          GameHubRtssTheme {
            val runtimeState by OverlayRuntimeBus.state.collectAsState()
            FloatingOverlayRoot(
              state = runtimeState,
              fontManager = fontManager,
              onDragWindow = { dxPx, dyPx -> moveWindowBy(dxPx, dyPx) },
              onResizeWidth = { deltaDp -> resizeWindowWidth(deltaDp) },
              onToggleLock = {
                OverlayRuntimeBus.setLocked(!runtimeState.isLocked)
                updateNotification()
              },
              onToggleHide = {
                OverlayRuntimeBus.setHidden(!runtimeState.isHidden)
                updateNotification()
              },
              onStopService = {
                OverlayRuntimeBus.setServiceRunning(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
              },
            )
          }
        }
      }
    overlayView = composeView
    windowManager.addView(composeView, params)

    // Reactively sync WindowManager flags and position whenever state changes from UI
    serviceScope.launch {
      OverlayRuntimeBus.state
        .map { Triple(it.isLocked, it.isHidden, it.config.windowState) }
        .distinctUntilChanged()
        .collect { (locked, hidden, windowState) ->
          val view = overlayView ?: return@collect
          val lp = layoutParams ?: return@collect
          val newFlags = computeWindowFlags(OverlayRuntimeBus.state.value)
          var changed = false
          if (lp.flags != newFlags) {
            lp.flags = newFlags
            changed = true
          }
          if (lp.x != windowState.x || lp.y != windowState.y) {
            lp.x = windowState.x
            lp.y = windowState.y
            changed = true
          }
          val desiredVisibility = if (hidden) android.view.View.GONE else android.view.View.VISIBLE
          if (view.visibility != desiredVisibility) {
            view.visibility = desiredVisibility
          }
          if (changed && view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, lp)
          }
          updateNotification()
        }
    }
  }

  private fun computeWindowFlags(state: OverlayRuntimeState): Int {
    val base =
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    val touchThrough =
      state.isHidden || (state.isLocked && state.config.windowState.touchThroughWhenLocked)
    return if (touchThrough) {
      base or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    } else {
      base
    }
  }

  private fun moveWindowBy(dxPx: Float, dyPx: Float) {
    val view = overlayView ?: return
    val lp = layoutParams ?: return
    if (OverlayRuntimeBus.state.value.isLocked) return

    lp.x = (lp.x + dxPx.roundToInt()).coerceAtLeast(0)
    lp.y = (lp.y + dyPx.roundToInt()).coerceAtLeast(0)
    if (view.isAttachedToWindow) {
      windowManager.updateViewLayout(view, lp)
    }
    val currentWidth = OverlayRuntimeBus.state.value.config.windowState.widthDp
    OverlayRuntimeBus.notifyWindowMovedOrResized(lp.x, lp.y, currentWidth)
  }

  private fun resizeWindowWidth(deltaDp: Float) {
    if (OverlayRuntimeBus.state.value.isLocked) return
    val ws = OverlayRuntimeBus.state.value.config.windowState
    val baseWidth = if (ws.widthDp <= 0f) 220f else ws.widthDp
    val newWidth = (baseWidth + deltaDp).coerceIn(130f, 420f)
    OverlayRuntimeBus.notifyWindowMovedOrResized(ws.x, ws.y, newWidth)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.overlay_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = getString(R.string.overlay_channel_desc)
          setShowBadge(false)
        }
      manager.createNotificationChannel(channel)
    }
  }

  private fun startForegroundWithNotification() {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun updateNotification() {
    val manager = getSystemService(NotificationManager::class.java)
    manager.notify(NOTIFICATION_ID, buildNotification())
  }

  private fun buildNotification(): Notification {
    val state = OverlayRuntimeBus.state.value
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val hideIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, OverlayService::class.java).apply { action = ACTION_TOGGLE_HIDE },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val lockIntent =
      PendingIntent.getService(
        this,
        2,
        Intent(this, OverlayService::class.java).apply { action = ACTION_TOGGLE_LOCK },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent =
      PendingIntent.getService(
        this,
        3,
        Intent(this, OverlayService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val statusText =
      buildString {
        append(if (state.isHidden) "Hidden" else "Visible")
        append(" • ")
        append(if (state.isLocked) "Locked (Touch-Through)" else "Unlocked (Draggable)")
      }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_rtss_hud)
      .setContentTitle(getString(R.string.overlay_notification_title))
      .setContentText(statusText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openAppIntent)
      .addAction(0, if (state.isHidden) "Show" else "Hide", hideIntent)
      .addAction(0, if (state.isLocked) "Unlock" else "Lock", lockIntent)
      .addAction(0, "Stop", stopIntent)
      .build()
  }

  override fun onDestroy() {
    super.onDestroy()
    serviceScope.cancel()
    OverlayRuntimeBus.setServiceRunning(false)
    overlayView?.let { view ->
      if (view.isAttachedToWindow) {
        windowManager.removeViewImmediate(view)
      }
    }
    overlayView = null
    lifecycleOwner?.apply {
      handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
      handleLifecycleEvent(Lifecycle.Event.ON_STOP)
      handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
      viewModelStore.clear()
    }
    lifecycleOwner = null
  }

  override fun onBind(intent: Intent?): IBinder? = null
}

@Composable
private fun FloatingOverlayRoot(
  state: OverlayRuntimeState,
  fontManager: FontManager,
  onDragWindow: (Float, Float) -> Unit,
  onResizeWidth: (Float) -> Unit,
  onToggleLock: () -> Unit,
  onToggleHide: () -> Unit,
  onStopService: () -> Unit,
) {
  val density = LocalDensity.current

  if (state.isHidden) return

  val dragModifier =
    if (!state.isLocked) {
      Modifier.pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          onDragWindow(dragAmount.x, dragAmount.y)
        }
      }
    } else {
      Modifier
    }

  Column(modifier = dragModifier) {
    // When unlocked, show a compact floating control header so users can drag, lock, hide, or stop
    if (!state.isLocked) {
      Row(
        modifier =
          Modifier.padding(bottom = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xD912151E))
            .border(1.dp, RtssOrange.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Default.DragIndicator,
          contentDescription = "Drag overlay",
          tint = RtssOrange,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "RTSS HUD",
          color = Color.White,
          fontSize = 10.sp,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = "Lock overlay position",
          tint = TelemetryCyan,
          modifier = Modifier.size(15.dp).clickable { onToggleLock() },
        )
        Icon(
          imageVector = Icons.Default.VisibilityOff,
          contentDescription = "Hide overlay",
          tint = Color(0xFFB0BEC5),
          modifier = Modifier.size(15.dp).clickable { onToggleHide() },
        )
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Stop overlay",
          tint = Color(0xFFFF5252),
          modifier = Modifier.size(15.dp).clickable { onStopService() },
        )
      }
    }

    Box {
      RtssOverlayContent(
        config = state.config,
        resolveFontFamily = { fontId -> fontManager.getFontFamily(fontId) },
        liveDisplayValues = state.liveDisplayValues,
      )

      // Corner resize handle when unlocked
      if (!state.isLocked) {
        Box(
          modifier =
            Modifier.align(Alignment.BottomEnd)
              .clip(RoundedCornerShape(4.dp))
              .background(RtssOrange.copy(alpha = 0.85f))
              .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                  change.consume()
                  val deltaDp = with(density) { dragAmount.x.toDp().value }
                  onResizeWidth(deltaDp)
                }
              }
              .padding(3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.OpenInFull,
            contentDescription = "Resize overlay width",
            tint = Color.Black,
            modifier = Modifier.size(10.dp),
          )
        }
      }
    }
  }
}

private class OverlayLifecycleOwner :
  LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
  private val lifecycleRegistry = LifecycleRegistry(this)
  private val savedStateRegistryController = SavedStateRegistryController.create(this)
  private val store = ViewModelStore()

  override val lifecycle: Lifecycle
    get() = lifecycleRegistry

  override val savedStateRegistry: SavedStateRegistry
    get() = savedStateRegistryController.savedStateRegistry

  override val viewModelStore: ViewModelStore
    get() = store

  fun performRestore() {
    savedStateRegistryController.performRestore(null)
  }

  fun handleLifecycleEvent(event: Lifecycle.Event) {
    lifecycleRegistry.handleLifecycleEvent(event)
  }
}
