package com.example.ui.billboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AcrylicBlueDark
import com.example.ui.theme.AcrylicBlueDeep
import com.example.ui.theme.AcrylicBlueHighlight
import com.example.ui.theme.AcrylicBlueMid
import com.example.ui.theme.AcrylicBlueTop
import com.example.ui.theme.BannerTextDim
import com.example.ui.theme.BannerTextLight
import com.example.ui.theme.LedStatusAmber
import com.example.ui.theme.ObsidianBottom
import com.example.ui.theme.ObsidianMid
import com.example.ui.theme.ObsidianTop

@Composable
fun SecureSettingsPermissionDialog(
    grantCommand: String,
    onRequestPermission: () -> Unit,
    onCopyCommand: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cardShape = RoundedCornerShape(18.dp)
    val commandShape = RoundedCornerShape(12.dp)
    val buttonShape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianTop, ObsidianMid, ObsidianBottom),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(AcrylicBlueHighlight.copy(alpha = 0.7f), LedStatusAmber.copy(alpha = 0.45f)),
                    ),
                    shape = cardShape,
                )
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AcrylicBlueTop.copy(alpha = 0.35f), AcrylicBlueDark.copy(alpha = 0.6f)),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(AcrylicBlueHighlight.copy(alpha = 0.6f), LedStatusAmber.copy(alpha = 0.4f)),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = stringResource(R.string.grant_secure_settings_dialog_title),
                        tint = LedStatusAmber,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.grant_secure_settings_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    color = BannerTextLight,
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.grant_secure_settings_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = BannerTextDim,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(commandShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(AcrylicBlueDark.copy(alpha = 0.45f), ObsidianBottom),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(AcrylicBlueMid.copy(alpha = 0.65f), AcrylicBlueDeep.copy(alpha = 0.65f)),
                        ),
                        shape = commandShape,
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = grantCommand,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = BannerTextLight,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(buttonShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(AcrylicBlueTop, AcrylicBlueMid, AcrylicBlueDeep),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(AcrylicBlueHighlight, AcrylicBlueTop),
                        ),
                        shape = buttonShape,
                    )
                    .testTag("permission_dialog_request_button")
                    .clickable(role = Role.Button, onClick = onRequestPermission)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.grant_secure_settings_request_action),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                    color = Color.White,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(buttonShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianTop, AcrylicBlueDark.copy(alpha = 0.5f)),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(AcrylicBlueHighlight.copy(alpha = 0.5f), LedStatusAmber.copy(alpha = 0.35f)),
                            ),
                            shape = buttonShape,
                        )
                        .testTag("permission_dialog_copy_button")
                        .clickable(role = Role.Button, onClick = onCopyCommand)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = LedStatusAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.grant_secure_settings_copy_action),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 13.sp),
                            color = BannerTextLight,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(buttonShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianTop, ObsidianMid),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = BannerTextDim.copy(alpha = 0.3f),
                            shape = buttonShape,
                        )
                        .testTag("permission_dialog_dismiss_button")
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.grant_secure_settings_later_action),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 13.sp),
                        color = BannerTextDim,
                    )
                }
            }
        }
    }
}
