package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiMode
import com.example.data.ChatMessage
import com.example.data.ResponseLength
import com.example.data.Sender
import com.example.ui.theme.GeminiBlue
import com.example.ui.theme.GeminiDarkBackground
import com.example.ui.theme.GeminiPink
import com.example.ui.theme.GeminiPurple
import com.example.ui.theme.GeminiSurface
import com.example.ui.theme.GeminiUserBubble

@Composable
fun GeminiLogoA(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    val gradient = Brush.linearGradient(
        colors = listOf(GeminiBlue, GeminiPurple, GeminiPink)
    )
    Box(
        modifier = modifier
            .size(size)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(GeminiSurface, GeminiDarkBackground)
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "A",
            style = TextStyle(
                brush = gradient,
                fontSize = (size.value * 0.55f).sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
fun rememberAnimatedGeminiBrush(): Brush {
    val infiniteTransition = rememberInfiniteTransition(label = "animated_gradient")
    val color1 by infiniteTransition.animateColor(
        initialValue = GeminiBlue,
        targetValue = GeminiPurple,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "color1"
    )
    val color2 by infiniteTransition.animateColor(
        initialValue = GeminiPurple,
        targetValue = GeminiPink,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "color2"
    )
    return Brush.horizontalGradient(listOf(color1, color2))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val responseLength by viewModel.responseLength.collectAsState()
    val aiMode by viewModel.aiMode.collectAsState()

    var textInput by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val suggestions = listOf(
        "ما أسباب الصداع المستمر؟",
        "كيف أراقب ضغط الدم بانتظام؟",
        "أهم النصائح لتحسين جودة النوم",
        "إرشادات صحية لمرضى السكري"
    )

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val animatedGeminiBrush = rememberAnimatedGeminiBrush()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GeminiLogoA(size = 36.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "مساعدك الطبي",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            Text(
                                text = if (aiMode == AiMode.CLOUD_GEMINI_WITH_FALLBACK) "سحابي + محلي طبي" else "وضع طبي محلي فوري",
                                fontSize = 11.sp,
                                color = Color(0xFF8E918F)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Color.White)
                    }
                    IconButton(
                        onClick = { viewModel.clearChat() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_chat_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "مسح المحادثة", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GeminiDarkBackground
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(GeminiDarkBackground)
        ) {
            // Response Length & Mode selector bar
            Surface(
                color = GeminiSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفصيل الإجابة الطبية:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = responseLength == ResponseLength.CONCISE,
                            onClick = { viewModel.setResponseLength(ResponseLength.CONCISE) },
                            label = { Text("مختصر") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeminiBlue.copy(alpha = 0.3f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("chip_concise")
                        )
                        FilterChip(
                            selected = responseLength == ResponseLength.DETAILED,
                            onClick = { viewModel.setResponseLength(ResponseLength.DETAILED) },
                            label = { Text("مفصل ومعمق") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeminiPurple.copy(alpha = 0.3f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("chip_detailed")
                        )
                    }
                }
            }

            // Chat Messages List or Polished Welcome State
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.size <= 1) {
                    // Polished Medical Welcome State
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GeminiLogoA(size = 72.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "مساعدك الطبي بخدمتك",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "منصة استشارات طبية تنظيمية وتعليمية موثوقة. اطرح سؤالك الصحي لنقدم لك إجابات دقيقة ومنظمة.",
                            fontSize = 14.sp,
                            color = Color(0xFF8E918F),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(messages) { msg ->
                        MessageBubble(
                            message = msg,
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Medical AI Response", msg.text)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "تم نسخ النص الطبي إلى الحافظة بنجاح", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    if (isLoading) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GeminiLogoA(size = 28.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = GeminiSurface,
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = GeminiBlue
                                        )
                                        Text(
                                            text = "المستشار الطبي يراجع الإجابة...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFE3E3E8)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Suggestion Chips (Medical Quick Prompts)
            if (messages.size <= 2 && !isLoading) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(suggestions) { suggestion ->
                        SuggestionChip(
                            onClick = {
                                viewModel.sendMessage(suggestion)
                            },
                            label = { Text(suggestion, fontSize = 12.sp, color = Color.White) },
                            icon = {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = GeminiBlue
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = GeminiSurface
                            ),
                            modifier = Modifier.testTag("suggestion_chip")
                        )
                    }
                }
            }

            // Bottom Input Bar with Animated Gradient Send Button
            Surface(
                color = GeminiSurface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("اكتب استفسارك الطبي هنا...", color = Color(0xFF8E918F)) },
                        textStyle = TextStyle(color = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = Color(0xFF444746),
                            cursorColor = GeminiBlue
                        )
                    )

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                brush = if (textInput.isNotBlank() && !isLoading) animatedGeminiBrush else Brush.linearGradient(
                                    colors = listOf(Color(0xFF444746), Color(0xFF444746))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    viewModel.sendMessage(textInput)
                                    textInput = ""
                                }
                            },
                            enabled = textInput.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "إرسال",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("إعدادات المساعد الطبي", color = Color.White) },
            containerColor = GeminiSurface,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("اختر وضع تشغيل المساعد الطبي:", color = Color(0xFFE3E3E8))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = aiMode == AiMode.CLOUD_GEMINI_WITH_FALLBACK,
                            onClick = { viewModel.setAiMode(AiMode.CLOUD_GEMINI_WITH_FALLBACK) },
                            colors = RadioButtonDefaults.colors(selectedColor = GeminiBlue)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("وضع سحابي + تبديل محلي", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("يتصل بـ Gemini AI السحابي ويتحول تلقائياً للمحلي عند انقطاع الاتصال.", fontSize = 12.sp, color = Color(0xFF8E918F))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = aiMode == AiMode.LOCAL_DEMO_ONLY,
                            onClick = { viewModel.setAiMode(AiMode.LOCAL_DEMO_ONLY) },
                            colors = RadioButtonDefaults.colors(selectedColor = GeminiBlue)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("وضع محلي فوري (بدون إنترنت)", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("يعمل فوراً بقاعدة معرفة طبية موثوقة وبدون أي استهلاك للإنترنت.", fontSize = 12.sp, color = Color(0xFF8E918F))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("تم", color = GeminiBlue)
                }
            }
        )
    }
}

@Composable
fun MessageBubble(message: ChatMessage, onCopy: () -> Unit) {
    val isUser = message.sender == Sender.USER

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            GeminiLogoA(size = 28.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = when {
                message.isError -> Color(0xFF8C1D18)
                isUser -> GeminiUserBubble // #282A2C
                else -> GeminiSurface
            },
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 15.sp
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("copy_response_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ الرد",
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF8E918F)
                            )
                        }
                    }
                }
            }
        }
    }
}
