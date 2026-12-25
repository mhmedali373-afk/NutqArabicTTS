package com.nutq.arabictts.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nutq.arabictts.data.model.AppSettings
import com.nutq.arabictts.data.model.DeviceVoiceInfo
import com.nutq.arabictts.data.model.EngineMode
import com.nutq.arabictts.data.model.VoiceCatalog
import com.nutq.arabictts.domain.TextProcessor
import com.nutq.arabictts.ui.MainUiState
import com.nutq.arabictts.ui.components.DeviceVoicePickerSheet
import com.nutq.arabictts.ui.components.EngineSelectorPill
import com.nutq.arabictts.ui.components.GeminiVoicePickerSheet
import com.nutq.arabictts.ui.components.SectionHeader
import com.nutq.arabictts.ui.components.StatBadge

@Composable
fun StudioScreen(
    uiState: MainUiState,
    settings: AppSettings,
    deviceVoices: List<DeviceVoiceInfo>,
    isDeviceTtsReady: Boolean,
    hasArabicDeviceVoice: Boolean,
    onTextChange: (String) -> Unit,
    onEngineChange: (EngineMode) -> Unit,
    onStyleSelect: (String) -> Unit,
    onCustomStyleChange: (String) -> Unit,
    onGeminiVoiceSelect: (String) -> Unit,
    onDeviceVoiceSelect: (String) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onInsertTag: (String) -> Unit,
    onApplyTemplate: (com.nutq.arabictts.data.model.SampleTemplate) -> Unit,
    onImportTxtClick: () -> Unit,
    onDiacritizeClick: () -> Unit,
    onStripDiacriticsClick: () -> Unit,
    onNormalizeClick: () -> Unit,
    onSynthesizeClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onRefreshDeviceVoices: () -> Unit,
    onOpenInstallVoices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = remember(uiState.studioText) { TextProcessor.analyze(uiState.studioText) }
    var showGeminiPicker by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var showCustomStyleField by remember { mutableStateOf(false) }

    val selectedGeminiVoice = remember(settings.selectedGeminiVoiceId) {
        VoiceCatalog.findVoice(settings.selectedGeminiVoiceId)
    }
    val selectedDeviceVoiceLabel = remember(settings.selectedDeviceVoiceName, deviceVoices) {
        deviceVoices.firstOrNull { it.name == settings.selectedDeviceVoiceName }?.displayName
            ?: deviceVoices.firstOrNull { it.isArabic }?.displayName
            ?: "الصوت العربي الافتراضي"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dual engine switcher
        EngineSelectorPill(
            selectedMode = uiState.engineMode,
            hasApiKey = settings.apiKey.isNotBlank(),
            onSelect = onEngineChange
        )

        // Contextual banner when Gemini mode selected without API key
        AnimatedVisibility(visible = uiState.engineMode == EngineMode.GEMINI_AI && settings.apiKey.isBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "أضف مفتاح Gemini API في الإعدادات لتفعيل أصوات 3.8 الاستوديوية والتشكيل الذكي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenSettingsClick) {
                        Text("الإعدادات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Contextual banner when device mode has no Arabic TTS pack installed
        AnimatedVisibility(visible = uiState.engineMode == EngineMode.DEVICE_OFFLINE && isDeviceTtsReady && !hasArabicDeviceVoice) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "لم يتم اكتشاف حزمة صوت عربية مثبتة في محرك الجهاز.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenInstallVoices) {
                        Text("تثبيت", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Main Arabic Text Editor Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "النص العربي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onImportTxtClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استيراد TXT", style = MaterialTheme.typography.labelMedium)
                        }
                        if (uiState.studioText.isNotEmpty()) {
                            IconButton(
                                onClick = { onTextChange("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "مسح النص",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.studioText,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            "اكتب أو الصق النص العربي هنا…\nكلما كان النص واضحاً ومُشكّلاً كلما كان الأداء الصوتي أكثر احترافية.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    minLines = 6,
                    maxLines = 12,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Arabic text utilities: Diacritize (تشكيل), Normalize, Strip Diacritics
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        SuggestionChip(
                            onClick = onDiacritizeClick,
                            enabled = !uiState.isDiacritizing,
                            label = {
                                Text(
                                    if (uiState.isDiacritizing) "جاري التشكيل…" else "تشكيل تلقائي ذكي",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            icon = {
                                if (uiState.isDiacritizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = onNormalizeClick,
                            label = { Text("تنسيق وتنظيف", style = MaterialTheme.typography.labelMedium) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (stats.hasDiacritics) {
                        item {
                            SuggestionChip(
                                onClick = onStripDiacriticsClick,
                                label = { Text("إزالة التشكيل", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Arabic text stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatBadge(label = "كلمة", value = stats.words.toString())
                    StatBadge(label = "حرف", value = stats.characters.toString())
                    StatBadge(label = "تقدير", value = "${stats.estimatedSeconds} ث")
                    if (stats.hasDiacritics) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "مُشكّل",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Arabic Templates
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(
                title = "قوالب عربية جاهزة",
                subtitle = "اضغط لتجربة نطق احترافي فوري"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VoiceCatalog.studioTemplates, key = { it.id }) { tpl ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onApplyTemplate(tpl) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = tpl.titleAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Voice Selection Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                    if (uiState.engineMode == EngineMode.GEMINI_AI) showGeminiPicker = true
                    else showDevicePicker = true
                },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(11.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الصوت المختار",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.engineMode == EngineMode.GEMINI_AI) {
                        Text(
                            text = "${selectedGeminiVoice.nameAr} (${selectedGeminiVoice.id})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedGeminiVoice.traitAr} • ${selectedGeminiVoice.bestForAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = selectedDeviceVoiceLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "اضغط لتغيير الصوت أو تحديث أصوات الجهاز",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "تغيير الصوت",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Engine-specific Controls: Style Presets + Vocal Tags (Gemini) OR Rate + Pitch (Device)
        if (uiState.engineMode == EngineMode.GEMINI_AI) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "نبرة وأسلوب الأداء",
                        subtitle = "توجيه تمثيلي احترافي عبر speech_metadata",
                        trailing = {
                            TextButton(onClick = { showCustomStyleField = !showCustomStyleField }) {
                                Text(if (showCustomStyleField) "إخفاء المخصص" else "تخصيص")
                            }
                        }
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceCatalog.stylePresets, key = { it.id }) { preset ->
                            val selected = uiState.selectedStyleId == preset.id && uiState.customStyleInstruction.isBlank()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onCustomStyleChange("")
                                    onStyleSelect(preset.id)
                                },
                                label = { Text(preset.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    AnimatedVisibility(visible = showCustomStyleField || uiState.customStyleInstruction.isNotBlank()) {
                        OutlinedTextField(
                            value = uiState.customStyleInstruction,
                            onValueChange = onCustomStyleChange,
                            label = { Text("وصف الأسلوب المخصص (عربي أو إنجليزي)") },
                            placeholder = { Text("مثال: calm documentary narrator, deep and steady") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = "وسوم تعبيرية داخل النص (تُضاف في نهاية النص):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VoiceCatalog.vocalTags, key = { it.tag }) { vocalTag ->
                            SuggestionChip(
                                onClick = { onInsertTag(vocalTag.tag) },
                                label = { Text("+ ${vocalTag.labelAr}", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = "إعدادات النطق",
                        subtitle = "ضبط سرعة وطبقة صوت محرك الجهاز",
                        trailing = {
                            IconButton(onClick = {
                                onRateChange(1.0f)
                                onPitchChange(1.0f)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "إعادة ضبط",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "%.2f×".format(settings.speechRate),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("سرعة القراءة", style = MaterialTheme.typography.bodyMedium)
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onRateChange,
                            valueRange = 0.5f..2.0f,
                            steps = 14
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "%.2f".format(settings.pitch),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("طبقة الصوت (Pitch)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Slider(
                            value = settings.pitch,
                            onValueChange = onPitchChange,
                            valueRange = 0.5f..1.8f,
                            steps = 12
                        )
                    }
                }
            }
        }

        // Primary Synthesize Action CTA
        Button(
            onClick = onSynthesizeClick,
            enabled = !uiState.isSynthesizing && uiState.studioText.isNotBlank(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            if (uiState.isSynthesizing) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (uiState.engineMode == EngineMode.GEMINI_AI) "جاري توليد الصوت الاستوديوي…" else "جاري التحويل الصوتي…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.engineMode == EngineMode.GEMINI_AI) "توليد صوت استوديوي WAV" else "تحويل النص إلى صوت WAV",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    if (showGeminiPicker) {
        GeminiVoicePickerSheet(
            voices = VoiceCatalog.geminiVoices,
            selectedVoiceId = settings.selectedGeminiVoiceId,
            onSelect = { onGeminiVoiceSelect(it.id) },
            onDismiss = { showGeminiPicker = false }
        )
    }

    if (showDevicePicker) {
        DeviceVoicePickerSheet(
            voices = deviceVoices,
            selectedVoiceName = settings.selectedDeviceVoiceName,
            onSelect = onDeviceVoiceSelect,
            onRefresh = onRefreshDeviceVoices,
            onOpenInstallVoices = onOpenInstallVoices,
            onDismiss = { showDevicePicker = false }
        )
    }
}
