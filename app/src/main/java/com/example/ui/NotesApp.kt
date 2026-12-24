package com.example.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import android.media.MediaPlayer
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
fun getAnnotatedString(text: String, query: String, highlightColor: Color): AnnotatedString {
    return buildAnnotatedString {
        if (query.isBlank()) {
            append(text)
        } else {
            var start = 0
            while (start < text.length) {
                val index = text.indexOf(query, start, ignoreCase = true)
                if (index == -1) {
                    append(text.substring(start))
                    break
                }
                append(text.substring(start, index))
                withStyle(SpanStyle(background = highlightColor)) {
                    append(text.substring(index, index + query.length))
                }
                start = index + query.length
            }
        }
    }
}

@Composable
fun getNoteColor(index: Int, isDark: Boolean): Color {
    val l = listOf(Color(0xFFFFF9C4), Color(0xFFFFE0B2), Color(0xFFF8BBD0), Color(0xFFE1BEE7), Color(0xFFC8E6C9), Color(0xFFB3E5FC))
    val d = listOf(Color(0xFF332F02), Color(0xFF3E2723), Color(0xFF4A148C), Color(0xFF1B5E20), Color(0xFF0D47A1), Color(0xFF006064))
    val raw = if (isDark) d.getOrElse(index) { Color(0xFF212121) } else l.getOrElse(index) { Color(0xFFF5F5F5) }
    return raw.copy(alpha = if (isDark) 0.65f else 0.8f)
}

@Composable
fun isSystemInDarkThemeCustom(): Boolean = isSystemInDarkTheme()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesApp(viewModel: NotesViewModel, modifier: Modifier = Modifier) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val themeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkThemeCustom()
    val isDark = when(themeMode) {
        1 -> true
        2 -> false
        else -> systemDark
    }

    com.example.ui.theme.GlassBackground(isDark = isDark) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentScreen,
                modifier = Modifier.fillMaxSize(),
                label = "ScreenTransition",
                transitionSpec = {
                    (fadeIn(animationSpec = tween(500, easing = EaseInOutBack)) + 
                     scaleIn(initialScale = 0.9f, animationSpec = tween(500, easing = EaseInOutBack)))
                    .togetherWith(fadeOut(animationSpec = tween(400)) + scaleOut(targetScale = 1.1f, animationSpec = tween(400)))
                }
            ) { screen ->
                when (screen) {
                    is NotesViewModel.Screen.NotesList -> NotesListScreen(viewModel, isDark)
                    is NotesViewModel.Screen.NoteEdit -> NoteEditScreen(viewModel, isDark)
                    is NotesViewModel.Screen.ChatPinSetup -> ChatPinSetupScreen(viewModel)
                    is NotesViewModel.Screen.ChatPinEntry -> ChatPinEntryScreen(viewModel)
                    is NotesViewModel.Screen.ChatRegistration -> ChatRegistrationScreen(viewModel)
                    is NotesViewModel.Screen.ChatView -> ChatViewScreen(viewModel)
                    is NotesViewModel.Screen.ChatMediaGallery -> ChatMediaGalleryScreen(viewModel)
                    is NotesViewModel.Screen.Settings -> SettingsScreen(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(viewModel: NotesViewModel, isDark: Boolean) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val hasNewMessages by viewModel.hasNewMessages.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val bulbSeconds by viewModel.bulbLongPressSeconds.collectAsStateWithLifecycle()
    
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.performRobustSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredNotes = notes.filter {
        it.title.contains(searchQuery, ignoreCase = true) || it.content.contains(searchQuery, ignoreCase = true)
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
            Surface(
                color = Color.Transparent,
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
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        
                        Box(contentAlignment = Alignment.Center) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(44.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                            }
                            
                            var isPressingProfile by remember { mutableStateOf(false) }
                            val profileScope = rememberCoroutineScope()

                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .pointerInput(bulbSeconds) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                isPressingProfile = true
                                                var isCanceled = false
                                                val job = profileScope.launch {
                                                    delay(bulbSeconds * 1000L)
                                                    if (!isCanceled) {
                                                        viewModel.navigateToChat()
                                                    }
                                                }
                                                val up = waitForUpOrCancellation()
                                                isCanceled = true
                                                job.cancel()
                                                isPressingProfile = false
                                            }
                                        }
                                    },
                                shape = CircleShape,
                                color = if (isPressingProfile) MaterialTheme.colorScheme.primaryContainer 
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
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.5f else 0.7f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.5f)),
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
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Icon(Icons.Default.Add, "Add Note", modifier = Modifier.size(36.dp))
            }
        }
    ) { p ->
        Box(modifier = Modifier.fillMaxSize().padding(p)) {
            if (filteredNotes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 140.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    var isPressingCenterBulb by remember { mutableStateOf(false) }
                    val centerScope = rememberCoroutineScope()

                    Icon(
                        Icons.Outlined.Lightbulb, 
                        null, 
                        modifier = Modifier
                            .size(100.dp)
                            .alpha(if (isPressingCenterBulb) 0.9f else 0.4f)
                            .pointerInput(bulbSeconds) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        isPressingCenterBulb = true
                                        var isCanceled = false
                                        val job = centerScope.launch {
                                            delay(bulbSeconds * 1000L)
                                            if (!isCanceled) {
                                                viewModel.navigateToChat()
                                            }
                                        }
                                        val up = waitForUpOrCancellation()
                                        isCanceled = true
                                        job.cancel()
                                        isPressingCenterBulb = false
                                    }
                                }
                            },
                        tint = if (isPressingCenterBulb) Color(0xFFFFD700) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "No notes or lists found", 
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 100.dp, start = 16.dp, end = 16.dp, top = 16.dp),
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(note: Note, isDark: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val cardColor = getNoteColor(note.color, isDark)
    val onCardColor = if (isDark) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.8f)
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge) 
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onDelete() }
            ),
        color = if (isDark) cardColor.copy(alpha = 0.85f) else cardColor.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.55f)),
        shadowElevation = 8.dp,
        tonalElevation = 4.dp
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

                if (note.isChecklist) {
                    val items = ChecklistItem.parseList(note.checklistJson)
                    val doneCount = items.count { it.isDone }
                    val totalCount = items.size
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Default.FormatListBulleted, null, modifier = Modifier.size(16.dp), tint = onCardColor.copy(alpha = 0.6f))
                        Spacer(Modifier.width(4.dp))
                        Text("$doneCount/$totalCount completed", style = MaterialTheme.typography.labelSmall, color = onCardColor.copy(alpha = 0.6f))
                    }
                    Spacer(Modifier.height(8.dp))
                    items.take(4).forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Icon(
                                if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                null,
                                modifier = Modifier.size(14.dp),
                                tint = if (item.isDone) MaterialTheme.colorScheme.primary else onCardColor.copy(alpha = 0.5f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                item.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isDone) onCardColor.copy(alpha = 0.4f) else onCardColor.copy(alpha = 0.8f),
                                textDecoration = if (item.isDone) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onCardColor.copy(alpha = 0.7f),
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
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
    var isChecklist by remember { mutableStateOf(note?.isChecklist ?: false) }
    var checklistItems by remember { mutableStateOf(ChecklistItem.parseList(note?.checklistJson ?: "[]")) }
    var newItemText by remember { mutableStateOf("") }

    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text(if (id == null) "New Entry" else "Edit") }, 
                navigationIcon = { 
                    IconButton(onClick = { 
                        viewModel.saveNote(
                            title = t, 
                            content = c, 
                            colorIndex = note?.color ?: 0, 
                            isPinned = note?.isPinned ?: false,
                            isChecklist = isChecklist,
                            checklistJson = ChecklistItem.toJsonArray(checklistItems)
                        ) 
                    }) { 
                        Icon(Icons.AutoMirrored.Default.ArrowBack, null) 
                    } 
                },
                actions = {
                    TextButton(onClick = {
                        viewModel.saveNote(
                            title = t, 
                            content = c, 
                            colorIndex = note?.color ?: 0, 
                            isPinned = note?.isPinned ?: false,
                            isChecklist = isChecklist,
                            checklistJson = ChecklistItem.toJsonArray(checklistItems)
                        )
                    }) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            ) 
        }
    ) { p ->
        Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                FilterChip(
                    selected = !isChecklist,
                    onClick = { isChecklist = false },
                    label = { Text("Text Note") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Default.Notes, null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = isChecklist,
                    onClick = { isChecklist = true },
                    label = { Text("To-Do List") },
                    leadingIcon = { Icon(Icons.Default.FormatListBulleted, null, modifier = Modifier.size(16.dp)) }
                )
            }

            OutlinedTextField(
                value = t,
                onValueChange = { t = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(16.dp))

            if (!isChecklist) {
                OutlinedTextField(
                    value = c,
                    onValueChange = { c = it },
                    label = { Text("Content") },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            } else {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text("Checklist Items", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))

                    checklistItems.forEachIndexed { index, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = { checked ->
                                    checklistItems = checklistItems.toMutableList().apply {
                                        this[index] = item.copy(isDone = checked)
                                    }
                                }
                            )
                            OutlinedTextField(
                                value = item.text,
                                onValueChange = { updated ->
                                    checklistItems = checklistItems.toMutableList().apply {
                                        this[index] = item.copy(text = updated)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    textDecoration = if (item.isDone) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None
                                )
                            )
                            IconButton(onClick = {
                                checklistItems = checklistItems.toMutableList().apply { removeAt(index) }
                            }) {
                                Icon(Icons.Default.Close, "Delete Item", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newItemText,
                            onValueChange = { newItemText = it },
                            placeholder = { Text("Add new to-do item...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (newItemText.isNotBlank()) {
                                    checklistItems = checklistItems + ChecklistItem(text = newItemText.trim())
                                    newItemText = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, "Add Item", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatPinSetupScreen(v: NotesViewModel) {
    var p by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    
    val title = if (step == 1) "Create Chat PIN" else "Confirm PIN"
    val subtitle = if (step == 1) "Choose a 4-digit code for your chats" else "Enter the code again to verify"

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
        title = "Entry",
        subtitle = "Enter your PIN to access vault",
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
        
        Text(title, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle, 
            style = MaterialTheme.typography.bodyLarge, 
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontWeight = FontWeight.Medium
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
                else -> Text(key, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
        }
    }
}


@Composable
fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    val dotAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600), repeatMode = RepeatMode.Reverse),
        label = "dot1"
    )
    val dotAlpha2 by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 200), repeatMode = RepeatMode.Reverse),
        label = "dot2"
    )
    val dotAlpha3 by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 400), repeatMode = RepeatMode.Reverse),
        label = "dot3"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("typing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(2.dp))
        Box(Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = dotAlpha1)))
        Spacer(Modifier.width(2.dp))
        Box(Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = dotAlpha2)))
        Spacer(Modifier.width(2.dp))
        Box(Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = dotAlpha3)))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatViewScreen(viewModel: NotesViewModel) {
    val isDark = isSystemInDarkTheme()
    val messages by viewModel.filteredChatMessages.collectAsStateWithLifecycle()
    val presence by viewModel.otherUserPresenceData.collectAsStateWithLifecycle()
    val isDecoyMode by viewModel.isDecoyMode.collectAsStateWithLifecycle()
    val otherUserAlias by viewModel.otherUserAlias.collectAsStateWithLifecycle()
    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val wallpaperIndex by viewModel.chatWallpaper.collectAsStateWithLifecycle()
    val draft by viewModel.chatInputDraft.collectAsStateWithLifecycle()
    val searchQuery by viewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isReviewing by viewModel.isReviewingAudio.collectAsStateWithLifecycle()
    val recordingDuration by viewModel.recordingDuration.collectAsStateWithLifecycle()
    val chatFontSize by viewModel.chatFontSize.collectAsStateWithLifecycle()
    val chatIsBold by viewModel.chatIsBold.collectAsStateWithLifecycle()
    val chatIsItalic by viewModel.chatIsItalic.collectAsStateWithLifecycle()
    val selectedAttachment by viewModel.selectedAttachmentPath.collectAsStateWithLifecycle()
    val editingMessage by viewModel.editingMessage.collectAsStateWithLifecycle()
    val replyingToMessage by viewModel.replyingToMessage.collectAsStateWithLifecycle()
    val chatSearchIndices by viewModel.chatSearchIndices.collectAsStateWithLifecycle()
    val currentSearchIndex by viewModel.currentSearchIndex.collectAsStateWithLifecycle()
    
    var isSearchVisible by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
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
    val inputText = rememberTextFieldState(draft)
    val listState = rememberLazyListState()
    val isKeyboardOpen = WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp

    LaunchedEffect(Unit) { if (inputText.text.isEmpty() && draft.isNotEmpty()) inputText.setTextAndPlaceCursorAtEnd(draft) }
    LaunchedEffect(inputText.text) { viewModel.updateChatInputDraft(inputText.text.toString()); viewModel.setLocalTyping(inputText.text.isNotEmpty()) }
    val visibleMessages = if (isDecoyMode) emptyList() else messages
    var showVaultSwitcherDialog by remember { mutableStateOf(false) }
    var showNewVaultDialog by remember { mutableStateOf(false) }
    val savedVaults by viewModel.savedVaults.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()

    if (showVaultSwitcherDialog) {
        Dialog(onDismissRequest = { showVaultSwitcherDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) Color(0xFF1E1F2B) else Color.White,
                border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                tonalElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Vaults & Rooms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showVaultSwitcherDialog = false }) {
                            Icon(Icons.Default.Close, null)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().sizeIn(maxHeight = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedVaults) { vault ->
                            val isSelected = vault.roomId == activeRoomId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.White.copy(0.08f),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, Color.White.copy(0.1f)),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.switchActiveVault(vault)
                                    showVaultSwitcherDialog = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vault.roomId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Alias: ${vault.alias}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isSelected) {
                                            Icon(Icons.Default.CheckCircle, "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        IconButton(onClick = { viewModel.deleteVault(vault.roomId) }) {
                                            Icon(Icons.Default.DeleteOutline, "Remove Vault", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            showVaultSwitcherDialog = false
                            showNewVaultDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Join / Create New Room")
                    }
                }
            }
        }
    }

    if (showNewVaultDialog) {
        var newRoomInput by remember { mutableStateOf("") }
        var newAliasInput by remember { mutableStateOf(viewModel.getChatUsername()) }

        AlertDialog(
            onDismissRequest = { showNewVaultDialog = false },
            title = { Text("Join / Create Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newAliasInput,
                        onValueChange = { newAliasInput = it },
                        label = { Text("Agent Alias") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newRoomInput,
                        onValueChange = { newRoomInput = it },
                        label = { Text("Vault ID") },
                        placeholder = { Text("e.g. ROOM-X1Y2Z3") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                newRoomInput = "ROOM-${java.util.UUID.randomUUID().toString().substring(0, 6).uppercase()}"
                            }) {
                                Icon(Icons.Default.Refresh, "Generate ID")
                            }
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newRoomInput.isNotBlank() && newAliasInput.isNotBlank()) {
                            viewModel.saveVault(newRoomInput, newAliasInput, newRoomInput)
                            showNewVaultDialog = false
                        }
                    },
                    enabled = newRoomInput.isNotBlank() && newAliasInput.isNotBlank()
                ) {
                    Text("Join Vault")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewVaultDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LaunchedEffect(visibleMessages.size, isKeyboardOpen) { 
        if (visibleMessages.isNotEmpty()) { 
            // Use scrollToItem instead of animateScrollToItem for instant positioning without visible scrolling
            if (isKeyboardOpen) delay(300)
            listState.scrollToItem(visibleMessages.size - 1) 
            viewModel.markMessagesAsRead()
        } 
    }

    LaunchedEffect(currentSearchIndex, chatSearchIndices) {
        if (currentSearchIndex >= 0 && currentSearchIndex < chatSearchIndices.size) {
            val targetIndex = chatSearchIndices[currentSearchIndex]
            listState.animateScrollToItem(targetIndex)
        }
    }
    
    // When editing starts, populate text field
    LaunchedEffect(editingMessage) {
        editingMessage?.let {
            inputText.setTextAndPlaceCursorAtEnd(it.messageText)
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
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black.copy(alpha = 0.95f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ZoomablePagerImage(
                        model = previewImageUri,
                        contentDescription = "Preview Image",
                        modifier = Modifier.fillMaxSize()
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
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        val displayName = when {
                            isDecoyMode -> "Team Discussion"
                            otherUserAlias.isNotBlank() -> otherUserAlias
                            else -> presence?.userId?.uppercase() ?: "Team Discussion"
                        }
                        val currentRoomId = viewModel.getChatRoomId()
                        val isRagUser = viewModel.getChatUsername().trim().equals("RAG", ignoreCase = true)

                        if (isRagUser) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                // Line 1: User Name (clicks -> Media Gallery) + Vault Badge Chip (clicks -> Vault Switcher)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        displayName, 
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.navigateToMediaGallery() }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        modifier = Modifier.clickable { showVaultSwitcherDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                currentRoomId, 
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Icon(Icons.Default.ArrowDropDown, "Switch Vault", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }

                                // Line 2: Presence Status / Last Seen
                                if (presence != null && !isDecoyMode) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (presence!!.isOnline) Color(0xFF4CAF50) else Color.Gray))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val statusText = when {
                                            presence!!.isTyping -> "" // Handled by TypingIndicator below
                                            presence!!.isOnline -> "Online"
                                            presence!!.lastSeenAt != null -> {
                                                val date = Date(presence!!.lastSeenAt!!)
                                                val sameDay = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(date) == SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                                val format = if (sameDay) "hh:mm a" else "MMM d, hh:mm a"
                                                "Last seen at ${SimpleDateFormat(format, Locale.getDefault()).format(date)}"
                                            }
                                            else -> "offline"
                                        }
                                        if (presence!!.isTyping) {
                                            TypingIndicator()
                                        } else {
                                            Text(
                                                statusText, 
                                                style = MaterialTheme.typography.labelMedium, 
                                                color = if (presence!!.isOnline) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Non-RAG Users: Big Bold Room Name Banner (clicks -> Media Gallery)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.navigateToMediaGallery() }
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    displayName, 
                                    style = MaterialTheme.typography.headlineMedium, 
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (presence != null && !isDecoyMode) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 1.dp)
                                    ) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (presence!!.isOnline) Color(0xFF4CAF50) else Color.Gray))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val statusText = when {
                                            presence!!.isTyping -> "" // Handled by TypingIndicator below
                                            presence!!.isOnline -> "Online"
                                            presence!!.lastSeenAt != null -> {
                                                val date = Date(presence!!.lastSeenAt!!)
                                                val sameDay = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(date) == SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                                val format = if (sameDay) "hh:mm a" else "MMM d, hh:mm a"
                                                "Last seen at ${SimpleDateFormat(format, Locale.getDefault()).format(date)}"
                                            }
                                            else -> "offline"
                                        }
                                        if (presence!!.isTyping) {
                                            TypingIndicator()
                                        } else {
                                            Text(
                                                statusText, 
                                                style = MaterialTheme.typography.labelMedium, 
                                                color = if (presence!!.isOnline) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    navigationIcon = { IconButton(onClick = { viewModel.navigateToNotesList() }) { Icon(Icons.AutoMirrored.Default.ArrowBack, null) } },
                    actions = { 
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.Menu, "Menu")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isSearchVisible) "Hide Search" else "Search") },
                                    onClick = { 
                                        isSearchVisible = !isSearchVisible
                                        showMenu = false 
                                    },
                                    leadingIcon = { Icon(if (isSearchVisible) Icons.Default.Close else Icons.Default.Search, null) }
                                )
                                val isRagUser = viewModel.getChatUsername().trim().equals("RAG", ignoreCase = true)
                                DropdownMenuItem(
                                    text = { Text("Shared Media Gallery") },
                                    onClick = { 
                                        viewModel.navigateToMediaGallery()
                                        showMenu = false 
                                    },
                                    leadingIcon = { Icon(Icons.Default.PermMedia, null) }
                                )
                                if (isRagUser) {
                                    DropdownMenuItem(
                                        text = { Text("Switch Room / Vault") },
                                        onClick = { 
                                            showVaultSwitcherDialog = true
                                            showMenu = false 
                                        },
                                        leadingIcon = { Icon(Icons.Default.SwapHoriz, null) }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    onClick = { 
                                        viewModel.navigateToSettings()
                                        showMenu = false 
                                    },
                                    leadingIcon = { Icon(Icons.Default.Settings, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear History") },
                                    onClick = { 
                                        viewModel.clearChatHistory()
                                        showMenu = false 
                                    },
                                    leadingIcon = { Icon(Icons.Default.DeleteSweep, null) }
                                )
                                if (isRagUser) {
                                    DropdownMenuItem(
                                        text = { Text("Exit / Switch Room") },
                                        onClick = { 
                                            viewModel.exitRoom()
                                            showMenu = false 
                                        },
                                        leadingIcon = { Icon(Icons.Default.ExitToApp, null) }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = if (isDark) Color(0xFF0F0F14).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.5f))
                )
                if (isSearchVisible && !isDecoyMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.updateChatSearchQuery(it) },
                                placeholder = { Text("Search messages...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateChatSearchQuery("") }) {
                                            Icon(Icons.Default.Clear, null)
                                        }
                                    }
                                }
                            )
                            if (searchQuery.isNotEmpty() && chatSearchIndices.isNotEmpty()) {
                                Text(
                                    "${currentSearchIndex + 1}/${chatSearchIndices.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(onClick = { viewModel.navigateSearch(false) }) {
                                    Icon(Icons.Default.KeyboardArrowUp, "Previous")
                                }
                                IconButton(onClick = { viewModel.navigateSearch(true) }) {
                                    Icon(Icons.Default.KeyboardArrowDown, "Next")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { p ->
        Box(modifier = Modifier.fillMaxSize().padding(p)) {
            val isDark = isSystemInDarkTheme()
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                    items(visibleMessages, key = { it.firestoreDocumentName }) { msg -> 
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
                                searchQuery = searchQuery,
                                onImageClick = { path -> previewImageUri = path },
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
                            IconButton(onClick = { viewModel.cancelEditing(); inputText.setTextAndPlaceCursorAtEnd("") }, modifier = Modifier.size(24.dp)) {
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
                    Column {
                        val suggestions = viewModel.getWordSuggestions(inputText.text.toString())
                        if (suggestions.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(suggestions) { word ->
                                    SuggestionChip(
                                        onClick = { 
                                            val currentText = inputText.text.toString()
                                            val newText = viewModel.applyWordSuggestion(currentText, word)
                                            inputText.setTextAndPlaceCursorAtEnd(newText)
                                        },
                                        label = { Text(word) },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                }
                            }
                        }

                        if (isRecording || isReviewing) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (isRecording) Color.Red else Color.Gray)
                                        .padding(4.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                val mins = (recordingDuration / 1000) / 60
                                val secs = (recordingDuration / 1000) % 60
                                Text(
                                    String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(if (isRecording) "Recording..." else "Voice Ready", style = MaterialTheme.typography.bodyMedium)
                            }
                            
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { viewModel.discardRecording() }) {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                }
                                if (isRecording) {
                                    IconButton(onClick = { viewModel.stopRecording() }) {
                                        Icon(Icons.Default.Stop, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                } else {
                                    IconButton(onClick = { viewModel.sendRecordedAudio() }) {
                                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showAttachmentMenu = true }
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
                                            viewModel.isLaunchingExternalActivity = true
                                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                                val uri = viewModel.getCameraImageUri()
                                                capturedImageUri = uri
                                                cameraLauncher.launch(uri)
                                            } else {
                                                permissionLauncher.launch(android.Manifest.permission.CAMERA)
                                            }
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

                            BasicTextField(
                                state = inputText,
                                modifier = Modifier
                                    .weight(1f)
                                    .contentReceiver { transferableContent ->
                                        val clipData = transferableContent.clipEntry.clipData
                                        var handled = false
                                        for (i in 0 until clipData.itemCount) {
                                            val item = clipData.getItemAt(i)
                                            val uri = item.uri
                                            if (uri != null) {
                                                viewModel.handleSelectedImageUri(uri)
                                                handled = true
                                            }
                                        }
                                        if (handled) null else transferableContent
                                    },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    keyboardType = KeyboardType.Text
                                ),
                                textStyle = chatTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorator = { innerTextField: @Composable () -> Unit ->
                                    OutlinedTextFieldDefaults.DecorationBox(
                                        value = inputText.text.toString(),
                                        innerTextField = innerTextField,
                                        enabled = true,
                                        singleLine = false,
                                        visualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
                                        interactionSource = remember { MutableInteractionSource() },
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
                                        container = {
                                            OutlinedTextFieldDefaults.Container(
                                                enabled = true,
                                                isError = false,
                                                interactionSource = remember { MutableInteractionSource() },
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color.Transparent,
                                                    unfocusedBorderColor = Color.Transparent,
                                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                ),
                                                shape = RoundedCornerShape(28.dp),
                                            )
                                        }
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            if (inputText.text.isBlank() && selectedAttachment == null) {
                                var hasMicPermission by remember { 
                                    mutableStateOf(
                                        androidx.core.content.ContextCompat.checkSelfPermission(
                                            context, 
                                            Manifest.permission.RECORD_AUDIO
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) 
                                }
                                val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                                    hasMicPermission = isGranted
                                    if (!isGranted) Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .align(Alignment.CenterVertically)
                                        .clip(CircleShape)
                                        .background(if (hasMicPermission) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                        .pointerInput(Unit) { // Use Unit key to ensure listener isn't reset
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    if (hasMicPermission) {
                                                        viewModel.startRecording()
                                                        // Wait for the release event explicitly
                                                        val up = waitForUpOrCancellation()
                                                        viewModel.stopRecording()
                                                    } else {
                                                        // If no permission, treat as a simple click
                                                        waitForUpOrCancellation()
                                                        viewModel.isLaunchingExternalActivity = true
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Mic, 
                                        null, 
                                        modifier = Modifier.size(20.dp),
                                        tint = if (hasMicPermission) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                            } else {
                                FloatingActionButton(
                                    onClick = { 
                                        if (editingMessage != null) {
                                            viewModel.updateChatMessage(editingMessage!!, inputText.text.toString())
                                            inputText.setTextAndPlaceCursorAtEnd("")
                                        } else if (inputText.text.isNotBlank() || selectedAttachment != null) { 
                                            viewModel.sendChatMessage(inputText.text.toString())
                                            inputText.setTextAndPlaceCursorAtEnd("") 
                                        } 
                                    },
                                    modifier = Modifier.size(48.dp).align(Alignment.CenterVertically),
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
        }
    }
}

    if (showEmojiPicker) {
        EmojiPickerBottomSheet(
            onEmojiSelected = { path ->
                val newText = inputText.text.toString() + path
                inputText.setTextAndPlaceCursorAtEnd(newText)
            },
            onDismiss = { showEmojiPicker = false }
        )
    }
}

@Composable
fun AudioPlayer(path: String, isDark: Boolean) {
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var duration by remember { mutableStateOf(1) }
    val mediaPlayer = remember { android.media.MediaPlayer() }

    DisposableEffect(path) {
        try {
            mediaPlayer.setDataSource(path)
            mediaPlayer.prepare()
            duration = mediaPlayer.duration
            mediaPlayer.setOnCompletionListener { isPlaying = false; progress = 0f }
        } catch (e: Exception) {}
        onDispose { mediaPlayer.release() }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                progress = mediaPlayer.currentPosition.toFloat() / duration
                delay(100)
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(if (isDark) Color.White.copy(0.1f) else Color.Black.copy(0.05f), RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        IconButton(onClick = {
            if (isPlaying) {
                mediaPlayer.pause()
                isPlaying = false
            } else {
                mediaPlayer.start()
                isPlaying = true
            }
        }) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                null,
                tint = if (isDark) Color.White else Color.Black
            )
        }
        
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.weight(1f).height(4.dp),
            color = if (isDark) Color.White else Color.Black,
            trackColor = if (isDark) Color.White.copy(0.2f) else Color.Black.copy(0.1f)
        )
        
        Text(
            String.format(Locale.getDefault(), "%02d:%02d", (duration / 1000) / 60, (duration / 1000) % 60),
            style = MaterialTheme.typography.labelSmall,
            color = if (isDark) Color.White.copy(0.7f) else Color.Black.copy(0.7f),
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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

@Composable
fun ClickableMessageText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    isDeleted: Boolean,
    searchQuery: String,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val linkColor = if (color == Color.White) Color(0xFF80DEEA) else Color(0xFF0091EA)

    val annotatedString = remember(text, searchQuery, color) {
        buildAnnotatedString {
            val urlPattern = java.util.regex.Pattern.compile(
                "(?:https?://|www\\.)[a-zA-Z0-9.\\-_~:/?#\\[\\]@!$&'()*+,;=%]+",
                java.util.regex.Pattern.CASE_INSENSITIVE
            )
            val matcher = urlPattern.matcher(text)
            var lastIndex = 0

            while (matcher.find()) {
                val start = matcher.start()
                val end = matcher.end()

                if (start > lastIndex) {
                    append(text.substring(lastIndex, start))
                }

                val rawUrl = text.substring(start, end)
                val fullUrl = if (rawUrl.startsWith("www.", ignoreCase = true)) "https://$rawUrl" else rawUrl

                pushStringAnnotation(tag = "URL", annotation = fullUrl)
                withStyle(
                    style = SpanStyle(
                        color = linkColor,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(rawUrl)
                }
                pop()

                lastIndex = end
            }

            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    if (isDeleted || searchQuery.isNotBlank()) {
        val displayedAnnotated = if (isDeleted) AnnotatedString(text) 
        else getAnnotatedString(text, searchQuery, Color.Yellow.copy(alpha = 0.5f))
        
        Text(
            text = displayedAnnotated,
            style = if (isDeleted) style.copy(fontStyle = FontStyle.Italic, color = color) else style.copy(color = color),
            modifier = modifier
        )
    } else {
        @Suppress("DEPRECATION")
        androidx.compose.foundation.text.ClickableText(
            text = annotatedString,
            style = style.copy(color = color),
            modifier = modifier,
            onClick = { offset ->
                annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                    .firstOrNull()?.let { annotationItem ->
                        try {
                            uriHandler.openUri(annotationItem.item)
                        } catch (e: Exception) {
                            android.util.Log.e("ClickableText", "Failed to open link", e)
                        }
                    }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    message: ChatMessage, 
    viewModel: NotesViewModel, 
    textStyle: androidx.compose.ui.text.TextStyle, 
    searchQuery: String = "",
    onImageClick: (String) -> Unit,
    onClick: () -> Unit
) {
    val otherBubbleColorLong by viewModel.otherUserBubbleColor.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkTheme()
    val alignment = if (message.isFromUser) Alignment.End else Alignment.Start
    
    val containerColor = if (message.isFromUser) {
        if (isDark) Color(0xFF6750A4).copy(alpha = 0.85f) 
        else Color(0xFF6750A4).copy(alpha = 0.92f)
    } else {
        if (isDark) Color(0xFF2A2B36).copy(alpha = 0.75f) 
        else Color(0xFFEFEFF8).copy(alpha = 0.90f)
    }
    val contentColor = if (message.isFromUser) {
        Color.White
    } else {
        if (isDark) Color.White.copy(alpha = 0.95f) else Color(0xFF151520)
    }
    val bubbleBorder = BorderStroke(
        1.dp, 
        if (message.isFromUser) Color.White.copy(alpha = if (isDark) 0.35f else 0.6f) 
        else Color.White.copy(alpha = if (isDark) 0.2f else 0.55f)
    )
    
    val bubbleShape = if (message.isFromUser) 
        RoundedCornerShape(24.dp, 24.dp, 4.dp, 24.dp) 
    else 
        RoundedCornerShape(24.dp, 24.dp, 24.dp, 4.dp)
    
    val isDeleted = message.isDeleted
    var showActionMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showActionMenu) {
        Dialog(onDismissRequest = { showActionMenu = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // Reaction Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "💯", "👏", "🎉", "👀")) { emoji ->
                            Text(
                                emoji,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { 
                                        viewModel.addReaction(message, emoji)
                                        showActionMenu = false
                                    }
                                    .padding(8.dp),
                                fontSize = 24.sp
                            )
                        }
                    }
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    
                    // Action List
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = { 
                                showActionMenu = false
                                showDeleteDialog = true 
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(12.dp))
                                Text("Delete Message", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        
                        if (message.messageText.isNotBlank() && !isDeleted && message.audioPath == null) {
                            val clipboardManager = LocalClipboardManager.current
                            TextButton(
                                onClick = { 
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(message.messageText))
                                    showActionMenu = false 
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ContentCopy, null)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Copy Text")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
            color = if (isDeleted) containerColor.copy(alpha = 0.4f) else containerColor, 
            shape = bubbleShape, 
            border = bubbleBorder,
            shadowElevation = 4.dp,
            modifier = Modifier.combinedClickable(
                enabled = !isDeleted,
                onClick = { onClick() },
                onLongClick = { showActionMenu = true }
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
                if (message.audioPath != null && !isDeleted) {
                    AudioPlayer(message.audioPath, true)
                }
                val displayedText = if (isDeleted) "🚫 This message was deleted" else message.messageText
                val finalTextColor = if (isDeleted) contentColor.copy(alpha = 0.5f) else contentColor

                ClickableMessageText(
                    text = displayedText,
                    style = if (isDeleted) textStyle.copy(fontStyle = FontStyle.Italic, color = finalTextColor) else textStyle.copy(color = finalTextColor),
                    color = finalTextColor,
                    isDeleted = isDeleted,
                    searchQuery = searchQuery,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                
                // Reaction Badges
                if (message.reactions != null && !isDeleted) {
                    val reactionsMap = try { JSONObject(message.reactions) } catch(e: Exception) { null }
                    if (reactionsMap != null && reactionsMap.length() > 0) {
                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val keys = reactionsMap.keys()
                            while (keys.hasNext()) {
                                val key = keys.next()
                                val emoji = reactionsMap.getString(key)
                                Surface(
                                    color = Color.White.copy(0.2f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        emoji,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.align(Alignment.End)) {
                    if (message.isEdited && !isDeleted) {
                        Text(
                            "edited", 
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp, 
                                fontStyle = FontStyle.Italic, 
                                fontWeight = FontWeight.Bold
                            ), 
                            color = contentColor.copy(alpha = 0.9f), 
                            modifier = Modifier.padding(end = 6.dp)
                        )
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
fun ZoomablePagerImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        if (scale == 1f) {
            offset = androidx.compose.ui.geometry.Offset.Zero
        } else {
            offset += offsetChange
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale > 1f) 1f else 2.5f
                        offset = androidx.compose.ui.geometry.Offset.Zero
                    },
                    onTap = { onTap?.invoke() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .transformable(state = transformState),
            contentScale = ContentScale.Fit
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatMediaGalleryScreen(viewModel: NotesViewModel) {
    val mediaMessages by viewModel.chatMediaMessages.collectAsStateWithLifecycle()
    var selectedImageIndex by remember { mutableStateOf<Int?>(null) }
    
    var selectedMessages by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedMessages.isNotEmpty()

    if (selectedImageIndex != null && selectedImageIndex!! in mediaMessages.indices) {
        val initialPage = selectedImageIndex!!
        val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = initialPage, pageCount = { mediaMessages.size })
        val coroutineScope = rememberCoroutineScope()

        Dialog(
            onDismissRequest = { selectedImageIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black.copy(alpha = 0.95f)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val msg = mediaMessages.getOrNull(page)
                        val imageModel = msg?.imagePath ?: msg?.audioPath
                        ZoomablePagerImage(
                            model = imageModel,
                            contentDescription = "Media ${page + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Top Bar overlay with Counter and Close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${pagerState.currentPage + 1} / ${mediaMessages.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { selectedImageIndex = null }) {
                            Icon(Icons.Default.Close, "Close", tint = Color.White)
                        }
                    }

                    // Left Navigation Arrow
                    if (pagerState.currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Default.KeyboardArrowLeft, "Previous", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }

                    // Right Navigation Arrow
                    if (pagerState.currentPage < mediaMessages.size - 1) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Default.KeyboardArrowRight, "Next", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    if (isSelectionMode) {
                        Text("${selectedMessages.size} selected")
                    } else {
                        Text("Shared Media", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { 
                        if (isSelectionMode) selectedMessages = emptySet()
                        else viewModel.navigateToChatDirectly() 
                    }) {
                        Icon(if (isSelectionMode) Icons.Default.Close else Icons.AutoMirrored.Default.ArrowBack, null)
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(onClick = { 
                            if (selectedMessages.size == mediaMessages.size) selectedMessages = emptySet()
                            else selectedMessages = mediaMessages.map { it.firestoreDocumentName }.toSet()
                        }) {
                            Icon(if (selectedMessages.size == mediaMessages.size) Icons.Default.Deselect else Icons.Default.SelectAll, "Select All")
                        }
                        IconButton(onClick = { 
                            val toDelete = mediaMessages.filter { selectedMessages.contains(it.firestoreDocumentName) }
                            viewModel.deleteChatMessages(toDelete, false)
                            selectedMessages = emptySet()
                        }) {
                            Icon(Icons.Default.Delete, "Delete")
                        }
                    }
                }
            )
        }
    ) { p ->
        if (mediaMessages.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("No media found in this chat", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().padding(p),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(mediaMessages, key = { it.firestoreDocumentName }) { msg ->
                    val isSelected = selectedMessages.contains(msg.firestoreDocumentName)
                    
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .combinedClickable(
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedMessages = if (isSelected) selectedMessages - msg.firestoreDocumentName
                                                          else selectedMessages + msg.firestoreDocumentName
                                    } else {
                                        val idx = mediaMessages.indexOf(msg)
                                        if (idx != -1) selectedImageIndex = idx
                                    }
                                },
                                onLongClick = {
                                    if (!isSelectionMode) {
                                        selectedMessages = setOf(msg.firestoreDocumentName)
                                    }
                                }
                            )
                    ) {
                        if (msg.imagePath != null) {
                            AsyncImage(
                                model = msg.imagePath,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = if (isSelected) 0.5f else 1f
                            )
                        } else if (msg.audioPath != null) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Mic, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                        
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRegistrationScreen(v: NotesViewModel) {
    var u by remember { mutableStateOf(v.getChatUsername()) }
    var r by remember { mutableStateOf("") }
    val isDark = isSystemInDarkTheme()
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Decorative background elements
        Canvas(modifier = Modifier.fillMaxSize().alpha(0.1f)) {
            drawCircle(
                color = Color(0xFF6750A4),
                radius = 400f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.1f)
            )
            drawCircle(
                color = Color(0xFF006A60),
                radius = 300f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.4f)
            )
            drawCircle(
                color = Color(0xFFFF8B66),
                radius = 500f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.2f, size.height * 0.9f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon section
            Surface(
                modifier = Modifier.size(120.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.RocketLaunch, 
                        null, 
                        modifier = Modifier.size(60.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            Text(
                "Lounge",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Text(
                "Enter the room to begin your session",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.height(48.dp))

            // Input Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = u,
                        onValueChange = { u = it },
                        label = { Text("Agent Alias") },
                        placeholder = { Text("e.g. Ghost, Viper") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.Face, null) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )

                    OutlinedTextField(
                        value = r,
                        onValueChange = { r = it },
                        label = { Text("Vault ID") },
                        placeholder = { Text("The secret room code") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Default.VpnKey, null) },
                        trailingIcon = {
                            IconButton(onClick = {
                                r = "ROOM-${UUID.randomUUID().toString().substring(0, 6).uppercase()}"
                            }) {
                                Icon(Icons.Default.Refresh, "Generate Room ID")
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
            }

            Spacer(Modifier.height(48.dp))

            Button(
                onClick = { if (u.isNotBlank() && r.isNotBlank()) v.saveChatRegistration(u, r, "", "") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                enabled = u.isNotBlank() && r.isNotBlank()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Join Vault", 
                        style = MaterialTheme.typography.titleLarge, 
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.AutoMirrored.Default.ArrowForward, null)
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            Text(
                "Everything you type stays within the vault.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: NotesViewModel) {
    val context = LocalContext.current
    val chatFontSize by viewModel.chatFontSize.collectAsStateWithLifecycle()
    val chatIsBold by viewModel.chatIsBold.collectAsStateWithLifecycle()
    val chatIsItalic by viewModel.chatIsItalic.collectAsStateWithLifecycle()
    val fingerprintEnabled by viewModel.fingerprintEnabled.collectAsStateWithLifecycle()
    val tiltUnlockEnabled by viewModel.tiltUnlockEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notificationSoundEnabled by viewModel.notificationSoundEnabled.collectAsStateWithLifecycle()
    val notificationVibrateEnabled by viewModel.notificationVibrateEnabled.collectAsStateWithLifecycle()
    val bulbSeconds by viewModel.bulbLongPressSeconds.collectAsStateWithLifecycle()
    val stockMinutes by viewModel.stockUpdateIntervalMinutes.collectAsStateWithLifecycle()
    val otherBubbleColor by viewModel.otherUserBubbleColor.collectAsStateWithLifecycle()
    val wallpaperIndex by viewModel.chatWallpaper.collectAsStateWithLifecycle()
    val otherUserAlias by viewModel.otherUserAlias.collectAsStateWithLifecycle()
    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()

    var aliasInput by remember { mutableStateOf(otherUserAlias) }
    var decoyPinInput by remember { mutableStateOf("") }

    val palette = listOf(
        0xFF333333L, // Default Dark Gray
        0xFF1E88E5L, // Blue
        0xFF43A047L, // Green
        0xFF8E24AAL, // Purple
        0xFFD81B60L, // Pink
        0xFFF4511EL, // Orange
        0xFF00ACC1L, // Teal
        0xFF5D4037L  // Brown
    )

    val textColor = MaterialTheme.colorScheme.onSurface

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = textColor) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateToChatDirectly() }) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, null, tint = textColor)
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.navigateToChatDirectly() }) {
                        Text("Save", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { p ->
        Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("Chat Appearance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            
            Text("Font Size: ${chatFontSize.toInt()}sp", color = textColor)
            Slider(
                value = chatFontSize,
                onValueChange = { viewModel.updateChatFontSize(it) },
                valueRange = 12f..30f,
                steps = 18
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bold Text", color = textColor)
                Switch(checked = chatIsBold, onCheckedChange = { viewModel.toggleChatBold() })
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Italic Text", color = textColor)
                Switch(checked = chatIsItalic, onCheckedChange = { viewModel.toggleChatItalic() })
            }

            Spacer(Modifier.height(16.dp))
            Text("Glass UI Theme Mode", style = MaterialTheme.typography.bodyMedium, color = textColor)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("System Default", "Glass Dark", "Glass Light").forEachIndexed { index, name ->
                    val isSelected = appThemeMode == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.updateAppThemeMode(index) },
                        label = { Text(name) }
                    )
                }
            }
            
            Spacer(Modifier.height(24.dp))
            Text("Access", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            Text("Bulb Long-Press: ${bulbSeconds}s", color = textColor)
            Slider(
                value = bulbSeconds.toFloat(),
                onValueChange = { viewModel.updateBulbLongPressSeconds(it.toInt()) },
                valueRange = 1f..10f,
                steps = 9
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Fingerprint Unlock", color = textColor)
                Switch(checked = fingerprintEnabled, onCheckedChange = { viewModel.toggleFingerprint() })
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Gravity Tilt Unlock", color = textColor)
                Switch(checked = tiltUnlockEnabled, onCheckedChange = { viewModel.toggleTiltUnlock() })
            }
            
            val isRagUser = viewModel.getChatUsername().trim().equals("RAG", ignoreCase = true)
            if (isRagUser) {
                Spacer(Modifier.height(24.dp))
                Text("Room Management", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                Text("Current Vault ID: ${viewModel.getChatRoomId()}", style = MaterialTheme.typography.bodyMedium, color = textColor)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.exitRoom() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ExitToApp, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Exit & Switch Room")
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Google Account Sync", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            var googleAccountInput by remember { mutableStateOf(com.example.data.GoogleDriveSyncService.getConnectedAccount(context) ?: "") }
            OutlinedTextField(
                value = googleAccountInput,
                onValueChange = { googleAccountInput = it; com.example.data.GoogleDriveSyncService.setConnectedAccount(context, it.ifBlank { null }) },
                label = { Text("Connected Google Account") },
                placeholder = { Text("e.g. user@gmail.com") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.CloudSync, null) }
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (googleAccountInput.isNotBlank()) {
                            viewModel.backupNotesToGoogleCloud(context)
                            Toast.makeText(context, "Notes synced to Google Cloud", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please enter Google Account email", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudUpload, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Now")
                }
                OutlinedButton(
                    onClick = {
                        if (googleAccountInput.isNotBlank()) {
                            viewModel.restoreNotesFromGoogleCloud(context)
                            Toast.makeText(context, "Restored notes from Google Cloud", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudDownload, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore")
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Sync Settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            Text("ORCL Refresh Interval: ${stockMinutes} min", color = textColor)
            Slider(
                value = stockMinutes.toFloat(),
                onValueChange = { viewModel.updateStockUpdateIntervalMinutes(it.toInt()) },
                valueRange = 1f..5f,
                steps = 3
            )

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Push Notifications", color = textColor)
                Switch(checked = notificationsEnabled, onCheckedChange = { viewModel.toggleNotifications() })
            }

            if (notificationsEnabled) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Notification Sound (Facebook Pop)", color = textColor)
                    Switch(checked = notificationSoundEnabled, onCheckedChange = { viewModel.toggleNotificationSound() })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Notification Vibration", color = textColor)
                    Switch(checked = notificationVibrateEnabled, onCheckedChange = { viewModel.toggleNotificationVibrate() })
                }

                Spacer(Modifier.height(12.dp))
                val testScope = rememberCoroutineScope()
                OutlinedButton(
                    onClick = {
                        Toast.makeText(context, "Simulating message in 5s... Press Home to go to homescreen!", Toast.LENGTH_LONG).show()
                        testScope.launch {
                            delay(5000L)
                            withContext(Dispatchers.IO) {
                                val db = com.example.data.AppDatabase.getInstance(context)
                                val testMsg = com.example.data.ChatMessage(
                                    firestoreDocumentName = "test_msg_${System.currentTimeMillis()}",
                                    messageText = "Test incoming message",
                                    isFromUser = false,
                                    sender = "System Test",
                                    timestamp = System.currentTimeMillis(),
                                    status = com.example.data.MessageStatus.SENT
                                )
                                db.chatDao().insertMessage(testMsg)
                                NotesViewModel.triggerNotification(context)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Test Notification (5s Delay)")
                }
            }

            if (viewModel.getChatUsername().trim().equals("RAG", ignoreCase = true)) {
                Spacer(Modifier.height(24.dp))
                Text("Express Your Love", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))

                val dailyLoveMessage by viewModel.dailyLoveMessage.collectAsStateWithLifecycle()
                val isGeneratingLoveMessage by viewModel.isGeneratingLoveMessage.collectAsStateWithLifecycle()
                val clipboardManager = LocalClipboardManager.current
                var isTeluguMode by remember { mutableStateOf(true) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Favorite, contentDescription = "Love", tint = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Message for Girlfriend / Wife", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isTeluguMode,
                                onClick = { isTeluguMode = true },
                                label = { Text("Telugu (English Script)") }
                            )
                            FilterChip(
                                selected = !isTeluguMode,
                                onClick = { isTeluguMode = false },
                                label = { Text("English") }
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (dailyLoveMessage.isNotBlank()) {
                            Text(
                                dailyLoveMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(dailyLoveMessage))
                                        Toast.makeText(context, "Love message copied to clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Message")
                                }

                                OutlinedButton(
                                    onClick = { viewModel.generateDailyLoveMessage(context, isTeluguMode) },
                                    enabled = !isGeneratingLoveMessage,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isGeneratingLoveMessage) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("New Message")
                                    }
                                }
                            }
                        } else {
                            Text(
                                "Generate a natural, everyday 3-to-4 sentence message in Telugu (typed in English script) expressing your love and care.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.generateDailyLoveMessage(context, isTeluguMode) },
                                enabled = !isGeneratingLoveMessage,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isGeneratingLoveMessage) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generating...")
                                } else {
                                    Icon(Icons.Default.AutoAwesome, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate Love Message")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Stealth & Personalization", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = aliasInput,
                onValueChange = { aliasInput = it; viewModel.updateOtherUserAlias(it) },
                label = { Text("Other User Nickname") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. Partner, Boss") }
            )

            Spacer(Modifier.height(16.dp))
            Text("Decoy PIN (Opens empty chat)", color = textColor)
            OutlinedTextField(
                value = decoyPinInput,
                onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) decoyPinInput = it },
                label = { Text("Set 4-digit Decoy PIN") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                trailingIcon = {
                    if (decoyPinInput.length == 4) {
                        IconButton(onClick = { 
                            if (viewModel.saveDecoyPin(decoyPinInput)) {
                                Toast.makeText(context, "Decoy PIN Saved", Toast.LENGTH_SHORT).show()
                                decoyPinInput = ""
                            }
                        }) {
                            Icon(Icons.Default.Save, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        }
    }
}
