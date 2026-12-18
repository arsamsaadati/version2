package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import com.example.MainActivity
import com.example.data.NetworkStatusSnapshot
import com.example.data.NetworkTransportKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * System-wide floating `4G+` badge with animated luminous halo & 14 light particles
 * rendered via WindowManager (TYPE_APPLICATION_OVERLAY) across all screens and apps
 * even when the app UI is closed.
 */
class GlobalNetworkAuraController(
  private val serviceContext: Context,
  private val onPositionCommitted: (x: Int, y: Int) -> Unit,
) {
  private val windowManager =
    serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

  private var overlayView: AuraOverlayView? = null
  private var windowLayoutParams: WindowManager.LayoutParams? = null
  private var savedX: Int = -1
  private var savedY: Int = -1

  fun setSavedPosition(x: Int, y: Int) {
    savedX = x
    savedY = y
    val view = overlayView ?: return
    val lp = windowLayoutParams ?: return
    if (x >= 0 && y >= 0 && (lp.x != x || lp.y != y)) {
      lp.x = x
      lp.y = y
      try {
        windowManager.updateViewLayout(view, lp)
      } catch (_: Exception) {}
    }
  }

  fun update(
    shouldShow: Boolean,
    snapshot: NetworkStatusSnapshot,
  ) {
    val canDraw =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(serviceContext)
    if (!shouldShow || !canDraw) {
      detach()
      return
    }

    if (overlayView == null) {
      attach()
    }
    overlayView?.updateSnapshot(snapshot)
  }

  fun detach() {
    val view = overlayView ?: return
    overlayView = null
    windowLayoutParams = null
    try {
      windowManager.removeViewImmediate(view)
    } catch (_: Exception) {
      try {
        windowManager.removeView(view)
      } catch (_: Exception) {}
    }
  }

  @SuppressLint("RtlHardcoded")
  private fun attach() {
    val dm = serviceContext.resources.displayMetrics
    val density = dm.density
    val widthPx = (92f * density).toInt()
    val heightPx = (44f * density).toInt()
    val defaultX =
      if (savedX >= 0) savedX else (dm.widthPixels - widthPx - (12f * density).toInt()).coerceAtLeast(0)
    val defaultY =
      if (savedY >= 0) savedY else (6f * density).toInt()

    val overlayType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    val params =
      WindowManager.LayoutParams(
        widthPx,
        heightPx,
        overlayType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        x = defaultX
        y = defaultY
      }

    val view =
      AuraOverlayView(serviceContext).apply {
        setOnDragListener(
          onMove = { dx, dy ->
            val currentLp = windowLayoutParams ?: return@setOnDragListener
            currentLp.x = (currentLp.x + dx).coerceIn(0, (dm.widthPixels - widthPx).coerceAtLeast(0))
            currentLp.y = (currentLp.y + dy).coerceIn(0, (dm.heightPixels - heightPx).coerceAtLeast(0))
            try {
              windowManager.updateViewLayout(this, currentLp)
            } catch (_: Exception) {}
          },
          onDragFinished = {
            val currentLp = windowLayoutParams ?: return@setOnDragListener
            savedX = currentLp.x
            savedY = currentLp.y
            onPositionCommitted(currentLp.x, currentLp.y)
          },
          onSingleTap = {
            val launch =
              Intent(serviceContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
              }
            try {
              serviceContext.startActivity(launch)
            } catch (_: Exception) {}
          },
        )
      }

    try {
      windowManager.addView(view, params)
      overlayView = view
      windowLayoutParams = params
    } catch (_: Exception) {
      overlayView = null
      windowLayoutParams = null
    }
  }
}

private class AuraOverlayView(context: Context) : View(context) {
  private val density = context.resources.displayMetrics.density
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

  private var snapshot = NetworkStatusSnapshot()
  private var phaseRad = 0f
  private var pulse = 0.85f

  private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val borderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.3f * density
    }
  private val textPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 11.5f * density
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.LEFT
    }
  private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val pillRect = RectF()

  private var lastRawX = 0f
  private var lastRawY = 0f
  private var downRawX = 0f
  private var downRawY = 0f
  private var dragging = false

  private var moveCallback: ((Int, Int) -> Unit)? = null
  private var dragEndCallback: (() -> Unit)? = null
  private var tapCallback: (() -> Unit)? = null

  private val animator =
    ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 3600L
      repeatCount = ValueAnimator.INFINITE
      interpolator = LinearInterpolator()
      addUpdateListener { anim ->
        val frac = anim.animatedValue as Float
        phaseRad = frac * (2f * PI.toFloat())
        pulse = 0.7f + 0.3f * sin(phaseRad * 3f)
        if (snapshot.isOnline && snapshot.transport == NetworkTransportKind.WIFI) {
          invalidate()
        }
      }
    }

  fun setOnDragListener(
    onMove: (Int, Int) -> Unit,
    onDragFinished: () -> Unit,
    onSingleTap: () -> Unit,
  ) {
    moveCallback = onMove
    dragEndCallback = onDragFinished
    tapCallback = onSingleTap
  }

  fun updateSnapshot(newSnapshot: NetworkStatusSnapshot) {
    if (snapshot == newSnapshot) return
    snapshot = newSnapshot
    if (newSnapshot.isOnline && newSnapshot.transport == NetworkTransportKind.WIFI) {
      if (!animator.isStarted) animator.start()
    } else {
      if (animator.isRunning) animator.cancel()
    }
    invalidate()
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    if (snapshot.isOnline && snapshot.transport == NetworkTransportKind.WIFI && !animator.isStarted) {
      animator.start()
    }
  }

  override fun onDetachedFromWindow() {
    animator.cancel()
    super.onDetachedFromWindow()
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downRawX = event.rawX
        downRawY = event.rawY
        lastRawX = event.rawX
        lastRawY = event.rawY
        dragging = false
        return true
      }
      MotionEvent.ACTION_MOVE -> {
        val totalDx = abs(event.rawX - downRawX)
        val totalDy = abs(event.rawY - downRawY)
        if (!dragging && (totalDx > touchSlop || totalDy > touchSlop)) {
          dragging = true
        }
        if (dragging) {
          val dx = (event.rawX - lastRawX).toInt()
          val dy = (event.rawY - lastRawY).toInt()
          lastRawX = event.rawX
          lastRawY = event.rawY
          if (dx != 0 || dy != 0) moveCallback?.invoke(dx, dy)
        }
        return true
      }
      MotionEvent.ACTION_UP -> {
        if (dragging) {
          dragEndCallback?.invoke()
        } else {
          tapCallback?.invoke()
        }
        dragging = false
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val cx = w / 2f
    val cy = h / 2f
    val isWifi = snapshot.isOnline && snapshot.transport == NetworkTransportKind.WIFI
    val isCellular = snapshot.isOnline && snapshot.transport == NetworkTransportKind.CELLULAR

    if (isWifi) {
      val maxR = (minOf(w, h) * 0.96f).coerceAtLeast(1f)
      haloPaint.shader =
        RadialGradient(
          cx,
          cy,
          maxR,
          intArrayOf(
            Color.argb((128 * pulse).toInt().coerceIn(40, 160), 56, 189, 248),
            Color.argb((74 * pulse).toInt().coerceIn(20, 110), 251, 191, 36),
            Color.TRANSPARENT,
          ),
          floatArrayOf(0f, 0.55f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawCircle(cx, cy, maxR, haloPaint)

      // 14 orbiting luminous light particles
      val particleCount = 14
      for (i in 0 until particleCount) {
        val baseAngle = (i.toFloat() / particleCount) * (2f * PI.toFloat())
        val angle = baseAngle + phaseRad * (if (i % 2 == 0) 1f else -0.65f)
        val radialScale = 0.68f + 0.28f * sin(phaseRad * 2f + i * 0.9f)
        val px = cx + cos(angle) * (w * 0.43f * radialScale)
        val py = cy + sin(angle) * (h * 0.42f * radialScale)
        val alpha = ((0.55f + 0.45f * sin(phaseRad * 3f + i)).coerceIn(0.25f, 1f) * 255).toInt()
        val pRadius = if (i % 3 == 0) 2.3f * density else 1.55f * density
        particlePaint.color =
          when (i % 3) {
            0 -> Color.argb(alpha, 125, 211, 252)
            1 -> Color.argb(alpha, 253, 230, 138)
            else -> Color.argb(alpha, 255, 255, 255)
          }
        canvas.drawCircle(px, py, pRadius, particlePaint)
      }
    }

    val pillW = 62f * density
    val pillH = 24f * density
    pillRect.set(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)

    pillPaint.color =
      when {
        isWifi -> Color.argb(236, 15, 23, 42)
        isCellular -> Color.argb(228, 17, 24, 39)
        else -> Color.argb(220, 69, 10, 10)
      }
    borderPaint.color =
      when {
        isWifi -> Color.argb(220, 56, 189, 248)
        isCellular -> Color.argb(200, 34, 197, 94)
        else -> Color.argb(200, 248, 113, 113)
      }

    val corner = 11f * density
    canvas.drawRoundRect(pillRect, corner, corner, pillPaint)
    canvas.drawRoundRect(pillRect, corner, corner, borderPaint)

    val label = if (snapshot.isOnline) "4G+" else "OFF"
    textPaint.color =
      when {
        isWifi -> Color.rgb(125, 211, 252)
        isCellular -> Color.rgb(134, 239, 172)
        else -> Color.rgb(254, 202, 202)
      }
    val textY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(label, pillRect.left + 10f * density, textY, textPaint)

    // Draw 4 crisp signal bars on the right side of the pill
    barPaint.color =
      when {
        isWifi -> Color.rgb(253, 230, 138)
        isCellular -> Color.rgb(74, 222, 128)
        else -> Color.rgb(248, 113, 113)
      }
    val startBarX = pillRect.right - 20f * density
    val baseBottomY = pillRect.bottom - 6f * density
    for (b in 0 until 4) {
      val left = startBarX + b * (3.4f * density)
      val barH = (3.5f + b * 2.3f) * density
      canvas.drawRoundRect(
        left,
        baseBottomY - barH,
        left + 2.1f * density,
        baseBottomY,
        1f * density,
        1f * density,
        barPaint,
      )
    }
  }
}
