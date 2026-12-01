package com.carrom.aimpro

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val reqOverlayCode = 1001
    private val targetPackage = "com.miniclip.carrom"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#10131C"))
            setPadding(48, 48, 48, 48)
        }

        val heading = TextView(this).apply {
            text = "Carrom AiM Pro"
            textSize = 24f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }

        val info = TextView(this).apply {
            text = "Overlay HUD + Carrom Launcher"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 36)
        }

        val btnLaunchCarrom = Button(this).apply {
            text = "Launch Carrom + Overlay"
            setOnClickListener {
                ensureOverlayPermission {
                    startOverlayNow()
                    launchTargetApp()
                }
            }
        }

        val btnStartOverlay = Button(this).apply {
            text = "Start Overlay Only"
            setOnClickListener {
                ensureOverlayPermission {
                    startOverlayNow()
                }
            }
        }

        val btnStopOverlay = Button(this).apply {
            text = "Stop Overlay"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
                Toast.makeText(this@MainActivity, "Overlay Stopped", Toast.LENGTH_SHORT).show()
            }
        }

        root.addView(heading)
        root.addView(info)
        root.addView(btnLaunchCarrom)
        root.addView(btnStartOverlay)
        root.addView(btnStopOverlay)
        setContentView(root)
    }

    private fun launchTargetApp() {
        try {
            val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
            if (launchIntent == null) {
                Toast.makeText(
                    this,
                    "$targetPackage phone එකේ install කරලා නැහැ",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Launch Error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun ensureOverlayPermission(onGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Display over other apps permission allow කරන්න", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, reqOverlayCode)
        } else {
            onGranted()
        }
    }

    private fun startOverlayNow() {
        val intent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Toast.makeText(this, "Overlay Started", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqOverlayCode) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
                startOverlayNow()
            } else {
                Toast.makeText(this, "Overlay permission ලැබුණේ නැහැ", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
