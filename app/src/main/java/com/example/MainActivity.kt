package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.AndroidGlobalJackpotSettingsWriter
import com.example.data.BillboardRenderModel
import com.example.data.BillboardStatus
import com.example.data.DemoConfig
import com.example.ui.JackpotViewModel
import com.example.ui.billboard.BillboardRenderer
import com.example.ui.billboard.DemoModePanel
import com.example.ui.billboard.SecureSettingsPermissionDialog
import com.example.ui.theme.MassLotteryJackpotsTheme
import com.example.ui.theme.ObsidianBottom
import com.example.ui.theme.ObsidianMid
import com.example.ui.theme.ObsidianTop
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: JackpotViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            MassLotteryJackpotsTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val model by viewModel.state.collectAsStateWithLifecycle()
                val demoConfig by viewModel.demoConfig.collectAsStateWithLifecycle()
                var hasSecureSettingsPermission by remember {
                    mutableStateOf(AndroidGlobalJackpotSettingsWriter.hasPermission(context))
                }
                var requestedOnce by remember { mutableStateOf(false) }
                var showPermissionDialog by remember { mutableStateOf(false) }
                var userTriggeredDialogRequest by remember { mutableStateOf(false) }

                val copiedMessage = stringResource(R.string.grant_secure_settings_copied)
                val notGrantedMessage = stringResource(R.string.grant_secure_settings_not_granted)
                val grantedMessage = stringResource(R.string.grant_secure_settings_granted)
                val grantCommand = remember(context) {
                    AndroidGlobalJackpotSettingsWriter.grantCommand(context)
                }

                val secureSettingsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    val actualGranted = granted || AndroidGlobalJackpotSettingsWriter.hasPermission(context)
                    hasSecureSettingsPermission = actualGranted
                    if (actualGranted) {
                        showPermissionDialog = false
                        userTriggeredDialogRequest = false
                        Toast.makeText(context, grantedMessage, Toast.LENGTH_SHORT).show()
                        viewModel.refresh()
                    } else {
                        showPermissionDialog = true
                        if (userTriggeredDialogRequest) {
                            userTriggeredDialogRequest = false
                            Toast.makeText(context, notGrantedMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                // Request WRITE_SECURE_SETTINGS on launch if not yet granted
                LaunchedEffect(Unit) {
                    if (!hasSecureSettingsPermission && !requestedOnce) {
                        requestedOnce = true
                        val launchResult = runCatching {
                            secureSettingsLauncher.launch(Manifest.permission.WRITE_SECURE_SETTINGS)
                        }
                        if (launchResult.isFailure) {
                            showPermissionDialog = true
                        }
                    }
                }

                // Re-check on resume in case the user granted it externally
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val nowGranted = AndroidGlobalJackpotSettingsWriter.hasPermission(context)
                            val newlyGranted = nowGranted && !hasSecureSettingsPermission
                            hasSecureSettingsPermission = nowGranted
                            if (nowGranted) {
                                showPermissionDialog = false
                            }
                            if (newlyGranted) {
                                viewModel.refresh()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // Lifecycle-aware automatic 5-minute polling while screen is visible
                LaunchedEffect(Unit) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (true) {
                            viewModel.refresh()
                            delay(JackpotViewModel.REFRESH_INTERVAL_MS)
                        }
                    }
                }

                BillboardScreen(
                    model = model,
                    demoConfig = demoConfig,
                    hasSecureSettingsPermission = hasSecureSettingsPermission,
                    onRefreshClick = { viewModel.refresh() },
                    onDemoConfigChange = { viewModel.updateDemoConfig(it) },
                    onApplyDemo = { pbAmt, pbDate, mmAmt, mmDate ->
                        viewModel.applyDemoMode(pbAmt, pbDate, mmAmt, mmDate)
                    },
                    onRevertBack = { viewModel.revertToLive() },
                    onRequestSecureSettings = {
                        showPermissionDialog = true
                    },
                )

                if (showPermissionDialog && !hasSecureSettingsPermission) {
                    SecureSettingsPermissionDialog(
                        grantCommand = grantCommand,
                        onRequestPermission = {
                            userTriggeredDialogRequest = true
                            val launchResult = runCatching {
                                secureSettingsLauncher.launch(Manifest.permission.WRITE_SECURE_SETTINGS)
                            }
                            if (launchResult.isFailure) {
                                userTriggeredDialogRequest = false
                                Toast.makeText(context, notGrantedMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCopyCommand = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("WRITE_SECURE_SETTINGS grant", grantCommand))
                            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { showPermissionDialog = false },
                    )
                }
            }
        }
    }
}

@Composable
fun BillboardScreen(
    model: BillboardRenderModel,
    demoConfig: DemoConfig,
    hasSecureSettingsPermission: Boolean,
    onRefreshClick: () -> Unit,
    onDemoConfigChange: (DemoConfig) -> Unit,
    onApplyDemo: (pbAmount: Long, pbDateIso: String, mmAmount: Long, mmDateIso: String) -> Unit,
    onRevertBack: () -> Unit,
    onRequestSecureSettings: () -> Unit,
) {
    val context = LocalContext.current
    val typeface = remember(context) { BillboardRenderer.getCondensedTypeface(context) }
    val powerballLogo = remember(context) { BillboardRenderer.getPowerballLogo(context) }
    val megaMillionsLogo = remember(context) { BillboardRenderer.getMegaMillionsLogo(context) }
    val accessibilityDesc = stringResource(R.string.billboard_content_description)
    val interactionSource = remember { MutableInteractionSource() }

    val targetAlpha = if (model.status == BillboardStatus.Loading) 0.25f else 1f
    val illuminationAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "led_illumination",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "refresh_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "status_dot_pulse",
    )

    val backdropBrush = remember {
        Brush.verticalGradient(colors = listOf(ObsidianTop, ObsidianMid, ObsidianBottom))
    }
    val ambientGlowBrush = remember {
        Brush.radialGradient(
            colors = listOf(Color(0x380F78CF), Color(0x14084E96), Color.Transparent),
            radius = 900f,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .background(ambientGlowBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val boardShape = RoundedCornerShape(14.dp)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(BillboardRenderer.ASPECT_RATIO)
                    .shadow(
                        elevation = 24.dp,
                        shape = boardShape,
                        ambientColor = Color(0xAA0C74C9),
                        spotColor = Color(0xBB0C74C9),
                    )
                    .clip(boardShape)
                    .testTag("dual_led_billboard")
                    .semantics {
                        contentDescription = buildString {
                            append(accessibilityDesc)
                            append(" Powerball: ")
                            append(model.powerball.dayOfWeek)
                            append(" ")
                            append(model.powerball.slots.mapNotNull { it.digit }.joinToString(""))
                            append(" ")
                            append(model.powerball.unitText)
                            append(". Mega Millions: ")
                            append(model.megaMillions.dayOfWeek)
                            append(" ")
                            append(model.megaMillions.slots.mapNotNull { it.digit }.joinToString(""))
                            append(" ")
                            append(model.megaMillions.unitText)
                            append(".")
                        }
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color(0x44FFFFFF)),
                        role = Role.Button,
                        onClickLabel = "Refresh jackpots",
                        onClick = onRefreshClick,
                    ),
            ) {
                drawIntoCanvas { canvas ->
                    BillboardRenderer.drawBillboard(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        model = model,
                        typeface = typeface,
                        powerballLogo = powerballLogo,
                        megaMillionsLogo = megaMillionsLogo,
                        illuminationAlpha = illuminationAlpha,
                        refreshPulse = pulse,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            DemoModePanel(
                isDemoActive = model.status == BillboardStatus.Demo,
                demoConfig = demoConfig,
                onDemoConfigChange = onDemoConfigChange,
                onApplyDemo = onApplyDemo,
                onRevertBack = onRevertBack,
            )

            if (!hasSecureSettingsPermission) {
                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1A2D4A), Color(0xFF0E1B30)),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0x7742A5F5), Color(0x44FFB02E)),
                            ),
                            shape = RoundedCornerShape(24.dp),
                        )
                        .testTag("grant_secure_settings_button")
                        .clickable { onRequestSecureSettings() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = Color(0xFFFFC15A),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.grant_secure_settings_button),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp),
                            color = Color(0xFFEBF4FF),
                        )
                    }
                }
            }
        }
    }
}
