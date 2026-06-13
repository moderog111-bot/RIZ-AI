package com.example

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SpeakerPhone
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.ui.platform.LocalView
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.database.ChatMessage
import com.example.data.database.Conversation
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.CardDarkBg
import com.example.ui.theme.DarkSlateBg
import com.example.ui.theme.GlowPurple
import com.example.ui.theme.AccentAqua
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true) { // Force sleep/eye-safe high-contrast dark theme
                MainChatScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainChatScreen() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    // Instantiate ViewModel with simple Custom Factory
    val viewModel: com.example.ui.viewmodel.ChatViewModel = viewModel(
        factory = com.example.ui.viewmodel.ChatViewModel.Factory(application)
    )

    val conversations by viewModel.conversations.collectAsState()
    val activeConversationId by viewModel.currentConversationId.collectAsState()
    val activeConversation by viewModel.currentConversation.collectAsState()
    val messages by viewModel.currentMessages.collectAsState()
    val currentInput by viewModel.textInput.collectAsState()
    val selectedImageUri by viewModel.selectedImageUri.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isTtsReady by viewModel.isTtsReady.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Dialog state for creating new convo
    var showNewConvoSheet by remember { mutableStateOf(false) }
    var showScreenShareSheet by remember { mutableStateOf(false) }
    var newConvoTitle by remember { mutableStateOf("") }
    var selectedPersona by remember { mutableStateOf("asisten_umum") }

    // Dialog state for editing convo title
    var showEditTitleDialog by remember { mutableStateOf<Long?>(null) }
    var editTitleText by remember { mutableStateOf("") }

    // Auto scroll to bottom when new messages write
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(310.dp),
                drawerContainerColor = DarkSlateBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Drawer Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Riz",
                            tint = GlowPurple,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Riz AI",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Asisten Pintar Kita",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(GlowPurple, Color.Transparent)
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Button New Chat
                    Button(
                        onClick = {
                            newConvoTitle = ""
                            selectedPersona = "asisten_umum"
                            showNewConvoSheet = true
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GlowPurple),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Sesi Baru", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mulai Sesi Baru", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Histories list header
                    Text(
                        text = "Riwayat Obrolan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Histories List
                    if (conversations.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.0f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Belum ada obrolan",
                                color = TextMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1.0f)
                        ) {
                            items(conversations, key = { it.id }) { convo ->
                                val isActive = convo.id == activeConversationId
                                HistoryItem(
                                    convo = convo,
                                    isActive = isActive,
                                    onSelect = {
                                        viewModel.selectConversation(convo.id)
                                        scope.launch { drawerState.close() }
                                    },
                                    onDelete = {
                                        viewModel.deleteConversation(convo.id)
                                    },
                                    onRename = {
                                        editTitleText = convo.title
                                        showEditTitleDialog = convo.id
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Riz AI v1.0 • Prototip",
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu Sidebar", tint = Color.White)
                        }
                    },
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeConversation?.title ?: "Asisten AI",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AnimatedVisibility(visible = isLoading) {
                                    CircularProgressIndicator(
                                        color = GlowPurple,
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                            // Active Persona Subtitle
                            val subtitle = when (activeConversation?.persona) {
                                "ahli_kode" -> "Asisten Koding Pro"
                                "penerjemah" -> "Penerjemah Bahasa"
                                "penulis_kreatif" -> "Penulis Kreatif"
                                else -> "Riz AI"
                            }
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
                                color = AccentAqua
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.clearChatHistory()
                            Toast.makeText(context, "Riwayat dibersihkan", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ClearAll, contentDescription = "Bersihkan obrolan", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CardDarkBg,
                        titleContentColor = Color.White
                    ),
                    modifier = Modifier.statusBarsPadding()
                )
            },
            containerColor = DarkSlateBg,
            bottomBar = {
                // Bottom Input Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDarkBg)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // Image thumbnail preview if selected
                    if (selectedImageUri != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillPaddingOffset()
                                .padding(bottom = 8.dp, top = 4.dp)
                                .background(DarkSlateBg, RoundedCornerShape(8.dp))
                                .padding(4.dp)
                        ) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Gambar Terpilih",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, GlowPurple, RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1.0f)) {
                                Text("Analisis Gambar", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Gambar terlampir", fontSize = 10.sp, color = TextMuted)
                            }
                            IconButton(onClick = { viewModel.setSelectedImageUri(null) }) {
                                Icon(Icons.Default.Close, contentDescription = "Batalkan Gambar", tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Input Text Row
                    val photoPicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.PickVisualMedia(),
                        onResult = { uri ->
                            if (uri != null) {
                                viewModel.setSelectedImageUri(uri)
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "Pilih Gambar",
                                tint = AccentAqua,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                showScreenShareSheet = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = "Berbagi Layar",
                                tint = AccentAqua,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        OutlinedTextField(
                            value = currentInput,
                            onValueChange = { viewModel.setTextInput(it) },
                            placeholder = { Text("Tanya Riz sesuatu...", color = TextMuted, fontSize = 14.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = DarkSlateBg,
                                unfocusedContainerColor = DarkSlateBg,
                                focusedBorderColor = GlowPurple,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                viewModel.sendMessage()
                            },
                            enabled = currentInput.isNotBlank() || selectedImageUri != null,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (currentInput.isNotBlank() || selectedImageUri != null) GlowPurple else Color.DarkGray
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim Pesan",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .drawBehind {
                        // Ambient cosmic glow on the background
                        drawCircle(
                            color = GlowPurple.copy(alpha = 0.08f),
                            radius = size.width * 0.7f,
                            center = Offset(0f, 0f)
                        )
                    }
            ) {
                if (messages.isEmpty() && !isLoading) {
                    EmptyChatGreeting(
                        onSelectSuggestion = { suggestion, persona ->
                            // Pick appropriate conversation
                            viewModel.createNewChat(
                                title = if (suggestion.length > 20) suggestion.take(18) + "..." else suggestion,
                                persona = persona
                            )
                            viewModel.setTextInput(suggestion)
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages) { msg ->
                            MessageBubble(
                                message = msg,
                                isTtsReady = isTtsReady,
                                onSpeak = { viewModel.speakText(msg.message) },
                                onStopSpeak = { viewModel.stopSpeaking() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Screen Sharing Feature
    if (showScreenShareSheet) {
        val rootActivityView = LocalView.current
        ModalBottomSheet(
            onDismissRequest = { showScreenShareSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardDarkBg,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillPaddingOffset()
                    .padding(24.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Berbagi Layar dengan Riz AI 🖥️",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "Gunakan tangkapan layar aktif perangkat Anda secara real-time atau pilih simulasi tangkapan layar di bawah ini untuk memulai analisis visioner oleh model.",
                    fontSize = 11.sp,
                    color = TextOffWhite,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // 1. Live Screen Capture Action Card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlowPurple.copy(alpha = 0.15f))
                        .border(1.dp, GlowPurple, RoundedCornerShape(12.dp))
                        .clickable {
                            val capturedUri = captureActiveViewToUri(context, rootActivityView)
                            if (capturedUri != null) {
                                viewModel.setSelectedImageUri(capturedUri)
                                Toast.makeText(context, "Tangkapan layar aktif dibagikan! Ajukan pertanyaan Anda tentang layar ini.", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Gagal mengambil tangkapan layar.", Toast.LENGTH_SHORT).show()
                            }
                            showScreenShareSheet = false
                        }
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = GlowPurple,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ambil Tangkapan Layar Aktif",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Mengambil snapshot real-time dari riwayat chat aktif di perangkat saat ini.",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Grup Skenario Simulasi Layar Eksternal:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentAqua,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                // Define Local Scenario class
                class ScreenScenario(
                    val title: String,
                    val desc: String,
                    val generator: () -> Uri,
                    val defaultPrompt: String
                )

                // Grid list of simulation scenarios
                val simulations = listOf(
                    ScreenScenario(
                        title = "Layar Grafik Finansial (BTC/USDT)",
                        desc = "Simulasi tampilan grafik teknikal lilin mata uang digital cryptocurrency.",
                        generator = { generateFinancialChartBitmap(context) },
                        defaultPrompt = "Tolong berikan analisis teknikal visual mendalam tentang tren grafik koin BTC/USDT ini beserta aksi perdagangan (trade action) yang disarankan berdasarkan candlestick pattern tersebut."
                    ),
                    ScreenScenario(
                        title = "Layar Editor Kode Kotlin/Java",
                        desc = "Simulasi snapshot dari IDE koding kotor yang dicurigai memiliki bug ketidakefisienan.",
                        generator = { generateCodeSnippetBitmap(context) },
                        defaultPrompt = "Tolong periksa snippet kode pemrograman ini. Apakah ada potensi bug, ketidakefisienan koding, atau kebocoran memori (leak) pada coroutines scope?"
                    ),
                    ScreenScenario(
                        title = "Layar Dokumen Struk Transaksi Fisik",
                        desc = "Simulasi lembar tagihan belanjaan resmi dengan barcode untuk dihitung total anggarannya.",
                        generator = { generateReceiptBitmap(context) },
                        defaultPrompt = "Bantu baca struk kwitansi digital ini, daftarkan seluruh nama item pembelanjaan beserta biayanya, hitung rincian pajak PPN, dan berikan evaluasi anggarannya."
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    simulations.forEach { scenario ->
                        val title = scenario.title
                        val desc = scenario.desc
                        val generator = scenario.generator
                        val defaultPrompt = scenario.defaultPrompt
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardDarkBg)
                                .border(1.dp, Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val simulatedUri = generator()
                                    viewModel.setSelectedImageUri(simulatedUri)
                                    viewModel.setTextInput(defaultPrompt)
                                    Toast.makeText(context, "Skenario '$title' siap dianalisis!", Toast.LENGTH_SHORT).show()
                                    showScreenShareSheet = false
                                }
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AccentAqua,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = desc,
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Create New Conversation / Sesi Baru
    if (showNewConvoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewConvoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardDarkBg,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillPaddingOffset()
                    .padding(24.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Mulai Sesi Baru",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Input title
                OutlinedTextField(
                    value = newConvoTitle,
                    onValueChange = { newConvoTitle = it },
                    label = { Text("Nama Obrolan (Opsional)", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GlowPurple,
                        unfocusedBorderColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Pilih Agen AI Persona",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextOffWhite,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // List of Personas
                val personas = listOf(
                    Triple("asisten_umum", "Riz AI (Asisten Umum)", Icons.Default.AutoAwesome),
                    Triple("ahli_kode", "Koding Pro (Programming)", Icons.Default.Code),
                    Triple("penerjemah", "Penerjemah Bahasa", Icons.Default.Language),
                    Triple("penulis_kreatif", "Penulis Kreatif (Copywriter)", Icons.Default.Brush)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    personas.forEach { (pid, pLabel, pIcon) ->
                        val isSelected = selectedPersona == pid
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) GlowPurple.copy(alpha = 0.2f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isSelected) GlowPurple else Color.Gray.copy(alpha = 0.3f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedPersona = pid }
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = pIcon,
                                contentDescription = pLabel,
                                tint = if (isSelected) GlowPurple else TextOffWhite,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = pLabel,
                                color = Color.White,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        viewModel.createNewChat(newConvoTitle, selectedPersona)
                        showNewConvoSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GlowPurple),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Buat Sesi", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Alert Dialog: Rename Conversation
    if (showEditTitleDialog != null) {
        val editingId = showEditTitleDialog!!
        AlertDialog(
            onDismissRequest = { showEditTitleDialog = null },
            title = { Text("Ubah Nama Obrolan", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editTitleText,
                    onValueChange = { editTitleText = it },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GlowPurple
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GlowPurple),
                    onClick = {
                        viewModel.updateConversationTitle(editingId, editTitleText)
                        showEditTitleDialog = null
                    }
                ) {
                    Text("OK", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditTitleDialog = null }) {
                    Text("Batal", color = TextMuted)
                }
            },
            containerColor = CardDarkBg,
            textContentColor = Color.White,
            titleContentColor = Color.White
        )
    }
}

@Composable
fun DrawerHeaderGap() {
    Spacer(modifier = Modifier.height(24.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryItem(
    convo: Conversation,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val icon = when (convo.persona) {
        "ahli_kode" -> Icons.Default.Code
        "penerjemah" -> Icons.Default.Language
        "penulis_kreatif" -> Icons.Default.Brush
        else -> Icons.Default.AutoAwesome
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) GlowPurple.copy(alpha = 0.15f) else Color.Transparent)
            .border(
                1.dp,
                if (isActive) GlowPurple.copy(alpha = 0.5f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onSelect,
                onLongClick = { showMenu = true }
            )
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Persona Icon",
            tint = if (isActive) GlowPurple else TextOffWhite,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = convo.title,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = "Edit obrolan", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(CardDarkBg)
            ) {
                DropdownMenuItem(
                    text = { Text("Ubah Nama", color = Color.White) },
                    onClick = {
                        showMenu = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Hapus Obrolan", color = Color.Red) },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    isTtsReady: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    val context = LocalContext.current
    var isSpeaking by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            // Riz AI Avatar Icon Row
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(GlowPurple)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Riz Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            // Display Image if attached in historic bubble
            if (message.imageUri != null) {
                AsyncImage(
                    model = message.imageUri,
                    contentDescription = "Lampiran Gambar",
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, GlowPurple.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .height(130.dp)
                        .width(220.dp),
                    contentScale = ContentScale.Crop
                )
            }

            // Message context box
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .background(
                        if (isUser) GlowPurple.copy(alpha = 0.3f) else CardDarkBg
                    )
                    .border(
                        width = 1.dp,
                        color = if (isUser) GlowPurple else Color.Gray.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    if (message.isPending) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = GlowPurple,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Sedang menganalisis...",
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    } else {
                        // Support high quality markdown-like or code snippets look
                        Text(
                            text = message.message,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    // Message Action bar (Copy & Listen) for Model responses
                    if (!isUser && !message.isPending) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Copy to clipboard
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Riz AI Response", message.message)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Disalin ke papan klip", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = TextMuted, modifier = Modifier.size(14.dp))
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))

                            // Local TTS speech player
                            IconButton(
                                onClick = {
                                    if (isSpeaking) {
                                        onStopSpeak()
                                        isSpeaking = false
                                    } else {
                                        onSpeak()
                                        isSpeaking = true
                                    }
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Close else Icons.Default.VolumeUp,
                                    contentDescription = "Dengarkan",
                                    tint = if (isSpeaking) AccentAqua else TextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
            
            // Format time text simple
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            Text(
                text = sdf.format(Date(message.timestamp)),
                color = TextMuted,
                fontSize = 9.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp)
            )
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            // User Avatar Logo Icon Row
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Gray.copy(alpha = 0.5f))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ME",
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EmptyChatGreeting(
    onSelectSuggestion: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(GlowPurple.copy(alpha = 0.15f), CircleShape)
                .border(2.dp, GlowPurple, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Riz AI Logo",
                tint = GlowPurple,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Halo, Saya Riz!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Asisten AI pribadi cerdas Anda yang ditenagai oleh Gemini. Saya siap membantu Anda melakukan koding profesional, penerjemahan bahasa, pembuatan naskah, atau obrolan visioner lainnya.",
            fontSize = 12.sp,
            color = TextOffWhite,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Pilih Sesi Mulai Cepat:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = AccentAqua,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Predefined suggestions
        val suggestions = listOf(
            Pair("Tolongi jelaskan konsep Coroutines pada Kotlin secara ringkas.", "ahli_kode"),
            Pair("Tulis sebuah puisi singkat tentang keindahan alam Maluku dalam 2 bait.", "penulis_kreatif"),
            Pair("Terjemahkan ungkapan 'Biar lambat asal selamat' ke bahasa Inggris formal.", "penerjemah"),
            Pair("Ide resep sarapan bergizi tinggi yang bisa dibuat kurang dari 10 menit.", "asisten_umum")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            suggestions.forEach { (text, persona) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardDarkBg)
                        .border(1.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .clickable { onSelectSuggestion(text, persona) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = when (persona) {
                        "ahli_kode" -> Icons.Default.Code
                        "penerjemah" -> Icons.Default.Language
                        "penulis_kreatif" -> Icons.Default.Brush
                        else -> Icons.Default.AutoAwesome
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = GlowPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = text,
                        fontSize = 11.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

// Extension to avoid compilation error for custom padding offsets in sheets
fun Modifier.fillPaddingOffset() = this.fillMaxWidth()

// Capture real-time Active App View to Uri
fun captureActiveViewToUri(context: Context, view: android.view.View): Uri? {
    return try {
        val width = if (view.width > 0) view.width else 1080
        val height = if (view.height > 0) view.height else 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        
        val cachePath = File(context.cacheDir, "screenshots")
        cachePath.mkdirs()
        val file = File(cachePath, "live_screen_capture_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        Uri.fromFile(file)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Simulated BTC/USDT candlestick line chart generator
fun generateFinancialChartBitmap(context: Context): Uri {
    val bitmap = Bitmap.createBitmap(800, 500, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    
    paint.color = android.graphics.Color.parseColor("#09080E")
    canvas.drawRect(0f, 0f, 800f, 500f, paint)
    
    paint.color = android.graphics.Color.parseColor("#22202A")
    paint.strokeWidth = 1f
    for (i in 50..450 step 50) {
        canvas.drawLine(0f, i.toFloat(), 800f, i.toFloat(), paint)
    }
    for (j in 100..700 step 100) {
        canvas.drawLine(j.toFloat(), 0f, j.toFloat(), 500f, paint)
    }
    
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 28f
    paint.isAntiAlias = true
    canvas.drawText("BTC/USDT 4H Chart - Live Screen Share", 40f, 50f, paint)
    
    paint.color = android.graphics.Color.parseColor("#00F5D4")
    paint.textSize = 34f
    canvas.drawText("$67,450.25 (+4.85%)", 40f, 100f, paint)
    
    paint.strokeWidth = 3f
    val trendPoints = listOf(
        Pair(100f, 400f), Pair(200f, 320f), Pair(300f, 350f), Pair(400f, 250f),
        Pair(500f, 290f), Pair(600f, 180f), Pair(700f, 150f)
    )
    
    val path = Path()
    path.moveTo(trendPoints.first().first, trendPoints.first().second)
    for (i in 1 until trendPoints.size) {
        path.lineTo(trendPoints[i].first, trendPoints[i].second)
    }
    paint.color = android.graphics.Color.parseColor("#9D4EDD")
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 5f
    canvas.drawPath(path, paint)
    
    paint.style = Paint.Style.FILL
    trendPoints.forEachIndexed { idx, pt ->
        val color = if (idx % 2 == 0) "#00F5D4" else "#FF5E5E"
        paint.color = android.graphics.Color.parseColor(color)
        canvas.drawRect(pt.first - 10f, pt.second - 30f, pt.first + 10f, pt.second + 30f, paint)
        canvas.drawLine(pt.first, pt.second - 50f, pt.first, pt.second + 50f, paint)
    }
    
    val file = File(context.cacheDir, "chart_screen.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return Uri.fromFile(file)
}

// Simulated memory लीक bug code editor drawer
fun generateCodeSnippetBitmap(context: Context): Uri {
    val bitmap = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    
    paint.color = android.graphics.Color.parseColor("#0E1118")
    canvas.drawRect(0f, 0f, 800f, 600f, paint)
    
    paint.color = android.graphics.Color.parseColor("#1C2030")
    canvas.drawRect(0f, 0f, 800f, 40f, paint)
    
    paint.color = android.graphics.Color.parseColor("#FF5F56")
    canvas.drawCircle(30f, 20f, 8f, paint)
    paint.color = android.graphics.Color.parseColor("#FFBD2E")
    canvas.drawCircle(55f, 20f, 8f, paint)
    paint.color = android.graphics.Color.parseColor("#27C93F")
    canvas.drawCircle(80f, 20f, 8f, paint)
    
    paint.color = android.graphics.Color.parseColor("#8F93A2")
    paint.textSize = 14f
    paint.isAntiAlias = true
    canvas.drawText("MainActivity.kt (Coroutines Leak Bug)", 120f, 25f, paint)
    
    paint.textSize = 18f
    val codeLines = listOf(
        "package com.example.analyzer",
        "",
        "import kotlinx.coroutines.*",
        "",
        "class MetricsReporter {",
        "    private val scope = CoroutineScope(Dispatchers.Default)",
        "",
        "    // BUG: Leak detection requested on this block",
        "    fun startTracking() {",
        "        scope.launch {",
        "            while (true) {",
        "                delay(1000)",
        "                fetchTelemetryData()",
        "                // Non-cooperative loop or missing cancellation checks?",
        "            }",
        "        }",
        "    }",
        "}"
    )
    
    var y = 90f
    codeLines.forEach { line ->
        if (line.startsWith("    //") || line.contains("BUG")) {
            paint.color = android.graphics.Color.parseColor("#44B78B")
        } else if (line.startsWith("package") || line.startsWith("import") || line.contains("class") || line.contains("fun ") || line.contains("private val")) {
            paint.color = android.graphics.Color.parseColor("#9D4EDD")
        } else {
            paint.color = android.graphics.Color.WHITE
        }
        canvas.drawText(line, 50f, y, paint)
        y += 28f
    }
    
    val file = File(context.cacheDir, "code_screen.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return Uri.fromFile(file)
}

// Simulated receipt document generator
fun generateReceiptBitmap(context: Context): Uri {
    val bitmap = Bitmap.createBitmap(800, 700, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    
    paint.color = android.graphics.Color.parseColor("#F9F9FB")
    canvas.drawRect(0f, 0f, 800f, 700f, paint)
    
    paint.isAntiAlias = true
    paint.color = android.graphics.Color.BLACK
    paint.textSize = 32f
    canvas.drawText("TOKO SEJAHTERA UTAMA", 180f, 80f, paint)
    
    paint.textSize = 18f
    canvas.drawText("Jl. Pattimura No. 45, Ambon, Indonesia", 200f, 115f, paint)
    canvas.drawText("Tanggal: 2026-06-11 15:30", 50f, 180f, paint)
    canvas.drawText("No Resi: TR-984852-B", 50f, 210f, paint)
    
    paint.strokeWidth = 2f
    canvas.drawLine(50f, 240f, 750f, 240f, paint)
    
    val items = listOf(
        Triple("Beras Super Raja (5kg)", "1x", "Rp 85.000"),
        Triple("Minyak Goreng Bimoli 2L", "2x", "Rp 38.000"),
        Triple("Kopi Bubuk Maluku 250g", "3x", "Rp 45.000"),
        Triple("Gula Pasir Gulaku 1kg", "2x", "Rp 16.500")
    )
    
    var y = 280f
    items.forEach { item ->
        paint.color = android.graphics.Color.BLACK
        canvas.drawText(item.first, 50f, y, paint)
        canvas.drawText(item.second, 500f, y, paint)
        canvas.drawText(item.third, 630f, y, paint)
        y += 40f
    }
    
    canvas.drawLine(50f, y, 750f, y, paint)
    y += 40f
    
    paint.textSize = 22f
    canvas.drawText("SUBTOTAL:", 50f, y, paint)
    canvas.drawText("Rp 184.500", 630f, y, paint)
    
    y += 35f
    canvas.drawText("PPN (11%):", 50f, y, paint)
    canvas.drawText("Rp 20.295", 630f, y, paint)
    
    y += 45f
    paint.textSize = 26f
    paint.color = android.graphics.Color.parseColor("#480CA8")
    canvas.drawText("TOTAL HARGA:", 50f, y, paint)
    canvas.drawText("Rp 204.795", 630f, y, paint)
    
    val file = File(context.cacheDir, "receipt_screen.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return Uri.fromFile(file)
}
