package com.example

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.room.Room
import com.example.data.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.NotesApp
import com.example.ui.NotesViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity(), SensorEventListener {

    private lateinit var database: AppDatabase
    private lateinit var noteRepository: NoteRepository
    private lateinit var chatRepository: ChatRepository
    private lateinit var sensorManager: SensorManager
    private var gravitySensor: Sensor? = null
    
    private var tiltStage = 0 // 0: Normal, 1: Tilted Left, 2: Tilted Right
    private var lastStageTime = 0L

    private val viewModel: NotesViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NotesViewModel(
                    application = application,
                    noteRepository = noteRepository,
                    chatRepository = chatRepository
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        
        try {
            database = AppDatabase.getInstance(applicationContext)

            noteRepository = NoteRepository(database.noteDao())
            chatRepository = ChatRepository(database.chatDao())
            
            sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
            gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "DB Init Error", e)
        }

        enableEdgeToEdge()
        checkAndRequestNotificationPermission()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentScreen.collectLatest { screen ->
                    if (screen is NotesViewModel.Screen.ChatPinEntry && viewModel.fingerprintEnabled.value) {
                        showBiometricPrompt()
                    }
                }
            }
        }

        setContent {
            MyApplicationTheme {
                NotesApp(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    viewModel.onPinVerifiedOrSet()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Chat")
            .setSubtitle("Use biometric to access")
            .setNegativeButtonText("Use PIN")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    override fun onResume() {
        super.onResume()
        viewModel.isLaunchingExternalActivity = false
        if (viewModel.isChatRegistered()) {
            viewModel.startPolling()
        }
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        // Stop polling to save battery when app is backgrounded
        viewModel.stopPolling()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GRAVITY) {
            // Feature must be enabled in settings
            if (!viewModel.tiltUnlockEnabled.value) return

            val x = event.values[0] // Positive X is tilt left, Negative X is tilt right
            val now = System.currentTimeMillis()

            // Reset if timeout (too slow gesture)
            if (now - lastStageTime > 1500 && tiltStage != 0) {
                tiltStage = 0
            }

            when (tiltStage) {
                0 -> {
                    if (x > 7.0f) { // Tilted significantly to the left
                        // Only trigger unlock from the main notes list
                        if (viewModel.currentScreen.value is NotesViewModel.Screen.NotesList) {
                            tiltStage = 1
                            lastStageTime = now
                        }
                    } else if (x < -7.0f) { // Tilted significantly to the right
                        tiltStage = 2
                        lastStageTime = now
                    }
                }
                1 -> { // Returning from Left Tilt
                    if (x < 2.0f) { 
                        tiltStage = 0
                        lastStageTime = 0L
                        viewModel.navigateToChat()
                    }
                }
                2 -> { // Returning from Right Tilt
                    if (x > -2.0f) {
                        tiltStage = 0
                        lastStageTime = 0L
                        // Completely kill the app for security
                        finishAndRemoveTask()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onStop() {
        super.onStop()
        if (!viewModel.isLaunchingExternalActivity) {
            // Lock and kill the app completely for security
            viewModel.lockAppAndHideChat()
            finishAndRemoveTask()
        }
    }
}
