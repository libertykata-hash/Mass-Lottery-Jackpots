package com.example.ui.billboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DemoConfig

private data class SpoofPreset(
    val label: String,
    val amountUsd: Long,
)

private val PowerballPresets = listOf(
    SpoofPreset("$20M", 20_000_000L),
    SpoofPreset("$72M", 72_000_000L),
    SpoofPreset("$333M", 333_000_000L),
    SpoofPreset("$1B", 1_000_000_000L),
    SpoofPreset("$1.1B", 1_100_000_000L),
    SpoofPreset("$1.15B", 1_150_000_000L),
    SpoofPreset("$1.175B", 1_175_000_000L),
)

private val MegaPresets = listOf(
    SpoofPreset("$20M", 20_000_000L),
    SpoofPreset("$80M", 80_000_000L),
    SpoofPreset("$348M", 348_000_000L),
    SpoofPreset("$1B", 1_000_000_000L),
    SpoofPreset("$1.1B", 1_100_000_000L),
    SpoofPreset("$1.15B", 1_150_000_000L),
    SpoofPreset("$1.175B", 1_175_000_000L),
)

// Fixed known ISO dates mapping cleanly to each weekday SUN..SAT (Dec 20–26, 2026)
private val WeekdayOptions = listOf(
    "SUN" to "2026-12-20",
    "MON" to "2026-12-21",
    "TUE" to "2026-12-22",
    "WED" to "2026-12-23",
    "THU" to "2026-12-24",
    "FRI" to "2026-12-25",
    "SAT" to "2026-12-26",
)

@Composable
fun DemoModePanel(
    isDemoActive: Boolean,
    demoConfig: DemoConfig,
    onDemoConfigChange: (DemoConfig) -> Unit,
    onApplyDemo: (pbAmount: Long, pbDateIso: String, mmAmount: Long, mmDateIso: String) -> Unit,
    onRevertBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val pbDayIndex = WeekdayOptions.indexOfFirst { it.second == demoConfig.powerballDateIso }
        .takeIf { it >= 0 } ?: 6
    val mmDayIndex = WeekdayOptions.indexOfFirst { it.second == demoConfig.megaMillionsDateIso }
        .takeIf { it >= 0 } ?: 5

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Compact gradient action bar: Demo Mode toggle + Revert Back button when active
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val toggleBrush = if (isDemoActive) {
                Brush.horizontalGradient(listOf(Color(0xFFFFB02E), Color(0xFFD95B00)))
            } else {
                Brush.horizontalGradient(listOf(Color(0xFF1D4F8A), Color(0xFF0E2C54)))
            }
            val toggleTextColor = if (isDemoActive) Color(0xFF140B00) else Color(0xFFEBF4FF)

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(toggleBrush)
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0x99FFFFFF), Color(0x3376BFFF)),
                        ),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .testTag("demo_mode_toggle")
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = toggleTextColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isDemoActive) {
                            stringResource(R.string.demo_active_label)
                        } else {
                            stringResource(R.string.demo_mode_label)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                        color = toggleTextColor,
                    )
                }
            }

            if (isDemoActive) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFF4540), Color(0xFFB50B11)),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xAAFFB5AD), Color(0x44FF3A30)),
                            ),
                            shape = RoundedCornerShape(24.dp),
                        )
                        .testTag("revert_back_button")
                        .clickable {
                            validationError = null
                            onRevertBack()
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.demo_revert_button),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                            color = Color.White,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF14243D), Color(0xFF0B1424), Color(0xFF070C16)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0x8842A5F5), Color(0x331E5799), Color(0x66FF4540)),
                        ),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GameSpoofSection(
                    title = stringResource(R.string.demo_powerball_title),
                    accentBrush = Brush.horizontalGradient(
                        listOf(Color(0xFFE8222A), Color(0xFF8C0910)),
                    ),
                    amountText = demoConfig.powerballAmountText,
                    onAmountChange = {
                        onDemoConfigChange(
                            demoConfig.copy(powerballAmountText = it.filter { ch -> ch.isDigit() }),
                        )
                        validationError = null
                    },
                    presets = PowerballPresets,
                    selectedDayIndex = pbDayIndex,
                    onDaySelected = { idx ->
                        onDemoConfigChange(
                            demoConfig.copy(powerballDateIso = WeekdayOptions[idx].second),
                        )
                    },
                    inputTestTag = "demo_pb_input",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x664DA6FF), Color.Transparent),
                            ),
                        ),
                )

                GameSpoofSection(
                    title = stringResource(R.string.demo_mega_title),
                    accentBrush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFC11E), Color(0xFF28488C)),
                    ),
                    amountText = demoConfig.megaMillionsAmountText,
                    onAmountChange = {
                        onDemoConfigChange(
                            demoConfig.copy(megaMillionsAmountText = it.filter { ch -> ch.isDigit() }),
                        )
                        validationError = null
                    },
                    presets = MegaPresets,
                    selectedDayIndex = mmDayIndex,
                    onDaySelected = { idx ->
                        onDemoConfigChange(
                            demoConfig.copy(megaMillionsDateIso = WeekdayOptions[idx].second),
                        )
                    },
                    inputTestTag = "demo_mm_input",
                )

                validationError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                        color = Color(0xFFFF7A6A),
                    )
                }

                // Apply Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1986D9), Color(0xFF0B52A0)),
                                ),
                            )
                            .border(
                                1.dp,
                                Brush.horizontalGradient(listOf(Color(0x998CD1FF), Color(0x44358FD6))),
                                RoundedCornerShape(12.dp),
                            )
                            .testTag("demo_apply_button")
                            .clickable {
                                val pbVal = demoConfig.powerballAmountText.toLongOrNull()
                                val mmVal = demoConfig.megaMillionsAmountText.toLongOrNull()
                                if (pbVal == null || pbVal <= 0L || mmVal == null || mmVal <= 0L) {
                                    validationError = "Enter positive dollar amounts for both games."
                                } else {
                                    validationError = null
                                    onApplyDemo(
                                        pbVal,
                                        WeekdayOptions[pbDayIndex].second,
                                        mmVal,
                                        WeekdayOptions[mmDayIndex].second,
                                    )
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.demo_apply_button),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameSpoofSection(
    title: String,
    accentBrush: Brush,
    amountText: String,
    onAmountChange: (String) -> Unit,
    presets: List<SpoofPreset>,
    selectedDayIndex: Int,
    onDaySelected: (Int) -> Unit,
    inputTestTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentBrush),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                color = Color(0xFFE6F0FC),
            )
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = onAmountChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTestTag),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color(0xFFD6E2F0),
                focusedBorderColor = Color(0xFF42A5F5),
                unfocusedBorderColor = Color(0x6642A5F5),
                cursorColor = Color(0xFFFF4540),
                focusedContainerColor = Color(0x66060D1A),
                unfocusedContainerColor = Color(0x44060D1A),
            ),
        )

        // Quick preset chips (48dp touch target safe)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { preset ->
                val isSelected = amountText == preset.amountUsd.toString()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(listOf(Color(0xFFFF5A4E), Color(0xFFCC0A0A)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF1A2F4D), Color(0xFF0E1B2E)))
                            },
                        )
                        .clickable { onAmountChange(preset.amountUsd.toString()) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }

        // Weekday selector chips SUN..SAT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WeekdayOptions.forEachIndexed { index, (label, _) ->
                val isSelected = index == selectedDayIndex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(listOf(Color(0xFF1D88DB), Color(0xFF0B4E96)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF142136), Color(0xFF0C1422)))
                            },
                        )
                        .clickable { onDaySelected(index) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (isSelected) Color.White else Color(0xFF9EB4CC),
                    )
                }
            }
        }
    }
}
