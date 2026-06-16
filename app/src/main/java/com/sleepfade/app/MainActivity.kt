package com.sleepfade.app

import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import com.google.android.material.color.DynamicColors
import android.Manifest

class MainActivity : AppCompatActivity() {

    private lateinit var btn5m: Button
    private lateinit var btn10m: Button
    private lateinit var btn15m: Button
    private lateinit var btn20m: Button
    private lateinit var btn30m: Button
    private lateinit var btn45m: Button
    private lateinit var btn60m: Button
    private lateinit var durationSlider: SeekBar
    private lateinit var durationLabel: TextView
    private lateinit var curveGroup: RadioGroup
    private lateinit var btnStartStop: Button
    private lateinit var statusVolume: TextView
    private lateinit var statusTime: TextView
    private lateinit var statusText: TextView
    private lateinit var adminStatus: TextView
    private lateinit var adminExplanation: TextView
    private lateinit var btnEnableAdmin: Button
    private lateinit var histogram: VolumeHistogramView

    private var isRunning = false
    private var hasAttemptedAdmin = false

    private val stateObserver = Observer<FadeState> { state ->
        updateStatus(state)
        histogram.setState(state)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initViews()
        setupListeners()
        FadeService.state.observe(this, stateObserver)
    }

    override fun onResume() {
        super.onResume()
        val wasNotAdmin = !isAdminActive()
        updateAdminStatus()
        if (hasAttemptedAdmin && wasNotAdmin && !isAdminActive()) {
            Toast.makeText(this, "Admin not enabled. If SleepFade didn't appear: Settings → Security → Other security → Device admin apps", Toast.LENGTH_LONG).show()
        }
        hasAttemptedAdmin = false
    }

    private fun initViews() {
        btn5m = findViewById(R.id.btn_5m)
        btn10m = findViewById(R.id.btn_10m)
        btn15m = findViewById(R.id.btn_15m)
        btn20m = findViewById(R.id.btn_20m)
        btn30m = findViewById(R.id.btn_30m)
        btn45m = findViewById(R.id.btn_45m)
        btn60m = findViewById(R.id.btn_60m)
        durationSlider = findViewById(R.id.duration_slider)
        durationLabel = findViewById(R.id.duration_label)
        curveGroup = findViewById(R.id.curve_group)
        btnStartStop = findViewById(R.id.btn_start_stop)
        statusVolume = findViewById(R.id.status_volume)
        statusTime = findViewById(R.id.status_time)
        statusText = findViewById(R.id.status_text)
        adminStatus = findViewById(R.id.admin_status)
        adminExplanation = findViewById(R.id.admin_explanation)
        btnEnableAdmin = findViewById(R.id.btn_enable_admin)
        histogram = findViewById(R.id.histogram)
        updateDurationLabel()
        updateAdminStatus()
    }

    private fun setupListeners() {
        btn5m.setOnClickListener { setDurationPreset(5) }
        btn10m.setOnClickListener { setDurationPreset(10) }
        btn15m.setOnClickListener { setDurationPreset(15) }
        btn20m.setOnClickListener { setDurationPreset(20) }
        btn30m.setOnClickListener { setDurationPreset(30) }
        btn45m.setOnClickListener { setDurationPreset(45) }
        btn60m.setOnClickListener { setDurationPreset(60) }

        durationSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) updateDurationLabel()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnStartStop.setOnClickListener {
            if (isRunning) stopFade() else startFade()
        }

        btnEnableAdmin.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Enable Device Admin")
                .setMessage(
                    "Screen auto-lock requires Device Admin permission.\n\n" +
                    "1. Tap \"Open Settings\"\n" +
                    "2. Go to: Security → Other security → Device admin apps\n" +
                    "3. Find SleepFade and toggle it ON\n\n" +
                    "Note: On some Samsung devices, SleepFade may not appear in the list.\n" +
                    "The volume fade still works perfectly without this step —\n" +
                    "you'll just need to lock the screen manually."
                )
                .setPositiveButton("Open Settings") { _, _ ->
                    openAdminSettings()
                }
                .setNegativeButton("Not Now", null)
                .show()
        }
    }

    private fun setDurationPreset(minutes: Int) {
        durationSlider.progress = minutes - 1
        updateDurationLabel()
    }

    private fun updateDurationLabel() {
        val minutes = durationSlider.progress + 1
        durationLabel.text = "$minutes minutes"
    }

    private fun getSelectedCurve(): Int {
        return when (curveGroup.checkedRadioButtonId) {
            R.id.curve_linear -> FadeService.CURVE_LINEAR
            R.id.curve_exponential -> FadeService.CURVE_EXPONENTIAL
            R.id.curve_logarithmic -> FadeService.CURVE_LOGARITHMIC
            else -> FadeService.CURVE_LINEAR
        }
    }

    private fun startFade() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATION_PERMISSION
            )
            return
        }
        doStartFade()
    }

    private fun doStartFade() {
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val volPercent = currentVol * 100 / maxVol

        if (volPercent == 0) {
            Toast.makeText(this, "Volume is already at 0%, nothing to fade", Toast.LENGTH_SHORT).show()
            return
        }
        if (volPercent < 30) {
            Toast.makeText(this, "Volume is below 30%, fade may be very brief", Toast.LENGTH_LONG).show()
        }

        val duration = (durationSlider.progress + 1) * 60 * 1000L
        val curve = getSelectedCurve()
        val intent = Intent(this, FadeService::class.java).apply {
            putExtra(FadeService.EXTRA_DURATION, duration)
            putExtra(FadeService.EXTRA_CURVE, curve)
        }
        startForegroundService(intent)
        isRunning = true
        btnStartStop.text = "Stop Fade"
    }

    private fun stopFade() {
        Intent(this, FadeService::class.java).apply {
            action = FadeService.ACTION_STOP
        }.also { startService(it) }
        isRunning = false
        btnStartStop.text = "Start Fade"
    }

    private fun updateStatus(state: FadeState) {
        isRunning = state.isRunning
        btnStartStop.text = if (state.isRunning) "Stop Fade" else "Start Fade"
        statusVolume.text = "Volume: ${state.displayPercent}%"
        statusTime.text = "Elapsed: ${formatDuration(state.elapsed)} / ${formatDuration(state.duration)}"
        statusText.text = when {
            state.isRunning -> "Fading..."
            state.isCompleted -> "Fade complete"
            state.cancelled && state.elapsed > 0L -> "Cancelled (manual volume change)"
            else -> "Ready"
        }
    }

    private fun formatDuration(millis: Long): String {
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }

    private fun updateAdminStatus() {
        val isAdmin = isAdminActive()
        if (isAdmin) {
            adminStatus.text = "Device Admin: Enabled"
            adminStatus.setTextColor(0xFF4CAF50.toInt())
            adminExplanation.visibility = android.view.View.GONE
            btnEnableAdmin.visibility = android.view.View.GONE
        } else {
            adminStatus.text = "Screen Auto-Lock: Not Enabled"
            adminStatus.setTextColor(0xFFF44336.toInt())
            adminExplanation.visibility = android.view.View.VISIBLE
            btnEnableAdmin.visibility = android.view.View.VISIBLE
        }
    }

    private fun isAdminActive(): Boolean {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val cn = ComponentName(this, SleepFadeDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(cn)
    }

    private fun openAdminSettings() {
        hasAttemptedAdmin = true
        try {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            Toast.makeText(this, "Go to: Security → Other security → Device admin apps → SleepFade → toggle ON", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e("SleepFade", "Security settings failed", e)
            try {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(
                        DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                        ComponentName(this@MainActivity, SleepFadeDeviceAdminReceiver::class.java)
                    )
                }
                startActivity(intent)
            } catch (e2: Exception) {
                Log.e("SleepFade", "Admin intent also failed", e2)
                Toast.makeText(this, "Please go: Settings → Security → Device admin → enable SleepFade", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                doStartFade()
            } else {
                Toast.makeText(this, "Notification permission required for fade", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val REQUEST_NOTIFICATION_PERMISSION = 100
    }
}
