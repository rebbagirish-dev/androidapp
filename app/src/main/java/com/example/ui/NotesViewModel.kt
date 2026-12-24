package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.media.MediaRecorder
import android.media.MediaPlayer
import com.example.BuildConfig
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.FileProvider
import com.example.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class NotesViewModel(
    application: Application,
    private val noteRepository: NoteRepository,
    private val chatRepository: ChatRepository
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)

    companion object {
        private var backgroundPollingJob: Job? = null
        private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val hasNewMessages = MutableStateFlow(false)
        val isSyncing = MutableStateFlow(false)
        val notificationsEnabled = MutableStateFlow(true)
        val notificationSoundEnabled = MutableStateFlow(true)
        val notificationVibrateEnabled = MutableStateFlow(true)

        fun triggerNotification(context: Context) {
            val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean("notifications_enabled", true)
            if (!isEnabled) return

            hasNewMessages.value = true
            showSystemNotification(context)

            val soundEnabled = prefs.getBoolean("notification_sound_enabled", true)
            if (soundEnabled) {
                try {
                    val mp = android.media.MediaPlayer.create(context, com.example.R.raw.facebook_pop)
                    mp?.setOnCompletionListener { it.release() }
                    mp?.start()
                } catch (e: Exception) {
                    try {
                        val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                        android.media.RingtoneManager.getRingtone(context, uri).play()
                    } catch (e2: Exception) {}
                }
            }

            val vibrateEnabled = prefs.getBoolean("notification_vibrate_enabled", true)
            if (vibrateEnabled) {
                try {
                    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        vibrator?.vibrate(android.os.VibrationEffect.createOneShot(100, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION") vibrator?.vibrate(100)
                    }
                } catch (e: Exception) {}
            }
        }

        private fun showSystemNotification(context: Context) {
            val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("notifications_enabled", true)) return

            try {
                val builder = androidx.core.app.NotificationCompat.Builder(context, "chat_notifications")
                    .setSmallIcon(com.example.R.drawable.ic_launcher_foreground)
                    .setContentTitle("")
                    .setContentText("")
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(null)
                    .setAutoCancel(true)
                    .setNumber(1)
                    .setBadgeIconType(androidx.core.app.NotificationCompat.BADGE_ICON_SMALL)
                    .setSilent(true)

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                notificationManager.notify(1001, builder.build())
            } catch (e: Exception) {}
            try {
                com.example.widget.ChatStatusWidgetProvider.updateAllWidgets(context, true)
            } catch (e: Exception) {}
        }

        fun clearUnreadCount(context: Context) { 
            hasNewMessages.value = false 
            try {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                notificationManager.cancel(1001) // Clears the stealth system notification
            } catch (e: Exception) {}
            try {
                com.example.widget.ChatStatusWidgetProvider.updateAllWidgets(context, false)
            } catch (e: Exception) {}
        }
    }

    // Notes state
    val notes: StateFlow<List<Note>> = noteRepository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat state
    val chatMessages: StateFlow<List<ChatMessage>> = chatRepository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var currentScreen = MutableStateFlow<Screen>(Screen.NotesList)
        private set
    var activeNoteId = MutableStateFlow<Int?>(null)
        private set
    var selectedAttachmentPath = MutableStateFlow<String?>(null)
        private set
    var isSendingChat = MutableStateFlow(false)
        private set
    var replyingToMessage = MutableStateFlow<ChatMessage?>(null)
        private set
    var editingMessage = MutableStateFlow<ChatMessage?>(null)
        private set
    var chatSearchQuery = MutableStateFlow("")
        private set
    var isRecording = MutableStateFlow(false)
        private set
    var isReviewingAudio = MutableStateFlow(false)
        private set
    var recordingDuration = MutableStateFlow(0L)
        private set
    
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingTimerJob: Job? = null

    val activeRoomId = MutableStateFlow(getChatRoomId())
    val savedVaults = MutableStateFlow<List<com.example.data.SavedVault>>(emptyList())

    val filteredChatMessages: StateFlow<List<ChatMessage>> = combine(chatMessages, activeRoomId) { msgs, rId ->
        msgs.filter { it.roomId == rId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMediaMessages: StateFlow<List<ChatMessage>> = chatMessages
        .map { msgs -> msgs.filter { !it.isDeleted && (it.imagePath != null || it.audioPath != null) }.reversed() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatSearchIndices: StateFlow<List<Int>> = combine(chatMessages, chatSearchQuery) { msgs, query ->
        if (query.isBlank()) emptyList()
        else msgs.indices.filter { msgs[it].messageText.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var currentSearchIndex = MutableStateFlow(-1)
        private set

    fun navigateSearch(forward: Boolean) {
        val indices = chatSearchIndices.value
        if (indices.isEmpty()) return
        
        val next = if (forward) {
            (currentSearchIndex.value + 1) % indices.size
        } else {
            if (currentSearchIndex.value <= 0) indices.size - 1 else currentSearchIndex.value - 1
        }
        currentSearchIndex.value = next
    }

    var isLaunchingExternalActivity = false
    val chatError = MutableStateFlow<String?>(null)

    data class UserPresence(val userId: String, val isOnline: Boolean, val lastSeenAt: Long? = null, val isTyping: Boolean = false)
    var otherUserPresenceData = MutableStateFlow<UserPresence?>(null)
        private set

    var isLocalTyping = MutableStateFlow(false)
    val fingerprintEnabled = MutableStateFlow(prefs.getBoolean("fingerprint_enabled", false))
    val notificationsEnabled get() = NotesViewModel.notificationsEnabled
    val notificationSoundEnabled get() = NotesViewModel.notificationSoundEnabled
    val notificationVibrateEnabled get() = NotesViewModel.notificationVibrateEnabled
    val hasNewMessages get() = NotesViewModel.hasNewMessages
    val isSyncing get() = NotesViewModel.isSyncing
    val orclPrice = MutableStateFlow<String?>(prefs.getString("last_orcl_price", null))
    val isRetryingMessages = MutableStateFlow(false)
    val chatFontSize = MutableStateFlow(prefs.getFloat("chat_font_size", 14f))
    val chatIsBold = MutableStateFlow(prefs.getBoolean("chat_is_bold", false))
    val chatIsItalic = MutableStateFlow(prefs.getBoolean("chat_is_italic", false))
    val bulbLongPressSeconds = MutableStateFlow(prefs.getInt("bulb_long_press_seconds", 3))
    val stockUpdateIntervalMinutes = MutableStateFlow(prefs.getInt("stock_update_interval_minutes", 2))
    val chatInputDraft = MutableStateFlow(prefs.getString("chat_input_draft", "") ?: "")
    val otherUserBubbleColor = MutableStateFlow(prefs.getLong("other_user_bubble_color", 0xFF333333L))
    val chatWallpaper = MutableStateFlow(prefs.getInt("chat_wallpaper", 0)) // 0: Default, 1-3: Others
    val otherUserAlias = MutableStateFlow(prefs.getString("other_user_alias", "") ?: "")
    val isDecoyMode = MutableStateFlow(false)
    val tiltUnlockEnabled = MutableStateFlow(prefs.getBoolean("tilt_unlock_enabled", false))
    val appThemeMode = MutableStateFlow(prefs.getInt("app_theme_mode", 0)) // 0: System, 1: Dark Glass, 2: Light Glass

    fun updateAppThemeMode(mode: Int) {
        appThemeMode.value = mode
        prefs.edit().putInt("app_theme_mode", mode).apply()
    }
    val dailyLoveMessage = MutableStateFlow(prefs.getString("daily_love_message", "") ?: "")
    val isGeneratingLoveMessage = MutableStateFlow(false)

    fun generateDailyLoveMessage(context: Context, isTelugu: Boolean = true) {
        if (isGeneratingLoveMessage.value) return
        isGeneratingLoveMessage.value = true
        viewModelScope.launch {
            try {
                val msg = com.example.data.LoveMessageGenerator.generateMessage(context, isTelugu)
                dailyLoveMessage.value = msg
            } catch (e: Exception) {
            } finally {
                isGeneratingLoveMessage.value = false
            }
        }
    }
    val wordDictionary = MutableStateFlow<Map<String, Int>>(emptyMap())
    val wordPairDictionary = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
    private var lastRobustSyncTime = 0L

    private var draftSaveJob: Job? = null
    fun updateChatInputDraft(text: String) {
        chatInputDraft.value = text
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(1000L)
            withContext(Dispatchers.IO) { prefs.edit().putString("chat_input_draft", text).apply() }
        }
    }

    fun updateChatFontSize(size: Float) {
        chatFontSize.value = size
        prefs.edit().putFloat("chat_font_size", size).apply()
    }

    fun toggleChatBold() {
        val n = !chatIsBold.value
        chatIsBold.value = n
        prefs.edit().putBoolean("chat_is_bold", n).apply()
    }

    fun toggleChatItalic() {
        val n = !chatIsItalic.value
        chatIsItalic.value = n
        prefs.edit().putBoolean("chat_is_italic", n).apply()
    }

    fun updateBulbLongPressSeconds(s: Int) {
        bulbLongPressSeconds.value = s
        prefs.edit().putInt("bulb_long_press_seconds", s).apply()
    }

    fun updateStockUpdateIntervalMinutes(m: Int) {
        stockUpdateIntervalMinutes.value = m
        prefs.edit().putInt("stock_update_interval_minutes", m).apply()
    }

    fun updateOtherUserBubbleColor(color: Long) {
        otherUserBubbleColor.value = color
        prefs.edit().putLong("other_user_bubble_color", color).apply()
    }

    fun updateChatWallpaper(index: Int) {
        chatWallpaper.value = index
        prefs.edit().putInt("chat_wallpaper", index).apply()
    }

    fun updateOtherUserAlias(alias: String) {
        otherUserAlias.value = alias
        prefs.edit().putString("other_user_alias", alias).apply()
    }

    fun toggleTiltUnlock() {
        val n = !tiltUnlockEnabled.value
        tiltUnlockEnabled.value = n
        prefs.edit().putBoolean("tilt_unlock_enabled", n).apply()
    }

    fun updateChatSearchQuery(query: String) {
        chatSearchQuery.value = query
        currentSearchIndex.value = if (query.isEmpty()) -1 else 0
    }

    fun startRecording() {
        if (isRecording.value) return // Prevent multiple recordings
        
        val context = getApplication<Application>().applicationContext
        val audioDir = File(context.filesDir, "chat_audio")
        if (!audioDir.exists()) audioDir.mkdirs()
        
        val file = File(audioDir, "rec_${System.currentTimeMillis()}.m4a")
        recordingFile = file

        try {
            mediaRecorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION") MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            isRecording.value = true
            startRecordingTimer()
            Log.d("AudioDebug", "Recording started successfully")
        } catch (e: Exception) {
            Log.e("NotesViewModel", "Recording failed to start", e)
            isRecording.value = false
            recordingFile = null
        }
    }

    private fun startRecordingTimer() {
        recordingTimerJob?.cancel()
        recordingDuration.value = 0L
        recordingTimerJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            while (isRecording.value) {
                recordingDuration.value = System.currentTimeMillis() - start
                delay(100)
            }
        }
    }

    fun stopRecording() {
        if (!isRecording.value) return
        
        isRecording.value = false
        recordingTimerJob?.cancel()

        val duration = recordingDuration.value
        Log.d("AudioDebug", "Stopping recording. Duration: $duration ms")

        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            Log.e("AudioDebug", "MediaRecorder stop failed", e)
        } finally {
            mediaRecorder?.release()
            mediaRecorder = null
        }

        if (recordingFile != null && recordingFile!!.exists() && duration > 500) {
            isReviewingAudio.value = true
        } else {
            Log.d("AudioDebug", "Recording discarded: duration too short or file missing")
            recordingFile?.delete()
            recordingFile = null
            recordingDuration.value = 0L
        }
    }

    fun sendRecordedAudio() {
        if (recordingFile != null && recordingFile!!.exists()) {
            sendAudioMessage(recordingFile!!.absolutePath)
        }
        resetAudioState()
    }

    fun discardRecording() {
        recordingFile?.delete()
        resetAudioState()
    }

    private fun resetAudioState() {
        isReviewingAudio.value = false
        isRecording.value = false
        recordingFile = null
        recordingDuration.value = 0L
    }

    private fun sendAudioMessage(path: String) {
        val username = getChatUsername()
        val roomId = getChatRoomId()
        val msgId = UUID.randomUUID().toString()
        val localMsg = ChatMessage(
            firestoreDocumentName = msgId,
            roomId = roomId,
            messageText = "[Voice Message]",
            audioPath = path,
            isFromUser = true,
            sender = username,
            timestamp = System.currentTimeMillis(),
            status = MessageStatus.SENT
        )
        viewModelScope.launch {
            chatRepository.insertMessage(localMsg)
            
            backgroundScope.launch {
                val audioB64 = encodeFileToBase64(path)
                SocketService.sendAudioMessage(roomId, localMsg, audioB64) { success, _ ->
                    if (!success) {
                        viewModelScope.launch {
                            chatRepository.insertMessage(localMsg.copy(status = MessageStatus.FAILED))
                        }
                    }
                }
            }
        }
    }

    fun addReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            val currentReactions = JSONObject(message.reactions ?: "{}")
            val username = getChatUsername()
            currentReactions.put(username, emoji)
            val updated = message.copy(reactions = currentReactions.toString())
            chatRepository.insertMessage(updated)
            
            val roomId = getChatRoomId()
            backgroundScope.launch {
                SocketService.emitReaction(roomId, message.firestoreDocumentName, username, emoji)
            }
        }
    }

    private fun saveAudioBase64ToCache(base64: String, id: String): String? {
        return try {
            val context = getApplication<Application>().applicationContext
            val file = File(context.filesDir, "chat_audio/rec_$id.m4a")
            if (file.exists()) return file.absolutePath
            val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (e: Exception) { null }
    }

    private fun encodeFileToBase64(path: String): String? {
        return try {
            val file = File(path)
            val bytes = file.readBytes()
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        } catch (e: Exception) { null }
    }

    fun getCameraImageUri(): Uri {
        val context = getApplication<Application>().applicationContext
        val directory = File(context.cacheDir, "camera_images")
        if (!directory.exists()) directory.mkdirs()
        val file = File(directory, "camera_capture_${System.currentTimeMillis()}.jpg")
        try { file.createNewFile() } catch (e: Exception) { Log.e("NotesViewModel", "File creation failed", e) }
        return FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
    }

    fun startEditingMessage(message: ChatMessage) {
        editingMessage.value = message
    }

    fun cancelEditing() {
        editingMessage.value = null
    }

    fun updateChatMessage(message: ChatMessage, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        if (trimmed == message.messageText) {
            editingMessage.value = null
            return
        }

        viewModelScope.launch {
            val updated = message.copy(messageText = trimmed, isEdited = true)
            chatRepository.insertMessage(updated)
            editingMessage.value = null
            
            val roomId = getChatRoomId()
            backgroundScope.launch {
                SocketService.emitMessageEdit(roomId, updated)
            }
        }
    }

    fun toggleFingerprint() {
        val n = !fingerprintEnabled.value
        fingerprintEnabled.value = n
        prefs.edit().putBoolean("fingerprint_enabled", n).apply()
    }

    fun toggleNotifications() {
        val n = !NotesViewModel.notificationsEnabled.value
        NotesViewModel.notificationsEnabled.value = n
        prefs.edit().putBoolean("notifications_enabled", n).apply()
    }

    fun toggleNotificationSound() {
        val n = !NotesViewModel.notificationSoundEnabled.value
        NotesViewModel.notificationSoundEnabled.value = n
        prefs.edit().putBoolean("notification_sound_enabled", n).apply()
    }

    fun toggleNotificationVibrate() {
        val n = !NotesViewModel.notificationVibrateEnabled.value
        NotesViewModel.notificationVibrateEnabled.value = n
        prefs.edit().putBoolean("notification_vibrate_enabled", n).apply()
    }

    sealed class Screen {
        object NotesList : Screen()
        object NoteEdit : Screen()
        object ChatPinSetup : Screen()
        object ChatPinEntry : Screen()
        object ChatRegistration : Screen()
        object ChatView : Screen()
        object ChatMediaGallery : Screen()
        object Settings : Screen()
    }

    init {
        try {
            if (prefs.getBoolean("bg_has_new_messages", false)) {
                hasNewMessages.value = true
                prefs.edit().putBoolean("bg_has_new_messages", false).apply()
            }
            NotesViewModel.notificationsEnabled.value = prefs.getBoolean("notifications_enabled", true)
            NotesViewModel.notificationSoundEnabled.value = prefs.getBoolean("notification_sound_enabled", false)
            NotesViewModel.notificationVibrateEnabled.value = prefs.getBoolean("notification_vibrate_enabled", true)
            val chatImagesDir = File(application.filesDir, "chat_images")
            if (!chatImagesDir.exists()) chatImagesDir.mkdirs()
            performRobustSync()
            
            // Build word dictionary and pairs from history
            viewModelScope.launch(Dispatchers.Default) {
                chatMessages.collect { messages ->
                    val freqMap = mutableMapOf<String, Int>()
                    val pairMap = mutableMapOf<String, MutableMap<String, Int>>()
                    
                    messages.forEach { msg ->
                        if (!msg.isDeleted) {
                            val words = msg.messageText.split(Regex("\\s+"))
                                .map { it.lowercase().filter { c -> c.isLetterOrDigit() } }
                                .filter { it.length > 1 }
                                
                            words.forEachIndexed { index, word ->
                                freqMap[word] = (freqMap[word] ?: 0) + 1
                                
                                if (index < words.size - 1) {
                                    val nextWord = words[index + 1]
                                    val followers = pairMap.getOrPut(word) { mutableMapOf() }
                                    followers[nextWord] = (followers[nextWord] ?: 0) + 1
                                }
                            }
                        }
                    }
                    wordDictionary.value = freqMap
                    wordPairDictionary.value = pairMap
                }
            }
        } catch (e: Exception) {}
    }

    fun isPinSet(): Boolean = prefs.contains("chat_pin")
    fun isDecoyPinSet(): Boolean = prefs.contains("decoy_pin")

    fun savePin(pin: String): Boolean {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            prefs.edit().putString("chat_pin", pin).apply()
            return true
        }
        return false
    }

    fun saveDecoyPin(pin: String): Boolean {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            prefs.edit().putString("decoy_pin", pin).apply()
            return true
        }
        return false
    }

    fun verifyPin(pin: String): Boolean {
        val realPin = prefs.getString("chat_pin", "")
        val decoyPin = prefs.getString("decoy_pin", "")
        
        return when (pin) {
            realPin -> {
                isDecoyMode.value = false
                onPinVerifiedOrSet()
                true
            }
            decoyPin -> {
                if (!decoyPin.isNullOrBlank()) {
                    isDecoyMode.value = true
                    onPinVerifiedOrSet()
                    true
                } else false
            }
            else -> false
        }
    }

    fun onPinVerifiedOrSet() {
        NotesViewModel.clearUnreadCount(getApplication())
        if (isChatRegistered()) {
            startPolling()
            startPresenceHeartbeat()
            currentScreen.value = Screen.ChatView
        } else {
            currentScreen.value = Screen.ChatRegistration
        }
    }

    private var heartbeatJob: Job? = null
    private fun startPresenceHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (true) {
                if (currentScreen.value is Screen.ChatView) {
                    RailwayService.updateUserPresence(getChatRoomId(), getChatUsername(), "online", isLocalTyping.value)
                }
                delay(10000)
            }
        }
    }

    private var typingDebounceJob: Job? = null
    fun setLocalTyping(typing: Boolean) {
        if (isLocalTyping.value != typing) {
            isLocalTyping.value = typing
            typingDebounceJob?.cancel()
            typingDebounceJob = viewModelScope.launch {
                SocketService.emitTyping(getChatRoomId(), getChatUsername(), typing)
            }
        }
    }

    fun isChatRegistered(): Boolean = !prefs.getString("chat_username", "").isNullOrBlank()
    fun getChatUsername(): String = prefs.getString("chat_username", "") ?: ""
    fun getChatRoomId(): String = prefs.getString("chat_room_id", "GAR") ?: "GAR"
    fun getChatProjectId(): String = prefs.getString("chat_project_id", FirestoreService.DEFAULT_PROJECT_ID) ?: FirestoreService.DEFAULT_PROJECT_ID
    fun getChatApiKey(): String = prefs.getString("chat_api_key", "") ?: ""

    init {
        loadSavedVaults()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                com.example.data.AppDatabase.getInstance(getApplication()).chatDao().migrateLegacyBlankRoomIds("GAR")
            } catch (e: Exception) {}
        }
    }

    private fun loadSavedVaults() {
        val json = prefs.getString("saved_vaults_json", "") ?: ""
        var list = com.example.data.SavedVault.parseList(json).toMutableList()
        val currentRoom = getChatRoomId()
        val currentUsername = getChatUsername()
        if (currentRoom.isNotBlank() && currentUsername.isNotBlank()) {
            if (list.none { it.roomId == currentRoom }) {
                list.add(0, com.example.data.SavedVault(currentRoom, currentUsername, currentRoom))
                prefs.edit().putString("saved_vaults_json", com.example.data.SavedVault.toJson(list)).apply()
            }
        }
        savedVaults.value = list
        activeRoomId.value = currentRoom
    }

    fun saveVault(roomId: String, alias: String, roomName: String = roomId) {
        val list = savedVaults.value.toMutableList()
        list.removeAll { it.roomId == roomId.trim() }
        val newVault = com.example.data.SavedVault(roomId.trim(), alias.trim(), roomName.trim().ifBlank { roomId.trim() })
        list.add(0, newVault)
        savedVaults.value = list
        prefs.edit().putString("saved_vaults_json", com.example.data.SavedVault.toJson(list)).apply()
        
        switchActiveVault(newVault)
    }

    fun switchActiveVault(vault: com.example.data.SavedVault) {
        stopPolling()
        prefs.edit()
            .putString("chat_room_id", vault.roomId)
            .putString("chat_username", vault.alias)
            .apply()
        
        activeRoomId.value = vault.roomId
        otherUserPresenceData.value = null
        updateChatSearchQuery("")
        
        viewModelScope.launch(Dispatchers.IO) {
            val roomId = vault.roomId
            val username = vault.alias
            val history = RailwayService.fetchMessages(getApplication(), roomId, username, 0, 100)
            val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()
            val dao = com.example.data.AppDatabase.getInstance(getApplication()).chatDao()
            
            history.filter { !locallyDeleted.contains(it.firestoreDocumentName) }
                .forEach { msg ->
                    val msgWithRoom = msg.copy(roomId = roomId)
                    dao.insertMessage(msgWithRoom)
                }
            
            withContext(Dispatchers.Main) {
                startPolling()
                startPresenceHeartbeat()
                currentScreen.value = Screen.ChatView
            }
        }
    }

    fun deleteVault(roomId: String) {
        val list = savedVaults.value.toMutableList()
        list.removeAll { it.roomId == roomId }
        savedVaults.value = list
        prefs.edit().putString("saved_vaults_json", com.example.data.SavedVault.toJson(list)).apply()
        
        viewModelScope.launch(Dispatchers.IO) {
            com.example.data.AppDatabase.getInstance(getApplication()).chatDao().clearMessagesForRoom(roomId)
        }

        if (getChatRoomId() == roomId) {
            if (list.isNotEmpty()) {
                switchActiveVault(list.first())
            } else {
                prefs.edit().remove("chat_room_id").remove("chat_username").apply()
                currentScreen.value = Screen.ChatRegistration
            }
        }
    }

    fun saveChatRegistration(username: String, roomId: String, projectId: String, apiKey: String = "") {
        saveVault(roomId, username, roomId)
    }

    fun exitRoom() {
        SocketService.disconnect()
        prefs.edit().remove("chat_room_id").apply()
        currentScreen.value = Screen.ChatRegistration
    }

    var lastSuccessfulPoll = 0L
        private set

    fun startPolling() {
        if (!isChatRegistered()) return
        val roomId = getChatRoomId()
        val username = getChatUsername()

        com.example.data.NtfyManager.startSubscription(getApplication())

        SocketService.connect(roomId, username, object : SocketService.SocketListener {
            override fun onMessageReceived(msg: ChatMessage) {
                viewModelScope.launch {
                    var processedMsg = msg
                    if (msg.audioPath != null && !msg.isFromUser) {
                        val savedPath = saveAudioBase64ToCache(msg.audioPath, msg.firestoreDocumentName)
                        processedMsg = msg.copy(audioPath = savedPath)
                    }

                    val msgWithRoom = processedMsg.copy(roomId = if (processedMsg.roomId.isBlank()) roomId else processedMsg.roomId)
                    val existing = chatRepository.getMessageByDocName(msgWithRoom.firestoreDocumentName)
                    val isChatActive = currentScreen.value is Screen.ChatView
                    
                    if (existing == null) {
                        chatRepository.insertMessage(msgWithRoom)
                        if (!processedMsg.isFromUser) {
                            SocketService.emitDelivered(processedMsg.firestoreDocumentName, roomId)
                            if (isChatActive) {
                                SocketService.emitRead(roomId, username, processedMsg.firestoreDocumentName)
                                chatRepository.insertMessage(processedMsg.copy(status = MessageStatus.READ, readAt = System.currentTimeMillis()))
                            } else {
                                triggerNotification(getApplication())
                            }
                        }
                    } else {
                        val currentStatusOrder = existing.status.ordinal
                        val newStatusOrder = processedMsg.status.ordinal
                        
                        if (newStatusOrder > currentStatusOrder || processedMsg.isEdited || processedMsg.isDeleted) {
                            chatRepository.insertMessage(processedMsg)
                        }
                        
                        // Ensure we report delivery/read if we haven't already
                        if (!processedMsg.isFromUser) {
                            if (existing.status == MessageStatus.SENT) {
                                SocketService.emitDelivered(processedMsg.firestoreDocumentName, roomId)
                            }
                            if (isChatActive && existing.status.ordinal < MessageStatus.READ.ordinal) {
                                SocketService.emitRead(roomId, username, processedMsg.firestoreDocumentName)
                                chatRepository.insertMessage(processedMsg.copy(status = MessageStatus.READ, readAt = System.currentTimeMillis()))
                            }
                        }
                    }
                }
            }

            override fun onMessageEdited(msg: ChatMessage) {
                viewModelScope.launch {
                    if (msg.firestoreDocumentName.isBlank() || msg.messageText.isBlank()) return@launch
                    val existing = chatRepository.getMessageByDocName(msg.firestoreDocumentName)
                    if (existing != null) {
                        // Merge the edit with existing message to preserve images/audio/etc.
                        chatRepository.insertMessage(existing.copy(
                            messageText = msg.messageText,
                            isEdited = true
                        ))
                    } else {
                        chatRepository.insertMessage(msg.copy(isEdited = true))
                    }
                }
            }

            override fun onMessageDeleted(id: String) { 
                viewModelScope.launch { 
                    val msg = chatRepository.getMessageByDocName(id)
                    if (msg != null) {
                        chatRepository.insertMessage(msg.copy(messageText = "This message was deleted", isDeleted = true, imagePath = null))
                    }
                } 
            }
            override fun onRoomCleared(roomId: String) {
                viewModelScope.launch(Dispatchers.IO) {
                    val rId = if (roomId.isNotBlank()) roomId else getChatRoomId()
                    val dao = com.example.data.AppDatabase.getInstance(getApplication()).chatDao()
                    dao.clearMessagesForRoom(rId)
                    dao.clearMessagesForRoom("")
                }
            }
            override fun onStatusUpdate(data: JSONObject) {
                viewModelScope.launch {
                    prefs.edit().putLong("last_status_sync", System.currentTimeMillis()).apply()
                    if (data.optBoolean("batch")) {
                        val lastId = data.optString("lastMessageId")
                        val readAt = data.optLong("readAt")
                        val allMsgs = chatMessages.value
                        val ref = allMsgs.find { it.firestoreDocumentName == lastId }
                        if (ref != null) {
                            allMsgs.filter { it.isFromUser && it.timestamp <= ref.timestamp && it.status.ordinal < MessageStatus.READ.ordinal }
                                .forEach { chatRepository.insertMessage(it.copy(status = MessageStatus.READ, readAt = readAt)) }
                        }
                    } else {
                        val id = data.optString("id")
                        val statusStr = data.optString("status")
                        val status = try { MessageStatus.valueOf(statusStr.uppercase(java.util.Locale.US)) } catch(e: Exception) { MessageStatus.SENT }
                        val time = data.optLong("deliveredAt", data.optLong("readAt", 0L))
                        chatRepository.getMessageByDocName(id)?.let {
                            if (it.isFromUser && status.ordinal > it.status.ordinal) {
                                val updated = if (status == MessageStatus.READ) it.copy(status = status, readAt = time)
                                             else it.copy(status = status, deliveredAt = time)
                                chatRepository.insertMessage(updated)
                            }
                        }
                    }
                }
            }
            override fun onStatusSyncResponse(data: Any) {
                viewModelScope.launch {
                    prefs.edit().putLong("last_status_sync", System.currentTimeMillis()).apply()
                    val arr = data as? JSONArray ?: return@launch
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        chatRepository.getMessageByDocName(obj.optString("id"))?.let {
                            if (it.isFromUser) {
                                val sStr = obj.optString("status")
                                val newStatus = try { MessageStatus.valueOf(sStr.uppercase(java.util.Locale.US)) } catch(e: Exception) { it.status }
                                
                                if (newStatus.ordinal > it.status.ordinal) {
                                    chatRepository.insertMessage(it.copy(
                                        status = newStatus,
                                        deliveredAt = if (obj.has("deliveredAt")) obj.getLong("deliveredAt") else it.deliveredAt,
                                        readAt = if (obj.has("readAt")) obj.getLong("readAt") else it.readAt
                                    ))
                                }
                            }
                        }
                    }
                }
            }
            override fun onPresenceInitial(data: JSONArray) {
                if (data.length() > 0) {
                    val obj = data.getJSONObject(0)
                    otherUserPresenceData.value = UserPresence(obj.getString("userId"), obj.getBoolean("isOnline"), if (obj.has("lastSeenAt")) obj.getLong("lastSeenAt") else null, obj.optBoolean("isTyping", false))
                }
            }
            override fun onPresenceUpdate(data: JSONObject) {
                val uId = data.getString("userId")
                val isTyping = data.optBoolean("isTyping", false)
                val isOnline = if (data.has("isOnline")) data.getBoolean("isOnline") else (otherUserPresenceData.value?.isOnline ?: false)
                if (otherUserPresenceData.value?.userId == uId || otherUserPresenceData.value == null) {
                    otherUserPresenceData.value = UserPresence(uId, isOnline, if (data.has("lastSeenAt")) data.getLong("lastSeenAt") else otherUserPresenceData.value?.lastSeenAt, isTyping)
                }
            }
            override fun onReactionReceived(data: JSONObject) {
                viewModelScope.launch {
                    val msgId = data.getString("messageId")
                    val username = data.getString("username")
                    val emoji = data.getString("emoji")
                    chatRepository.getMessageByDocName(msgId)?.let { msg ->
                        val currentReactions = JSONObject(msg.reactions ?: "{}")
                        currentReactions.put(username, emoji)
                        chatRepository.insertMessage(msg.copy(reactions = currentReactions.toString()))
                    }
                }
            }

            override fun onConnect() {
                isSyncing.value = false
                SocketService.syncStatus(roomId, username, prefs.getLong("last_status_sync", 0L))
                SocketService.requestPresence(roomId)
                viewModelScope.launch {
                    // When connecting, if we are in ChatView, ensure all received messages are marked READ
                    if (currentScreen.value is Screen.ChatView) {
                        chatMessages.value.filter { !it.isFromUser && it.status.ordinal < MessageStatus.READ.ordinal }
                            .lastOrNull()?.let {
                                SocketService.emitRead(roomId, username, it.firestoreDocumentName)
                            }
                    }
                }
            }
            override fun onDisconnect() { isSyncing.value = true }
        })

        backgroundPollingJob?.cancel()
        backgroundPollingJob = backgroundScope.launch {
            var lastStockFetchTime = 0L
            while (true) {
                val isChatActive = currentScreen.value is Screen.ChatView
                isSyncing.value = true
                try {
                    launch {
                        try {
                            val history = RailwayService.fetchMessages(getApplication(), roomId, username, 0, 50)
                            val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()
                            history.filter { !locallyDeleted.contains(it.firestoreDocumentName) }
                                .forEach { msg ->
                                    val existing = chatRepository.getMessageByDocName(msg.firestoreDocumentName)
                                    val final = if (existing != null) {
                                        // Priority 1: Don't overwrite locally edited/deleted messages with stale server data
                                        if ((existing.isEdited && !msg.isEdited) || (existing.isDeleted && !msg.isDeleted)) {
                                            existing.copy(
                                                status = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status,
                                                deliveredAt = msg.deliveredAt ?: existing.deliveredAt,
                                                readAt = msg.readAt ?: existing.readAt
                                            )
                                        } else if (existing.isEdited && msg.isEdited && msg.messageText.length < existing.messageText.length && msg.messageText.isBlank()) {
                                            // Edge case: server has isEdited=true but sent blank text? Keep local.
                                            existing.copy(
                                                status = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status
                                            )
                                        } else {
                                            // Priority 2: Don't downgrade status (READ > DELIVERED > SENT)
                                            val finalStatus = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status
                                            msg.copy(
                                                isFromUser = existing.isFromUser, 
                                                status = finalStatus,
                                                deliveredAt = if (msg.deliveredAt != null) msg.deliveredAt else existing.deliveredAt,
                                                readAt = if (msg.readAt != null) msg.readAt else existing.readAt,
                                                replyToId = if (msg.replyToId.isNullOrBlank()) existing.replyToId else msg.replyToId, 
                                                replyToText = if (msg.replyToText.isNullOrBlank()) existing.replyToText else msg.replyToText, 
                                                replyToSender = if (msg.replyToSender.isNullOrBlank()) existing.replyToSender else msg.replyToSender
                                            )
                                        }
                                    } else msg
                                    val updated = if (!final.isFromUser && final.status != MessageStatus.READ) {
                                        if (isChatActive) {
                                            RailwayService.updateMessageStatus(final.firestoreDocumentName, MessageStatus.READ)
                                            final.copy(status = MessageStatus.READ)
                                        } else if (final.status == MessageStatus.SENT) {
                                            RailwayService.updateMessageStatus(final.firestoreDocumentName, MessageStatus.DELIVERED)
                                            final.copy(status = MessageStatus.DELIVERED)
                                        } else final
                                    } else final
                                    chatRepository.insertMessage(updated)
                                }
                        } catch (e: Exception) {}
                    }
                    launch {
                        try {
                            val latest = RailwayService.fetchMessages(getApplication(), roomId, username, if (chatRepository.getLatestTimestamp() > 0) chatRepository.getLatestTimestamp() - 10000 else 0L)
                            val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()
                            var newlyDetected = false
                            latest.filter { !locallyDeleted.contains(it.firestoreDocumentName) }
                                .forEach { msg ->
                                    val existing = chatRepository.getMessageByDocName(msg.firestoreDocumentName)
                                    val final = if (existing != null) {
                                        // Priority 1: Don't overwrite locally edited/deleted messages with stale server data
                                        if ((existing.isEdited && !msg.isEdited) || (existing.isDeleted && !msg.isDeleted)) {
                                            existing.copy(
                                                status = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status,
                                                deliveredAt = msg.deliveredAt ?: existing.deliveredAt,
                                                readAt = msg.readAt ?: existing.readAt
                                            )
                                        } else if (existing.isEdited && msg.isEdited && msg.messageText.isBlank()) {
                                            // Server says edited but text is blank? Keep local.
                                            existing.copy(
                                                status = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status
                                            )
                                        } else {
                                            // Priority 2: Don't downgrade status (READ > DELIVERED > SENT)
                                            val finalStatus = if (msg.status.ordinal > existing.status.ordinal) msg.status else existing.status
                                            msg.copy(
                                                isFromUser = existing.isFromUser,
                                                status = finalStatus,
                                                deliveredAt = if (msg.deliveredAt != null) msg.deliveredAt else existing.deliveredAt,
                                                readAt = if (msg.readAt != null) msg.readAt else existing.readAt,
                                                replyToId = if (msg.replyToId.isNullOrBlank()) existing.replyToId else msg.replyToId, 
                                                replyToText = if (msg.replyToText.isNullOrBlank()) existing.replyToText else msg.replyToText, 
                                                replyToSender = if (msg.replyToSender.isNullOrBlank()) existing.replyToSender else msg.replyToSender
                                            )
                                        }
                                    } else msg
                                    
                                    val updated = if (!final.isFromUser && final.status != MessageStatus.READ) {
                                        if (isChatActive) {
                                            RailwayService.updateMessageStatus(final.firestoreDocumentName, MessageStatus.READ)
                                            final.copy(status = MessageStatus.READ)
                                        } else if (final.status == MessageStatus.SENT) {
                                            RailwayService.updateMessageStatus(final.firestoreDocumentName, MessageStatus.DELIVERED)
                                            final.copy(status = MessageStatus.DELIVERED)
                                        } else final
                                    } else final
                                    
                                    chatRepository.insertMessage(updated)
                                    if (!updated.isFromUser && !isChatActive && updated.status != MessageStatus.READ) newlyDetected = true
                                }
                            if (newlyDetected) triggerNotification(getApplication())
                            if (latest.isNotEmpty()) lastSuccessfulPoll = System.currentTimeMillis()
                        } catch (e: Exception) {}
                    }
                    launch { try { SocketService.requestPresence(roomId) } catch (e: Exception) {} }
                    launch { try { retryFailedMessages() } catch (e: Exception) {} }
                    
                    val now = System.currentTimeMillis()
                    if (now - lastStockFetchTime >= stockUpdateIntervalMinutes.value * 60 * 1000L) {
                        launch {
                            try {
                                val stockUrl = "https://finnhub.io/api/v1/quote?symbol=ORCL&token=d9m9559r01qpfnk7j0pgd9m9559r01qpfnk7j0q0"
                                val request = okhttp3.Request.Builder().url(stockUrl).addHeader("X-Finnhub-Secret", "d9m9559r01qpfnk7j0r0").build()
                                okhttp3.OkHttpClient().newCall(request).execute().use { response ->
                                    val body = response.body?.string()
                                    if (response.isSuccessful && body != null) {
                                        val json = JSONObject(body)
                                        if (json.has("c")) {
                                            val price = json.getDouble("c")
                                            if (price > 0) {
                                                val priceStr = "$${String.format(Locale.US, "%.2f", price)}"
                                                orclPrice.value = priceStr
                                                prefs.edit().putString("last_orcl_price", priceStr).apply()
                                                lastStockFetchTime = now
                                            }
                                        }
                                    }
                                }
                            } catch (e: Exception) {}
                        }
                    }
                } catch (e: Exception) {
                } finally { isSyncing.value = false }
                lastSuccessfulPoll = System.currentTimeMillis()
                delay(if (isChatActive) 2000L else 10000L)
            }
        }
    }

    fun triggerNotification(context: Context) { NotesViewModel.triggerNotification(context) }

    fun stopPolling() {
        backgroundPollingJob?.cancel()
        backgroundPollingJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        val roomId = getChatRoomId()
        val username = getChatUsername()
        if (roomId.isNotBlank() && username.isNotBlank()) {
            SocketService.leaveRoom(roomId, username)
        }
        SocketService.disconnect()
    }

    fun navigateToNotesList() { 
        activeNoteId.value = null
        stopPolling()
        currentScreen.value = Screen.NotesList
        performRobustSync()
    }

    fun performRobustSync() {
        if (!isChatRegistered()) return
        
        // Battery optimization: Only run robust sync if it hasn't run in the last 5 minutes
        val now = System.currentTimeMillis()
        if (now - lastRobustSyncTime < 300_000L) {
            Log.d("SyncDebug", "Skipping robust sync - last run was less than 5 mins ago")
            return
        }
        
        backgroundScope.launch {
            try {
                isSyncing.value = true
                val roomId = getChatRoomId()
                val username = getChatUsername()
                val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()
                
                // Fetch last 50 messages to check for gaps
                val history = RailwayService.fetchMessages(getApplication(), roomId, username, 0, 50)
                var newlyDetected = false
                
                // 1. Server to Local: Sync messages from server to local database
                history.filter { !locallyDeleted.contains(it.firestoreDocumentName) }
                    .forEach { msg ->
                        val existing = chatRepository.getMessageByDocName(msg.firestoreDocumentName)
                        if (existing == null) {
                            chatRepository.insertMessage(msg)
                            if (!msg.isFromUser && msg.status != MessageStatus.READ) newlyDetected = true
                        } else {
                            // Reconcile if server has more advanced status or edits
                            if (msg.status.ordinal > existing.status.ordinal || msg.isEdited || msg.isDeleted) {
                                val updatedMsg = msg.copy(
                                    isFromUser = existing.isFromUser,
                                    isEdited = msg.isEdited || existing.isEdited
                                )
                                chatRepository.insertMessage(updatedMsg)
                            }
                        }
                    }
                
                // 2. Local to Server: Sync locally sent but unconfirmed messages to server
                val localPending = chatMessages.value.filter { 
                    it.isFromUser && (it.status == MessageStatus.SENT || it.status == MessageStatus.FAILED) 
                }
                
                for (localMsg in localPending) {
                    val age = System.currentTimeMillis() - localMsg.timestamp
                    if (age < 30_000L) continue // Too recent, wait for normal flow
                    
                    val onServer = history.find { it.firestoreDocumentName == localMsg.firestoreDocumentName }
                    if (onServer == null) {
                        // Not on server, re-upload
                        Log.d("SyncDebug", "Message missing from server, re-uploading: ${localMsg.firestoreDocumentName}")
                        RailwayService.sendMessage(
                            getApplication(), roomId, username,
                            localMsg.messageText, localMsg.imagePath,
                            localMsg.firestoreDocumentName,
                            localMsg.replyToId, localMsg.replyToText, localMsg.replyToSender
                        )
                    } else if (onServer.status.ordinal > localMsg.status.ordinal) {
                        // Already on server, update local status
                        chatRepository.insertMessage(localMsg.copy(
                            status = onServer.status,
                            deliveredAt = onServer.deliveredAt,
                            readAt = onServer.readAt
                        ))
                    }
                }
                
                if (newlyDetected) triggerNotification(getApplication())
                
                // Also check for pending failed messages
                retryFailedMessages()
                
                lastRobustSyncTime = System.currentTimeMillis()
            } catch (e: Exception) {
                Log.e("SyncDebug", "Robust sync failed", e)
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun navigateToNoteEdit(id: Int?) { activeNoteId.value = id; currentScreen.value = Screen.NoteEdit }
    fun navigateToSettings() { currentScreen.value = Screen.Settings }
    fun navigateToChat() {
        if (isPinSet()) currentScreen.value = Screen.ChatPinEntry
        else currentScreen.value = Screen.ChatPinSetup
    }

    fun navigateToChatDirectly() {
        if (isChatRegistered()) {
            currentScreen.value = Screen.ChatView
        } else {
            currentScreen.value = Screen.ChatRegistration
        }
    }

    fun navigateToMediaGallery() {
        currentScreen.value = Screen.ChatMediaGallery
    }

    fun lockAppAndHideChat() {
        if (isLaunchingExternalActivity) return
        if (currentScreen.value is Screen.ChatView || currentScreen.value is Screen.ChatPinEntry || currentScreen.value is Screen.ChatPinSetup || currentScreen.value is Screen.ChatRegistration) {
            currentScreen.value = Screen.NotesList
        }
    }

    fun checkSecretCodeTrigger(text: String): Boolean {
        if (text.contains(",,..", ignoreCase = true)) { navigateToChat(); return true }
        return false
    }



    private fun retryFailedMessages() {
        if (isRetryingMessages.value) return
        val roomId = getChatRoomId()
        viewModelScope.launch {
            val failedMessages = chatMessages.value.filter { it.isFromUser && (it.status == MessageStatus.FAILED || it.status == MessageStatus.SENT) }
            if (failedMessages.isEmpty()) return@launch
            isRetryingMessages.value = true
            for (msg in failedMessages) {
                val timeDiff = System.currentTimeMillis() - msg.timestamp
                if (msg.status == MessageStatus.FAILED || timeDiff > 30000L) {
                    val imageB64 = if (msg.imagePath != null) RailwayService.encodeImageToBase64Internal(msg.imagePath) else null
                    SocketService.sendMessage(roomId, msg, imageB64) { success, _ -> if (success) Log.d("SyncDebug", "Auto-Retry Success for: ${msg.firestoreDocumentName}") }
                }
            }
            isRetryingMessages.value = false
        }
    }

    fun saveNote(
        title: String, 
        content: String, 
        colorIndex: Int, 
        isPinned: Boolean,
        isChecklist: Boolean = false,
        checklistJson: String = "[]"
    ) {
        viewModelScope.launch {
            val id = activeNoteId.value
            if (id == null) {
                noteRepository.insert(
                    Note(
                        title = title, 
                        content = content, 
                        color = colorIndex, 
                        isPinned = isPinned,
                        isChecklist = isChecklist,
                        checklistJson = checklistJson
                    )
                )
            } else {
                noteRepository.getNoteById(id)?.let {
                    noteRepository.update(
                        it.copy(
                            title = title, 
                            content = content, 
                            color = colorIndex, 
                            isPinned = isPinned,
                            isChecklist = isChecklist,
                            checklistJson = checklistJson,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            navigateToNotesList()
        }
    }

    fun backupNotesToGoogleCloud(context: Context) {
        viewModelScope.launch {
            com.example.data.GoogleDriveSyncService.backupNotesToCloud(context, notes.value)
        }
    }

    fun restoreNotesFromGoogleCloud(context: Context) {
        viewModelScope.launch {
            val restored = com.example.data.GoogleDriveSyncService.restoreNotesFromCloud(context)
            restored.forEach { note ->
                noteRepository.insert(note)
            }
        }
    }

    fun markMessagesAsRead() {
        if (!isChatRegistered()) return
        val roomId = getChatRoomId()
        val username = getChatUsername()
        viewModelScope.launch {
            val unread = chatMessages.value.filter { !it.isFromUser && it.status.ordinal < MessageStatus.READ.ordinal }
            if (unread.isNotEmpty()) {
                val lastId = unread.last().firestoreDocumentName
                SocketService.emitRead(roomId, username, lastId)
                unread.forEach {
                    chatRepository.insertMessage(it.copy(status = MessageStatus.READ, readAt = System.currentTimeMillis()))
                }
                NotesViewModel.clearUnreadCount(getApplication())
            }
        }
    }

    fun deleteActiveNote() {
        activeNoteId.value?.let { viewModelScope.launch { noteRepository.deleteById(it); navigateToNotesList() } }
    }

    fun deleteNoteDirectly(noteId: Int) { viewModelScope.launch { noteRepository.deleteById(noteId) } }

    fun handleSelectedImageUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>().applicationContext
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val extension = if (mimeType.contains("gif", ignoreCase = true)) "gif" else "jpg"
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val chatImagesDir = File(context.filesDir, "chat_images")
                    if (!chatImagesDir.exists()) chatImagesDir.mkdirs()
                    val file = File(chatImagesDir, "chat_img_${UUID.randomUUID()}.$extension")
                    FileOutputStream(file).use { input.copyTo(it) }
                    selectedAttachmentPath.value = file.absolutePath
                }
            } catch (e: Exception) {}
        }
    }

    fun clearSelectedAttachment() { selectedAttachmentPath.value = null }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        val imagePath = selectedAttachmentPath.value
        val replyMsg = replyingToMessage.value
        if (trimmed.isEmpty() && imagePath == null) return
        viewModelScope.launch {
            val username = getChatUsername()
            val roomId = getChatRoomId()
            val msgId = UUID.randomUUID().toString()
            val replyText = if (replyMsg != null) if (replyMsg.messageText.isNotBlank()) replyMsg.messageText else "Photo" else null
            val localMsg = ChatMessage(firestoreDocumentName = msgId, roomId = roomId, messageText = trimmed, imagePath = imagePath, isFromUser = true, sender = username, timestamp = System.currentTimeMillis(), status = MessageStatus.SENT, replyToId = replyMsg?.firestoreDocumentName, replyToText = replyText, replyToSender = replyMsg?.sender)
            chatRepository.insertMessage(localMsg)
            selectedAttachmentPath.value = null
            replyingToMessage.value = null
            isSendingChat.value = true
            backgroundScope.launch {
                val imageB64 = if (imagePath != null) RailwayService.encodeImageToBase64Internal(imagePath) else null
                SocketService.sendMessage(roomId, localMsg, imageB64) { success, error ->
                    viewModelScope.launch {
                        if (!success) {
                            chatError.value = error ?: "Network timeout"
                            chatRepository.insertMessage(localMsg.copy(status = MessageStatus.FAILED))
                        } else {
                            updateChatInputDraft("")
                        }
                        isSendingChat.value = false
                    }
                }
            }
            launch { delay(10000L); if (isSendingChat.value) isSendingChat.value = false }
        }
    }

    fun onReplyToMessage(message: ChatMessage) { replyingToMessage.value = message }
    fun cancelReply() { replyingToMessage.value = null }

    fun getWordSuggestions(currentInput: String): List<String> {
        if (currentInput.isBlank()) return emptyList()
        
        val isEndsWithSpace = currentInput.endsWith(" ")
        val words = currentInput.trim().split(Regex("\\s+"))
        val lastWord = words.lastOrNull()?.lowercase()?.filter { it.isLetterOrDigit() } ?: ""
        
        if (isEndsWithSpace) {
            // Predict NEXT word
            if (lastWord.isEmpty()) return emptyList()
            val followers = wordPairDictionary.value[lastWord] ?: return emptyList()
            return followers.keys
                .sortedByDescending { followers[it] }
                .take(5)
                .map { it.lowercase(Locale.getDefault()) }
        } else {
            // Complete CURRENT word
            if (lastWord.length < 2) return emptyList()
            return wordDictionary.value.keys
                .filter { it.startsWith(lastWord) && it != lastWord }
                .sortedByDescending { wordDictionary.value[it] }
                .take(5)
                .map { it.lowercase(Locale.getDefault()) }
        }
    }

    fun applyWordSuggestion(currentInput: String, suggestion: String): String {
        if (currentInput.endsWith(" ")) {
            // Next word prediction
            return currentInput + suggestion + " "
        }
        
        // Current word completion
        val words = currentInput.split(Regex("\\s+")).toMutableList()
        if (words.isNotEmpty()) {
            words[words.size - 1] = suggestion
        } else {
            words.add(suggestion)
        }
        return words.joinToString(" ") + " "
    }

    fun clearChatHistory() {
        val roomId = getChatRoomId()
        viewModelScope.launch(Dispatchers.IO) {
            RailwayService.clearRoomMessages(roomId)
            SocketService.emitClearRoom(roomId)
            val dao = com.example.data.AppDatabase.getInstance(getApplication()).chatDao()
            dao.clearMessagesForRoom(roomId)
            dao.clearMessagesForRoom("")
            prefs.edit().remove("deleted_for_me").apply()
        }
    }

    fun deleteChatMessage(message: ChatMessage, forEveryone: Boolean) {
        deleteChatMessages(listOf(message), forEveryone)
    }

    fun deleteChatMessages(messages: List<ChatMessage>, forEveryone: Boolean) {
        viewModelScope.launch {
            if (forEveryone) {
                messages.forEach { msg ->
                    val updated = msg.copy(messageText = "This message was deleted", isDeleted = true, imagePath = null)
                    chatRepository.insertMessage(updated)
                    backgroundScope.launch {
                        RailwayService.deleteMessage(msg.firestoreDocumentName)
                    }
                }
            } else {
                val currentDeleted = prefs.getStringSet("deleted_for_me", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
                messages.forEach { msg ->
                    currentDeleted.add(msg.firestoreDocumentName)
                    chatRepository.deleteMessageByDocName(msg.firestoreDocumentName)
                }
                prefs.edit().putStringSet("deleted_for_me", currentDeleted).apply()
            }
        }
    }

    override fun onCleared() { super.onCleared() }
}
