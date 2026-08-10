package com.example

import android.os.Bundle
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

class MainActivity : FragmentActivity() {

    private lateinit var database: AppDatabase
    private lateinit var noteRepository: NoteRepository
    private lateinit var chatRepository: ChatRepository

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
        
        try {
            database = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                "secure_notes_db"
            ).fallbackToDestructiveMigration().build()

            noteRepository = NoteRepository(database.noteDao())
            chatRepository = ChatRepository(database.chatDao())
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "DB Init Error", e)
        }

        enableEdgeToEdge()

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
            .setTitle("Unlock Private Chat")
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
    }

    override fun onPause() {
        super.onPause()
        // Stop polling to save battery when app is backgrounded
        viewModel.stopPolling()
    }

    override fun onStop() {
        super.onStop()
        if (!viewModel.isLaunchingExternalActivity) {
            viewModel.lockAppAndHideChat()
            finishAndRemoveTask()
        }
    }
}
