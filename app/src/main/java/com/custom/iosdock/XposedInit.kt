package com.custom.iosdock

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class XposedInit : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.launcher3") return

        val hotseatClass = XposedHelpers.findClass(
            "com.android.launcher3.Hotseat",
            lpparam.classLoader
        )

        XposedHelpers.findAndHookMethod(
            hotseatClass,
            "onFinishInflate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    applyIosDockStyle(param.thisObject as ViewGroup)
                }
            }
        )

        XposedHelpers.findAndHookMethod(
            hotseatClass,
            "setInsets",
            Rect::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    applyMargins(param.thisObject as ViewGroup)
                }
            }
        )
    }

    private fun applyIosDockStyle(view: ViewGroup) {
        val isDark = (view.context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(view, 26f)
            setColor(
                if (isDark) Color.parseColor("#66252528")
                else Color.parseColor("#66F2F2F7")
            )
            setStroke(
                dpToPx(view, 0.5f).toInt(),
                if (isDark) Color.parseColor("#26FFFFFF")
                else Color.parseColor("#33FFFFFF")
            )
        }

        view.background = bgDrawable
        view.clipToOutline = true
        applyMargins(view)
    }

    private fun applyMargins(view: View) {
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val sideMargin = dpToPx(view, 14f).toInt()
        val bottomMargin = dpToPx(view, 12f).toInt()

        if (lp.leftMargin != sideMargin || lp.rightMargin != sideMargin || lp.bottomMargin != bottomMargin) {
            lp.leftMargin = sideMargin
            lp.rightMargin = sideMargin
            lp.bottomMargin = bottomMargin
            view.layoutParams = lp
        }
    }

    private fun dpToPx(view: View, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            view.resources.displayMetrics
        )
    }
}

