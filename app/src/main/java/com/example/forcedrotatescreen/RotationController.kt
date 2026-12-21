package com.example.forcedrotatescreen

import android.content.Context
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.Surface
import androidx.annotation.StringRes

/**
 * 시스템 설정값(accelerometer_rotation, user_rotation)을 직접 바꿔서
 * 센서와 관계없이 화면 방향을 정한다. WRITE_SETTINGS 권한이 필요하다.
 */
object RotationController {

    enum class Mode(@StringRes val labelRes: Int) {
        AUTO(R.string.mode_auto),
        PORTRAIT(R.string.mode_portrait),
        LANDSCAPE(R.string.mode_landscape),
        REVERSE_LANDSCAPE(R.string.mode_reverse_landscape),
    }

    private const val PREFS = "rotation"
    private const val KEY_RESTORE_AUTO = "restore_auto"

    fun canWrite(context: Context): Boolean = Settings.System.canWrite(context)

    /** 지금 설정된 회전 모드 */
    fun currentMode(context: Context): Mode {
        val cr = context.contentResolver
        if (Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0) == 1) {
            return Mode.AUTO
        }
        val r = Settings.System.getInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_0)
        val rot = Rotations.of(context)
        return when (r) {
            rot.landscape -> Mode.LANDSCAPE
            rot.reverseLandscape -> Mode.REVERSE_LANDSCAPE
            else -> Mode.PORTRAIT
        }
    }

    /**
     * 타일을 누를 때마다 세로와 가로를 오간다.
     * 세로(또는 자동) → 가로 → 세로(처음에 자동이었으면 자동으로 복귀)
     */
    fun next(context: Context): Mode {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rot = Rotations.of(context)
        return when (currentMode(context)) {
            Mode.AUTO -> {
                prefs.edit().putBoolean(KEY_RESTORE_AUTO, true).apply()
                setFixed(context, rot.landscape)
                Mode.LANDSCAPE
            }
            Mode.PORTRAIT -> {
                prefs.edit().putBoolean(KEY_RESTORE_AUTO, false).apply()
                setFixed(context, rot.landscape)
                Mode.LANDSCAPE
            }
            // 반대 가로는 시스템 수동 회전 버튼 등으로 들어온 경우에만 생긴다. 가로로 취급한다.
            Mode.LANDSCAPE, Mode.REVERSE_LANDSCAPE -> {
                setFixed(context, rot.portrait)
                if (prefs.getBoolean(KEY_RESTORE_AUTO, false)) {
                    prefs.edit().putBoolean(KEY_RESTORE_AUTO, false).apply()
                    Settings.System.putInt(
                        context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1
                    )
                    Mode.AUTO
                } else {
                    Mode.PORTRAIT
                }
            }
        }
    }

    private fun setFixed(context: Context, rotation: Int) {
        val cr = context.contentResolver
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        Settings.System.putInt(cr, Settings.System.USER_ROTATION, rotation)
    }

    /**
     * 화면의 기본 방향(회전 0)이 세로인지 가로인지에 따라
     * 세로/가로에 해당하는 회전값을 정한다. (폴드 안쪽 화면 대비)
     */
    private data class Rotations(val portrait: Int, val landscape: Int, val reverseLandscape: Int) {
        companion object {
            fun of(context: Context): Rotations =
                if (isNaturalLandscape(context)) {
                    Rotations(Surface.ROTATION_270, Surface.ROTATION_0, Surface.ROTATION_180)
                } else {
                    Rotations(Surface.ROTATION_0, Surface.ROTATION_90, Surface.ROTATION_270)
                }

            @Suppress("DEPRECATION")
            private fun isNaturalLandscape(context: Context): Boolean {
                val dm = context.getSystemService(DisplayManager::class.java)
                val display = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return false
                val size = Point().also { display.getRealSize(it) }
                val wide = size.x > size.y
                val upright = display.rotation == Surface.ROTATION_0 ||
                        display.rotation == Surface.ROTATION_180
                return if (upright) wide else !wide
            }
        }
    }
}
