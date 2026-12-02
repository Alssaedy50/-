package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeId
import com.example.data.model.SecurityPreferences
import com.example.data.model.ThemePreferences
import com.example.ui.components.BackupPasswordDialog
import com.example.ui.components.CompactActionPill
import com.example.ui.theme.LocalMaatanColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val QuickDynamicColors = listOf(
    0xFF3A86FF, // Cobalt
    0xFF8338EC, // Royal Violet
    0xFFFF006E, // Crimson Rose
    0xFFFB5607, // Tangerine
    0xFFFFBE0B, // Saffron
    0xFF06D6A0, // Mint Teal
    0xFF00B4D8, // Cyan
    0xFF7B9E89  // Sage
)

@Composable
fun SettingsScreen(
    themePreferences: ThemePreferences,
    securityPreferences: SecurityPreferences,
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectCustomColor: (Long) -> Unit,
    onSelectCustomDark: (Boolean) -> Unit,
    onSetPassword: (String, Boolean) -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onRemovePassword: () -> Unit,
    onExportAllBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalMaatanColors.current
    var showSetPasswordDialog by remember { mutableStateOf(false) }

    val biometricAvailable = remember(context) {
        val mgr = BiometricManager.from(context)
        mgr.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.subtleDivider)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "المظهر",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Preview Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.bubbleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "معاينة",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.bubbleSurface,
                            border = BorderStroke(1.dp, ext.bubbleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "تدوينة تجريبية تعكس ألوان المعطن الحالية.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "10:24 ص",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 3 Fixed Themes + Dynamic Custom Option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemePreviewChip(
                                label = AppThemeId.NIGHT.labelAr,
                                swatchColor = Color(0xFFE2AD47),
                                bgSwatch = Color(0xFF0D1117),
                                selected = themePreferences.themeId == AppThemeId.NIGHT,
                                onClick = { onSelectTheme(AppThemeId.NIGHT) },
                                testTag = "theme_night_button"
                            )
                            ThemePreviewChip(
                                label = AppThemeId.PAPER.labelAr,
                                swatchColor = Color(0xFFB4533C),
                                bgSwatch = Color(0xFFF6F1E7),
                                selected = themePreferences.themeId == AppThemeId.PAPER,
                                onClick = { onSelectTheme(AppThemeId.PAPER) },
                                testTag = "theme_paper_button"
                            )
                            ThemePreviewChip(
                                label = AppThemeId.EMERALD.labelAr,
                                swatchColor = Color(0xFF32C4A6),
                                bgSwatch = Color(0xFF0A1615),
                                selected = themePreferences.themeId == AppThemeId.EMERALD,
                                onClick = { onSelectTheme(AppThemeId.EMERALD) },
                                testTag = "theme_emerald_button"
                            )
                            ThemePreviewChip(
                                label = AppThemeId.CUSTOM.labelAr,
                                swatchColor = Color(themePreferences.customSeedColorArgb),
                                bgSwatch = if (themePreferences.customIsDark) Color(0xFF141820) else Color(0xFFF5F7FA),
                                selected = themePreferences.themeId == AppThemeId.CUSTOM,
                                onClick = { onSelectTheme(AppThemeId.CUSTOM) },
                                testTag = "theme_custom_button"
                            )
                        }

                        // Dynamic Color Wheel & Controls
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ديناميكي",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CompactActionPill(
                                        icon = Icons.Rounded.Brightness4,
                                        label = "داكن",
                                        selected = themePreferences.themeId == AppThemeId.CUSTOM && themePreferences.customIsDark,
                                        onClick = { onSelectCustomDark(true) },
                                        testTag = "custom_dark_button"
                                    )
                                    CompactActionPill(
                                        icon = Icons.Rounded.Brightness7,
                                        label = "فاتح",
                                        selected = themePreferences.themeId == AppThemeId.CUSTOM && !themePreferences.customIsDark,
                                        onClick = { onSelectCustomDark(false) },
                                        testTag = "custom_light_button"
                                    )
                                }
                            }

                            DynamicColorPickerWheel(
                                seedColorArgb = themePreferences.customSeedColorArgb,
                                onColorPicked = onSelectCustomColor
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickDynamicColors.forEach { argb ->
                                    val isSelected = themePreferences.customSeedColorArgb == argb &&
                                        themePreferences.themeId == AppThemeId.CUSTOM
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else ext.bubbleBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { onSelectCustomColor(argb) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Security Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.bubbleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "الأمان",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "قفل",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = securityPreferences.lockEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && !securityPreferences.hasPassword) {
                                        showSetPasswordDialog = true
                                    } else {
                                        onToggleLock(enable)
                                    }
                                },
                                modifier = Modifier.testTag("toggle_app_lock_switch")
                            )
                        }

                        if (biometricAvailable) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "بصمة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Switch(
                                    checked = securityPreferences.biometricEnabled,
                                    enabled = securityPreferences.hasPassword,
                                    onCheckedChange = onToggleBiometric,
                                    modifier = Modifier.testTag("toggle_biometric_switch")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactActionPill(
                                icon = Icons.Rounded.Key,
                                label = if (securityPreferences.hasPassword) "تغيير" else "تعيين",
                                selected = true,
                                onClick = { showSetPasswordDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "set_change_password_button"
                            )
                            if (securityPreferences.hasPassword) {
                                CompactActionPill(
                                    icon = Icons.Rounded.Delete,
                                    label = "إزالة",
                                    accentColor = MaterialTheme.colorScheme.error,
                                    onClick = onRemovePassword,
                                    modifier = Modifier.weight(1f),
                                    testTag = "remove_password_button"
                                )
                            }
                        }
                    }
                }

                // Encrypted Backup & Restore Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.bubbleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "النسخ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ملف مضغوط مشفر بـ AES-256 يحفظ المحادثات وجميع الوسائط.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactActionPill(
                                icon = Icons.Rounded.FileUpload,
                                label = "تصدير",
                                selected = true,
                                onClick = onExportAllBackup,
                                modifier = Modifier.weight(1f),
                                testTag = "export_all_backup_button"
                            )
                            CompactActionPill(
                                icon = Icons.Rounded.FileDownload,
                                label = "استعادة",
                                onClick = onRestoreBackup,
                                modifier = Modifier.weight(1f),
                                testTag = "restore_backup_button"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSetPasswordDialog) {
        BackupPasswordDialog(
            title = "الأمان",
            subtitle = "تُحفظ كلمة المرور بتجزئة مشفرة محلياً لقفل التطبيق عند الفتح.",
            requireConfirmation = true,
            confirmLabel = "حفظ",
            onConfirm = { pwd ->
                showSetPasswordDialog = false
                onSetPassword(pwd, biometricAvailable)
            },
            onDismiss = { showSetPasswordDialog = false }
        )
    }
}

@Composable
private fun ThemePreviewChip(
    label: String,
    swatchColor: Color,
    bgSwatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val ext = LocalMaatanColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ext.chipActiveBg else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else ext.bubbleBorder
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(bgSwatch)
                    .border(2.dp, swatchColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ext.chipActiveFg else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DynamicColorPickerWheel(
    seedColorArgb: Long,
    onColorPicked: (Long) -> Unit
) {
    val initialHsv = remember(seedColorArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(Color(seedColorArgb).toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.15f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.35f, 1f)) }

    fun emitColor(h: Float, s: Float, v: Float) {
        val argbInt = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        onColorPicked(argbInt.toLong() and 0xFFFFFFFFL)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val radius = size.width / 2f
                            val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                            val dist = (hypot(dx, dy) / radius).coerceIn(0.1f, 1f)
                            hue = angle
                            saturation = dist
                            emitColor(hue, saturation, value)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val radius = size.width / 2f
                            val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                            val dist = (hypot(dx, dy) / radius).coerceIn(0.1f, 1f)
                            hue = angle
                            saturation = dist
                            emitColor(hue, saturation, value)
                        }
                    }
            ) {
                val r = size.minDimension / 2f
                val sweepColors = listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
                drawCircle(
                    brush = Brush.sweepGradient(sweepColors),
                    radius = r
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, Color.Transparent),
                        radius = r
                    ),
                    radius = r
                )
                val rad = (hue * PI / 180.0).toFloat()
                val markerX = center.x + cos(rad) * saturation * r
                val markerY = center.y + sin(rad) * saturation * r
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(markerX, markerY),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))),
                    radius = 6.dp.toPx(),
                    center = Offset(markerX, markerY)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "تشبع",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = saturation,
                onValueChange = {
                    saturation = it
                    emitColor(hue, saturation, value)
                },
                valueRange = 0.1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.height(28.dp)
            )
            Text(
                text = "سطوع",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = value,
                onValueChange = {
                    value = it
                    emitColor(hue, saturation, value)
                },
                valueRange = 0.35f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.height(28.dp)
            )
        }
    }
}
