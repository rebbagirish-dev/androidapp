package com.example.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import kotlinx.coroutines.*
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun getNoteColor(index: Int, isDark: Boolean): Color {
    val l = listOf(Color(0xFFFFF9C4), Color(0xFFFFE0B2), Color(0xFFF8BBD0), Color(0xFFE1BEE7), Color(0xFFC8E6C9), Color(0xFFB3E5FC))
    val d = listOf(Color(0xFF332F02), Color(0xFF3E2723), Color(0xFF4A148C), Color(0xFF1B5E20), Color(0xFF0D47A1), Color(0xFF006064))
    return if (isDark) d.getOrElse(index) { Color(0xFF212121) } else l.getOrElse(index) { Color(0xFFF5F5F5) }
}

@Composable
fun isSystemInDarkThemeCustom(): Boolean = isSystemInDarkTheme()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesApp(viewModel: NotesViewModel, modifier: Modifier = Modifier) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkThemeCustom()

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AnimatedContent(targetState = currentScreen, label = "S") { screen ->
            when (screen) {
                is NotesViewModel.Screen.NotesList -> NotesListScreen(viewModel, isDark)
                is NotesViewModel.Screen.NoteEdit -> NoteEditScreen(viewModel, isDark)
                is NotesViewModel.Screen.ChatPinSetup -> ChatPinSetupScreen(viewModel)
                is NotesViewModel.Screen.ChatPinEntry -> ChatPinEntryScreen(viewModel)
                is NotesViewModel.Screen.ChatRegistration -> ChatRegistrationScreen(viewModel)
                is NotesViewModel.Screen.ChatView -> ChatViewScreen(viewModel)
                is NotesViewModel.Screen.Settings -> SettingsScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(viewModel: NotesViewModel, isDark: Boolean) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val hasNewMessages by viewModel.hasNewMessages.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val bulbSeconds by viewModel.bulbLongPressSeconds.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    val filteredNotes = notes.filter {
        it.title.contains(searchQuery, ignoreCase = true) || it.content.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                modifier = Modifier.statusBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "My Notes",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        
                        Box(contentAlignment = Alignment.Center) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(44.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                            }
                            
                            var isPressing by remember { mutableStateOf(false) }
                            val scope = rememberCoroutineScope()
                            
                            Surface(
                                onClick = { },
                                modifier = Modifier
                                    .size(40.dp)
                                    .pointerInput(bulbSeconds) {
                                        detectTapGestures(onPress = {
                                            isPressing = true
                                            val job = scope.launch {
                                                delay(bulbSeconds * 1000L)
                                                if (isPressing) viewModel.navigateToChat()
                                            }
                                            try {
                                                tryAwaitRelease()
                                            } finally {
                                                isPressing = false
                                                job.cancel()
                                            }
                                        })
                                    },
                                shape = CircleShape,
                                color = if (isPressing) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.AccountCircle,
                                        null,
                                        tint = if (hasNewMessages) Color.Red 
                                               else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    
                    // Glassmorphism Search Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it; viewModel.checkSecretCodeTrigger(it) },
                            placeholder = { Text("Search your thoughts...", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))) },
                            leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            singleLine = true
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            LargeFloatingActionButton(
                onClick = { viewModel.navigateToNoteEdit(null) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Add, "Add Note", modifier = Modifier.size(32.dp))
            }
        }
    ) { p ->
        Box(modifier = Modifier.fillMaxSize().padding(p)) {
            if (filteredNotes.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    var isPressingBulb by remember { mutableStateOf(false) }
                    val scope = rememberCoroutineScope()
                    
                    Icon(
                        Icons.Outlined.Lightbulb, 
                        null, 
                        modifier = Modifier
                            .size(100.dp)
                            .alpha(if (isPressingBulb) 1f else 0.2f)
                            .pointerInput(bulbSeconds) {
                                detectTapGestures(onPress = {
                                    isPressingBulb = true
                                    val job = scope.launch {
                                        delay(bulbSeconds * 1000L)
                                        if (isPressingBulb) viewModel.navigateToChat()
                                    }
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        isPressingBulb = false
                                        job.cancel()
                                    }
                                })
                            },
                        tint = if (isPressingBulb) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "No notes found", 
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalItemSpacing = 16.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredNotes, key = { it.id }) { 
                        NoteCard(
                            it, 
                            isDark, 
                            onClick = { viewModel.navigateToNoteEdit(it.id) },
                            onDelete = { viewModel.deleteNoteDirectly(it.id) }
                        ) 
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(note: Note, isDark: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val cardColor = getNoteColor(note.color, isDark)
    val onCardColor = if (isDark) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.8f)
    
    // Stable random rotation based on note ID
    val rotation = remember(note.id) { ((-30..30).random() / 10f) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = rotation }
            .clip(RoundedCornerShape(2.dp)) 
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onDelete() }
            ),
        color = cardColor,
        shadowElevation = 4.dp
    ) {
        Box {
            Column(modifier = Modifier.padding(16.dp)) {
                if (note.title.isNotBlank()) {
                    Text(
                        note.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onCardColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onCardColor.copy(alpha = 0.7f),
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(Modifier.height(12.dp))
                Text(
                    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(note.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = onCardColor.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
            
            // Delete button at bottom-right
            IconButton(
                onClick = { onDelete() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(32.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete Note",
                    tint = onCardColor.copy(alpha = 0.3f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditScreen(viewModel: NotesViewModel, isDark: Boolean) {
    val id by viewModel.activeNoteId.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val note = notes.find { it.id == id }
    var t by remember { mutableStateOf(note?.title ?: "") }
    var c by remember { mutableStateOf(note?.content ?: "") }
    Scaffold(topBar = { TopAppBar(title = { Text("Edit") }, navigationIcon = { IconButton(onClick = { viewModel.saveNote(t, c, note?.color ?: 0, false) }) { Icon(Icons.AutoMirrored.Default.ArrowBack, null) } }) }) { p ->
        Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp)) {
            TextField(t, { t = it }, placeholder = { Text("Title") }, modifier = Modifier.fillMaxWidth(), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent))
            TextField(c, { c = it }, placeholder = { Text("Content") }, modifier = Modifier.fillMaxWidth().weight(1f), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent))
        }
    }
}

@Composable
fun ChatPinSetupScreen(v: NotesViewModel) {
    var p by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    
    val title = if (step == 1) "Create Chat PIN" else "Confirm PIN"
    val subtitle = if (step == 1) "Choose a 4-digit code to secure your chats" else "Enter the code again to verify"

    PinPadLayout(
        title = title,
        subtitle = subtitle,
        dotsCount = p.length,
        onKey = {
            if (p.length < 4) p += it
            if (p.length == 4) {
                if (step == 1) {
                    firstPin = p
                    p = ""
                    step = 2
                } else {
                    if (p == firstPin) {
                        if (v.savePin(p)) {
                            v.onPinVerifiedOrSet()
                        }
                    } else {
                        p = ""
                        // Vibration or error feedback could go here
                    }
                }
            }
        },
        onBack = { 
            if (step == 2) {
                step = 1
                p = ""
            } else {
                v.navigateToNotesList()
            }
        },
        onDelete = { if (p.isNotEmpty()) p = p.dropLast(1) }
    )
}

@Composable
fun ChatPinEntryScreen(v: NotesViewModel) {
    var p by remember { mutableStateOf("") }
    val fingerprintEnabled by v.fingerprintEnabled.collectAsStateWithLifecycle()

    PinPadLayout(
        title = "Secure Entry",
        subtitle = "Enter your PIN to access private vault",
        dotsCount = p.length,
        onKey = {
            if (p.length < 4) p += it
            if (p.length == 4) {
                if (!v.verifyPin(p)) {
                    p = ""
                    // Visual error feedback
                }
            }
        },
        onBack = { v.navigateToNotesList() },
        onDelete = { if (p.isNotEmpty()) p = p.dropLast(1) },
        showBiometric = fingerprintEnabled,
        onBiometric = { /* Triggered automatically by MainActivity, but icon can be here */ }
    )
}

@Composable
fun PinPadLayout(
    title: String,
    subtitle: String,
    dotsCount: Int,
    onKey: (String) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    showBiometric: Boolean = false,
    onBiometric: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.Start)
        ) {
            Icon(Icons.AutoMirrored.Default.ArrowBack, "Back")
        }
        
        Spacer(Modifier.weight(0.4f))
        
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Lock, 
                    null, 
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        Spacer(Modifier.height(24.dp))
        
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle, 
            style = MaterialTheme.typography.bodyMedium, 
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(Modifier.height(48.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                val active = i < dotsCount
                val size by animateDpAsState(if (active) 16.dp else 12.dp, label = "dot")
                val color by animateColorAsState(
                    if (active) MaterialTheme.colorScheme.primary 
                    else MaterialTheme.colorScheme.outlineVariant,
                    label = "dotColor"
                )
                
                Box(
                    Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(color)
                        .align(Alignment.CenterVertically)
                )
            }
        }
        
        Spacer(Modifier.weight(1f))
        
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "BIO", "0", "DEL")
        
        Column(
            modifier = Modifier.width(280.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val rows = keys.chunked(3)
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { key ->
                        Box(modifier = Modifier.weight(1f)) {
                            if (key == "BIO" && !showBiometric) {
                                // Empty spacer
                            } else {
                                PinKeyButton(
                                    key = key,
                                    onClick = {
                                        when(key) {
                                            "BIO" -> onBiometric()
                                            "DEL" -> onDelete()
                                            else -> onKey(key)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun PinKeyButton(key: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.aspectRatio(1f),
        shape = CircleShape,
        color = if (key == "DEL" || key == "BIO") Color.Transparent 
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            when(key) {
                "DEL" -> Icon(Icons.Default.Backspace, null, modifier = Modifier.size(24.dp).alpha(0.7f))
                "BIO" -> Icon(Icons.Default.Fingerprint, null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                else -> Text(key, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatViewScreen(viewModel: NotesViewModel) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val presence by viewModel.otherUserPresenceData.collectAsStateWithLifecycle()
    val draft by viewModel.chatInputDraft.collectAsStateWithLifecycle()
    val chatFontSize by viewModel.chatFontSize.collectAsStateWithLifecycle()
    val chatIsBold by viewModel.chatIsBold.collectAsStateWithLifecycle()
    val chatIsItalic by viewModel.chatIsItalic.collectAsStateWithLifecycle()
    val selectedAttachment by viewModel.selectedAttachmentPath.collectAsStateWithLifecycle()
    val editingMessage by viewModel.editingMessage.collectAsStateWithLifecycle()
    val replyingToMessage by viewModel.replyingToMessage.collectAsStateWithLifecycle()
    
    val context = LocalContext.current
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.handleSelectedImageUri(it) }
    }

    var capturedImageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            capturedImageUri?.let { viewModel.handleSelectedImageUri(it) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            viewModel.isLaunchingExternalActivity = true
            val uri = viewModel.getCameraImageUri()
            capturedImageUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }
    
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var inputText by remember { mutableStateOf(draft) }
    val listState = rememberLazyListState()
    val isKeyboardOpen = WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp

    LaunchedEffect(Unit) { if (inputText.isEmpty() && draft.isNotEmpty()) inputText = draft }
    LaunchedEffect(inputText) { viewModel.updateChatInputDraft(inputText); viewModel.setLocalTyping(inputText.isNotEmpty()) }
    LaunchedEffect(messages.size, isKeyboardOpen) { 
        if (messages.isNotEmpty()) { 
            if (isKeyboardOpen) delay(300)
            listState.animateScrollToItem(Int.MAX_VALUE) 
            viewModel.markMessagesAsRead()
        } 
    }
    
    // When editing starts, populate text field
    LaunchedEffect(editingMessage) {
        editingMessage?.let {
            inputText = it.messageText
        }
    }

    val chatTextStyle = androidx.compose.ui.text.TextStyle(
        fontSize = chatFontSize.sp,
        fontWeight = if (chatIsBold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (chatIsItalic) FontStyle.Italic else FontStyle.Normal
    )

    if (previewImageUri != null) {
        Dialog(
            onDismissRequest = { previewImageUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableStateOf(1f) }
            var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            val state = rememberTransformableState { zoomChange, offsetChange, _ ->
                scale *= zoomChange
                offset += offsetChange
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black.copy(alpha = 0.9f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { previewImageUri = null })
                        }
                ) {
                    AsyncImage(
                        model = previewImageUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale.coerceIn(1f, 5f),
                                scaleY = scale.coerceIn(1f, 5f),
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .transformable(state = state),
                        contentScale = ContentScale.Fit
                    )
                    
                    IconButton(
                        onClick = { previewImageUri = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).statusBarsPadding()
                    ) {
                        Icon(Icons.Default.Close, null, tint = Color.White)
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.imePadding().navigationBarsPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(presence?.userId?.uppercase() ?: "Team Discussion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (presence != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (presence!!.isOnline) Color(0xFF4CAF50) else Color.Gray))
                                Spacer(modifier = Modifier.width(4.dp))
                                val statusText = when {
                                    presence!!.isTyping -> "typing..."
                                    presence!!.isOnline -> "Online"
                                    presence!!.lastSeenAt != null -> {
                                        val date = Date(presence!!.lastSeenAt!!)
                                        val sameDay = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(date) == SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                        val format = if (sameDay) "hh:mm a" else "MMM d, hh:mm a"
                                        "Last seen at ${SimpleDateFormat(format, Locale.getDefault()).format(date)}"
                                    }
                                    else -> "offline"
                                }
                                Text(statusText, style = MaterialTheme.typography.bodySmall, color = if (presence!!.isTyping) MaterialTheme.colorScheme.secondary else if (presence!!.isOnline) Color(0xFF4CAF50) else Color.Gray)
                            }
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = { viewModel.navigateToNotesList() }) { Icon(Icons.AutoMirrored.Default.ArrowBack, null) } },
                actions = { 
                    IconButton(onClick = { viewModel.navigateToSettings() }) { 
                        Icon(Icons.Default.Settings, "Settings") 
                    }
                    IconButton(onClick = { viewModel.clearChatHistory() }) { 
                        Icon(Icons.Default.DeleteSweep, "Clear History") 
                    } 
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            )
        }
    ) { p ->
        Box(modifier = Modifier.fillMaxSize().padding(p)) {
            val isDark = isSystemInDarkTheme()
            Image(
                painter = painterResource(R.drawable.chat_bg), 
                contentDescription = null, 
                modifier = Modifier.fillMaxSize(), 
                contentScale = ContentScale.Crop, 
                alpha = if (isDark) 0.3f else 0.2f,
                colorFilter = if (isDark) androidx.compose.ui.graphics.ColorFilter.tint(Color.Black, androidx.compose.ui.graphics.BlendMode.Darken) else null
            )
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                    items(messages, key = { it.firestoreDocumentName }) { msg -> 
                        val swipableState = rememberSwipeToDismissBoxState()
                        
                        LaunchedEffect(swipableState.currentValue) {
                            if (swipableState.currentValue == SwipeToDismissBoxValue.StartToEnd) {
                                viewModel.onReplyToMessage(msg)
                                swipableState.snapTo(SwipeToDismissBoxValue.Settled)
                            }
                        }

                        SwipeToDismissBox(
                            state = swipableState,
                            backgroundContent = {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (swipableState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Reply,
                                            contentDescription = "Reply",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.scale(if (swipableState.progress > 0.5f) 1.2f else 1f)
                                        )
                                    }
                                }
                            },
                            enableDismissFromEndToStart = false,
                            enableDismissFromStartToEnd = true
                        ) {
                            ChatBubble(
                                message = msg, 
                                viewModel = viewModel, 
                                textStyle = chatTextStyle, 
                                onImageClick = { previewImageUri = it },
                                onClick = { 
                                    if (msg.isFromUser) {
                                        viewModel.startEditingMessage(msg)
                                    }
                                }
                            ) 
                        }
                    }
                }

                if (replyingToMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(32.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    replyingToMessage!!.sender,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (replyingToMessage!!.messageText.isNotBlank()) replyingToMessage!!.messageText else "Photo",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { viewModel.cancelReply() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (editingMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Editing: ${editingMessage!!.messageText}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.cancelEditing(); inputText = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (selectedAttachment != null) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Surface(
                            modifier = Modifier.size(72.dp),
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 4.dp
                        ) {
                            AsyncImage(
                                model = selectedAttachment,
                                contentDescription = null,
                                contentScale = ContentScale.Crop
                            )
                        }
                        IconButton(
                            onClick = { viewModel.clearSelectedAttachment() },
                            modifier = Modifier
                                .size(24.dp)
                                .offset(x = 60.dp, y = (-8).dp)
                                .background(MaterialTheme.colorScheme.error, CircleShape)
                        ) {
                            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                        IconButton(
                            onClick = { showAttachmentMenu = true },
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, "Attach Image", tint = MaterialTheme.colorScheme.primary)
                        }

                        if (showAttachmentMenu) {
                            AlertDialog(
                                onDismissRequest = { showAttachmentMenu = false },
                                title = { Text("Attach Photo") },
                                text = { Text("Choose a source for your photo") },
                                confirmButton = {
                                    TextButton(onClick = { 
                                        showAttachmentMenu = false
                                        permissionLauncher.launch(android.Manifest.permission.CAMERA)
                                    }) {
                                        Text("Camera")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { 
                                        viewModel.isLaunchingExternalActivity = true
                                        imageLauncher.launch("image/*")
                                        showAttachmentMenu = false 
                                    }) {
                                        Text("Gallery")
                                    }
                                }
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                            shape = RoundedCornerShape(28.dp),
                            placeholder = { Text("Message", style = chatTextStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))) },
                            leadingIcon = {
                                IconButton(onClick = { showEmojiPicker = true }) {
                                    Icon(
                                        Icons.Outlined.SentimentSatisfied,
                                        null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            },
                            textStyle = chatTextStyle,
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            maxLines = 5
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FloatingActionButton(
                            onClick = { 
                                if (editingMessage != null) {
                                    viewModel.updateChatMessage(editingMessage!!, inputText)
                                    inputText = ""
                                } else if (inputText.isNotBlank() || selectedAttachment != null) { 
                                    viewModel.sendChatMessage(inputText)
                                    inputText = "" 
                                } 
                            },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp)
                        ) {
                            Icon(
                                if (editingMessage != null) Icons.Default.Check else Icons.AutoMirrored.Outlined.Send, 
                                null, 
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEmojiPicker) {
        EmojiPickerBottomSheet(
            onEmojiSelected = { emoji ->
                inputText += emoji
            },
            onDismiss = { showEmojiPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPickerBottomSheet(onEmojiSelected: (String) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    val emojis = listOf(
        "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇", 
        "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😙", "😚", 
        "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🤩", 
        "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", 
        "😖", "😫", "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬", 
        "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤗", 
        "🤔", "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯", 
        "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵", "🤐", 
        "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑", "🤠", "😈", 
        "👿", "👹", "👺", "🤡", "👻", "💀", "☠️", "👽", "👾", "🤖", 
        "🎃", "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾",
        "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤏", "✌️", "🤞", "🤟", 
        "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️", "👍", "👎", 
        "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤲", "🤝", 
        "🙏", "✍️", "💅", "🤳", "💪", "🦾", "🦵", "🦿", "🦶", "👂", 
        "🦻", "👃", "🧠", "🦷", "🦴", "👀", "👁", "👅", "👄", "💋", 
        "🩸", "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", 
        "💔", "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟", 
        "☮️", "✝️", "☪️", "🕉", "☸️", "✡️", "🔯", "🕎", "☯️", "☦️", 
        "🛐", "⛎", "♈️", "♉️", "♊️", "♋️", "♌️", "♍️", "♎️", "♏️", 
        "♐️", "♑️", "♒️", "♓️", "🆔", "⚛️", "🉑", "☢️", "☣️", "📴", "📳"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Select Emoji",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            LazyVerticalGrid(
                columns = GridCells.Adaptive(48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(emojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    message: ChatMessage, 
    viewModel: NotesViewModel, 
    textStyle: androidx.compose.ui.text.TextStyle, 
    onImageClick: (String) -> Unit,
    onClick: () -> Unit
) {
    val alignment = if (message.isFromUser) Alignment.End else Alignment.Start
    val containerColor = Color(0xFF333333) // Dark Gray for all
    val contentColor = Color.White // White text for readability on dark gray
    val bubbleShape = if (message.isFromUser) RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)
    
    val isDeleted = message.isDeleted
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Message?") },
            text = { Text("Choose a deletion option.") },
            confirmButton = {
                TextButton(onClick = { 
                    viewModel.deleteChatMessage(message, forEveryone = true)
                    showDeleteDialog = false 
                }) {
                    Text("Delete for Everyone", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    viewModel.deleteChatMessage(message, forEveryone = false)
                    showDeleteDialog = false 
                }) {
                    Text("Delete for Me")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = alignment) {
        Surface(
            color = if (isDeleted) containerColor.copy(alpha = 0.6f) else containerColor, 
            shape = bubbleShape, 
            shadowElevation = 1.dp,
            modifier = Modifier.combinedClickable(
                enabled = !isDeleted,
                onClick = { onClick() },
                onLongClick = { showDeleteDialog = true }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.Start) {
                if (message.replyToText != null && !isDeleted) {
                    Surface(
                        color = Color.White.copy(0.1f),
                        shape = RoundedCornerShape(8.dp), 
                        modifier = Modifier.padding(bottom = 6.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                message.replyToSender ?: "Unknown",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = contentColor.copy(alpha = 0.9f)
                            )
                            Text(
                                message.replyToText, 
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (textStyle.fontSize.value * 0.8).sp), 
                                maxLines = 1, 
                                color = contentColor.copy(0.7f), 
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (message.imagePath != null && !isDeleted) {
                    AsyncImage(
                        model = message.imagePath, 
                        contentDescription = null, 
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .sizeIn(maxWidth = 240.dp, maxHeight = 320.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onImageClick(message.imagePath) },
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    text = if (isDeleted) "🚫 This message was deleted" else message.messageText, 
                    style = if (isDeleted) textStyle.copy(fontStyle = FontStyle.Italic) else textStyle, 
                    color = if (isDeleted) contentColor.copy(alpha = 0.5f) else contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.align(Alignment.End)) {
                    if (message.isEdited && !isDeleted) {
                        Text("edited", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Light), color = contentColor.copy(alpha = 0.6f), modifier = Modifier.padding(end = 6.dp))
                    }
                    Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = contentColor.copy(alpha = 0.7f))
                    if (message.isFromUser && !isDeleted) {
                        val icon = if (message.status == MessageStatus.READ) Icons.Default.DoneAll else if (message.status == MessageStatus.DELIVERED) Icons.Default.DoneAll else Icons.Default.Done
                        val tint = if (message.status == MessageStatus.READ) Color(0xFF00B0FF) else contentColor.copy(alpha = 0.5f)
                        Icon(icon, null, modifier = Modifier.size(16.dp).padding(start = 4.dp), tint = tint)
                    }
                }
            }
        }
    }
}




@Composable
fun ChatRegistrationScreen(v: NotesViewModel) {
    var u by remember { mutableStateOf("") }
    var r by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedTextField(u, { u = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(r, { r = it }, label = { Text("Room ID") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if (u.isNotBlank() && r.isNotBlank()) v.saveChatRegistration(u, r, "", "") }, modifier = Modifier.padding(top = 16.dp)) { Text("Join Chat") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: NotesViewModel) {
    val chatFontSize by viewModel.chatFontSize.collectAsStateWithLifecycle()
    val chatIsBold by viewModel.chatIsBold.collectAsStateWithLifecycle()
    val chatIsItalic by viewModel.chatIsItalic.collectAsStateWithLifecycle()
    val fingerprintEnabled by viewModel.fingerprintEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val bulbSeconds by viewModel.bulbLongPressSeconds.collectAsStateWithLifecycle()
    val stockMinutes by viewModel.stockUpdateIntervalMinutes.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateToChatDirectly() }) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, null)
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.navigateToChatDirectly() }) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { p ->
        Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("Chat Appearance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            
            Text("Font Size: ${chatFontSize.toInt()}sp")
            Slider(
                value = chatFontSize,
                onValueChange = { viewModel.updateChatFontSize(it) },
                valueRange = 12f..30f,
                steps = 18
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bold Text")
                Switch(checked = chatIsBold, onCheckedChange = { viewModel.toggleChatBold() })
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Italic Text")
                Switch(checked = chatIsItalic, onCheckedChange = { viewModel.toggleChatItalic() })
            }
            
            Spacer(Modifier.height(24.dp))
            Text("Secure Access", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            Text("Bulb Long-Press: ${bulbSeconds}s")
            Slider(
                value = bulbSeconds.toFloat(),
                onValueChange = { viewModel.updateBulbLongPressSeconds(it.toInt()) },
                valueRange = 1f..10f,
                steps = 9
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Fingerprint Unlock")
                Switch(checked = fingerprintEnabled, onCheckedChange = { viewModel.toggleFingerprint() })
            }
            
            Spacer(Modifier.height(24.dp))
            Text("Sync Settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            Text("ORCL Refresh Interval: ${stockMinutes} min")
            Slider(
                value = stockMinutes.toFloat(),
                onValueChange = { viewModel.updateStockUpdateIntervalMinutes(it.toInt()) },
                valueRange = 1f..5f,
                steps = 3
            )

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Notifications")
                Switch(checked = notificationsEnabled, onCheckedChange = { viewModel.toggleNotifications() })
            }
        }
    }
}
