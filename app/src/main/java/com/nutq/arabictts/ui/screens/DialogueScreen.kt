package com.nutq.arabictts.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nutq.arabictts.data.model.AppSettings
import com.nutq.arabictts.data.model.DeviceVoiceInfo
import com.nutq.arabictts.data.model.DialogueTemplate
import com.nutq.arabictts.data.model.EngineMode
import com.nutq.arabictts.data.model.VoiceCatalog
import com.nutq.arabictts.ui.MainUiState
import com.nutq.arabictts.ui.components.DeviceVoicePickerSheet
import com.nutq.arabictts.ui.components.EngineSelectorPill
import com.nutq.arabictts.ui.components.GeminiVoicePickerSheet
import com.nutq.arabictts.ui.components.SectionHeader

@Composable
fun DialogueScreen(
    uiState: MainUiState,
    settings: AppSettings,
    deviceVoices: List<DeviceVoiceInfo>,
    onEngineChange: (EngineMode) -> Unit,
    onUpdateSpeakerOne: (name: String?, geminiVoiceId: String?, deviceVoiceName: String?, styleId: String?) -> Unit,
    onUpdateSpeakerTwo: (name: String?, geminiVoiceId: String?, deviceVoiceName: String?, styleId: String?) -> Unit,
    onAddTurn: (Int) -> Unit,
    onUpdateTurnText: (String, String) -> Unit,
    onToggleTurnSpeaker: (String) -> Unit,
    onRemoveTurn: (String) -> Unit,
    onApplyTemplate: (DialogueTemplate) -> Unit,
    onSynthesizeDialogue: () -> Unit,
    onRefreshDeviceVoices: () -> Unit,
    onOpenInstallVoices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dialogue = uiState.dialogue
    val isGemini = uiState.engineMode == EngineMode.GEMINI_AI
    var pickingForSpeaker by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EngineSelectorPill(
            selectedMode = uiState.engineMode,
            hasApiKey = settings.apiKey.isNotBlank(),
            onSelect = onEngineChange
        )

        // Templates row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(
                title = "قوالب حوار سريعة",
                subtitle = if (isGemini) "محادثة طبيعية موحدة عبر Gemini 3.8 multi-speaker" else "توليد الجمل ودمجها تلقائياً في ملف WAV واحد"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VoiceCatalog.dialogueTemplates, key = { it.id }) { template ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onApplyTemplate(template) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = template.titleAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Speaker configuration cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeakerConfigCard(
                badgeLabel = "المتحدث 1",
                name = dialogue.speakerOneName,
                voiceSummary = if (isGemini) {
                    val v = VoiceCatalog.findVoice(dialogue.speakerOneGeminiVoiceId)
                    "${v.nameAr} (${v.traitAr})"
                } else {
                    deviceVoices.firstOrNull { it.name == dialogue.speakerOneDeviceVoiceName }?.displayName
                        ?: "صوت افتراضي (أعمق)"
                },
                accentColor = MaterialTheme.colorScheme.primary,
                onNameChange = { onUpdateSpeakerOne(it, null, null, null) },
                onPickVoice = { pickingForSpeaker = 0 },
                modifier = Modifier.weight(1f)
            )
            SpeakerConfigCard(
                badgeLabel = "المتحدث 2",
                name = dialogue.speakerTwoName,
                voiceSummary = if (isGemini) {
                    val v = VoiceCatalog.findVoice(dialogue.speakerTwoGeminiVoiceId)
                    "${v.nameAr} (${v.traitAr})"
                } else {
                    deviceVoices.firstOrNull { it.name == dialogue.speakerTwoDeviceVoiceName }?.displayName
                        ?: "صوت افتراضي (أعلى)"
                },
                accentColor = MaterialTheme.colorScheme.secondary,
                onNameChange = { onUpdateSpeakerTwo(it, null, null, null) },
                onPickVoice = { pickingForSpeaker = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        // Turns list
        SectionHeader(
            title = "سيناريو الحوار (${dialogue.turns.size})",
            subtitle = "يمكنك تبديل المتحدث أو حذف أي سطر"
        )

        dialogue.turns.forEachIndexed { index, turn ->
            val isFirst = turn.speakerIndex == 0
            val speakerName = if (isFirst) dialogue.speakerOneName.ifBlank { "المتحدث 1" }
            else dialogue.speakerTwoName.ifBlank { "المتحدث 2" }
            val accent = if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            val containerTint = if (isFirst) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = containerTint
                        ) {
                            Text(
                                text = "${index + 1}. $speakerName",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleTurnSpeaker(turn.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "تبديل المتحدث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (dialogue.turns.size > 1) {
                                IconButton(
                                    onClick = { onRemoveTurn(turn.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف السطر",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = turn.text,
                        onValueChange = { onUpdateTurnText(turn.id, it) },
                        placeholder = { Text("اكتب ما يقوله $speakerName…") },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Add Turn buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onAddTurn(0) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    dialogue.speakerOneName.ifBlank { "متحدث 1" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = { onAddTurn(1) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    dialogue.speakerTwoName.ifBlank { "متحدث 2" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Generate Dialogue Button
        Button(
            onClick = onSynthesizeDialogue,
            enabled = !uiState.isSynthesizing && dialogue.turns.any { it.text.isNotBlank() },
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
                Text("جاري إنتاج الحوار الصوتي…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنتاج الحوار كاملاً (WAV)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    pickingForSpeaker?.let { speakerIdx ->
        if (isGemini) {
            GeminiVoicePickerSheet(
                title = if (speakerIdx == 0) "صوت المتحدث الأول" else "صوت المتحدث الثاني",
                voices = VoiceCatalog.geminiVoices,
                selectedVoiceId = if (speakerIdx == 0) dialogue.speakerOneGeminiVoiceId else dialogue.speakerTwoGeminiVoiceId,
                onSelect = { voice ->
                    if (speakerIdx == 0) onUpdateSpeakerOne(null, voice.id, null, null)
                    else onUpdateSpeakerTwo(null, voice.id, null, null)
                },
                onDismiss = { pickingForSpeaker = null }
            )
        } else {
            DeviceVoicePickerSheet(
                title = if (speakerIdx == 0) "صوت الجهاز للمتحدث 1" else "صوت الجهاز للمتحدث 2",
                voices = deviceVoices,
                selectedVoiceName = if (speakerIdx == 0) dialogue.speakerOneDeviceVoiceName else dialogue.speakerTwoDeviceVoiceName,
                onSelect = { name ->
                    if (speakerIdx == 0) onUpdateSpeakerOne(null, null, name, null)
                    else onUpdateSpeakerTwo(null, null, name, null)
                },
                onRefresh = onRefreshDeviceVoices,
                onOpenInstallVoices = onOpenInstallVoices,
                onDismiss = { pickingForSpeaker = null }
            )
        }
    }
}

@Composable
private fun SpeakerConfigCard(
    badgeLabel: String,
    name: String,
    voiceSummary: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onNameChange: (String) -> Unit,
    onPickVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onPickVoice),
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = voiceSummary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }
    }
}
