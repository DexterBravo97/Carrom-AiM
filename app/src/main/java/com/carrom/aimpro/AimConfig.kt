package com.carrom.aimpro

import android.content.Context

data class AimConfig(
    var aimEnabled: Boolean = true,
    var showBoardBox: Boolean = true,
    var boardLeft: Float = 0.05f,
    var boardTop: Float = 0.22f,
    var boardRight: Float = 0.95f,
    var boardBottom: Float = 0.78f,
    var strikerX: Float = 0.50f,
    var strikerY: Float = 0.71f,
    var aimAngleDeg: Float = -45f,
    var aimLength: Float = 0.45f,
    var reflections: Int = 2
) {
    fun save(context: Context) {
        context.getSharedPreferences("carrom_aim_cfg", Context.MODE_PRIVATE).edit()
            .putBoolean("aimEnabled", aimEnabled)
            .putBoolean("showBoardBox", showBoardBox)
            .putFloat("boardLeft", boardLeft)
            .putFloat("boardTop", boardTop)
            .putFloat("boardRight", boardRight)
            .putFloat("boardBottom", boardBottom)
            .putFloat("strikerX", strikerX)
            .putFloat("strikerY", strikerY)
            .putFloat("aimAngleDeg", aimAngleDeg)
            .putFloat("aimLength", aimLength)
            .putInt("reflections", reflections)
            .apply()
    }

    companion object {
        fun load(context: Context): AimConfig {
            val p = context.getSharedPreferences("carrom_aim_cfg", Context.MODE_PRIVATE)
            return AimConfig(
                aimEnabled = p.getBoolean("aimEnabled", true),
                showBoardBox = p.getBoolean("showBoardBox", true),
                boardLeft = p.getFloat("boardLeft", 0.05f),
                boardTop = p.getFloat("boardTop", 0.22f),
                boardRight = p.getFloat("boardRight", 0.95f),
                boardBottom = p.getFloat("boardBottom", 0.78f),
                strikerX = p.getFloat("strikerX", 0.50f),
                strikerY = p.getFloat("strikerY", 0.71f),
                aimAngleDeg = p.getFloat("aimAngleDeg", -45f),
                aimLength = p.getFloat("aimLength", 0.45f),
                reflections = p.getInt("reflections", 2)
            )
        }
    }
}
