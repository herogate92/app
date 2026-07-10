package com.example.antiflicker

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var btnToggle: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        btnToggle = findViewById(R.id.btnToggle)

        btnToggle.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                if (FlickerFixService.isRunning) {
                    stopFlickerService()
                } else {
                    startFlickerService()
                }
            } else {
                requestOverlayPermission()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    private fun updateUI() {
        if (FlickerFixService.isRunning) {
            tvStatus.text = getString(R.string.status_running)
            btnToggle.text = getString(R.string.stop_service)
        } else {
            tvStatus.text = getString(R.string.status_not_running)
            btnToggle.text = getString(R.string.start_service)
        }
    }

    private fun startFlickerService() {
        FlickerFixService.isRunning = true
        val intent = Intent(this, FlickerFixService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        updateUI()
    }

    private fun stopFlickerService() {
        FlickerFixService.isRunning = false
        val intent = Intent(this, FlickerFixService::class.java)
        stopService(intent)
        updateUI()
    }

    private fun requestOverlayPermission() {
        AlertDialog.Builder(this)
            .setTitle(R.string.permission_required_title)
            .setMessage(R.string.permission_required_message)
            .setPositiveButton("이동") { _, _ ->
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
