package com.custom.iosdock

import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class XposedInit : IXposedHookLoadPackage {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val dockRect = RectF()

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.launcher3" &&
            lpparam.packageName != "org.lineageos.trebuchet"
        ) return

        XposedBridge.log("iOSDock: loaded in ${lpparam.packageName}")

        val cellLayoutClass = XposedHelpers.findClass(
            "com.android.launcher3.CellLayout",
            lpparam.classLoader
        )

        XposedHelpers.findAndHookMethod(
            cellLayoutClass,
            "dispatchDraw",
            Canvas::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val viewGroup = param.thisObject as? ViewGroup ?: return
                    if (viewGroup.javaClass.name != "com.android.launcher3.Hotseat") return
                    if (viewGroup.childCount == 0) return

                    val canvas = param.args[0] as? Canvas ?: return
                    val iconsContainer = viewGroup.getChildAt(0)
                    if (iconsContainer.width <= 0 || iconsContainer.height <= 0) return

                    val isDark = (viewGroup.context.resources.configuration.uiMode and
                            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

                    fillPaint.color = if (isDark) {
                        Color.parseColor("#66252528")
                    } else {
                        Color.parseColor("#66F2F2F7")
                    }

                    strokePaint.strokeWidth = dpToPx(viewGroup, 0.75f)
                    strokePaint.color = if (isDark) {
                        Color.parseColor("#2EFFFFFF")
                    } else {
                        Color.parseColor("#40FFFFFF")
                    }

                    val padH = dpToPx(viewGroup, 8f)
                    val padV = dpToPx(viewGroup, 6f)
                    val sideMargin = dpToPx(viewGroup, 12f)
                    val radius = dpToPx(viewGroup, 26f)

                    val left = maxOf(sideMargin, iconsContainer.left - padH)
                    val right = minOf(viewGroup.width - sideMargin, iconsContainer.right + padH)
                    val top = maxOf(0f, iconsContainer.top - padV)
                    val bottom = minOf(viewGroup.height.toFloat(), iconsContainer.bottom + padV)

                    if (right <= left || bottom <= top) return

                    dockRect.set(left, top, right, bottom)
                    canvas.drawRoundRect(dockRect, radius, radius, fillPaint)
                    canvas.drawRoundRect(dockRect, radius, radius, strokePaint)
                }
            }
        )
    }

    private fun dpToPx(view: View, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            view.resources.displayMetrics
        )
    }
}
