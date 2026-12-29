package com.urii.app.feature.account

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.urii.app.core.datastore.UriiSettingsStore
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiConfirmWarningDialog
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.data.UriiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val settingsStore: UriiSettingsStore,
    private val repo: UriiRepository
) : ViewModel() {
    fun syncSettingsToBackend() {
        val s = settingsStore.settings.value
        viewModelScope.launch {
            repo.updateProfile(
                com.urii.app.data.UpdateProfileRequest(
                    settings = com.urii.app.data.UserSettingsDto(
                        themeMode = s.themeMode,
                        language = s.language,
                        notifOrders = s.notifOrders,
                        notifPromo = s.notifPromo,
                        notifCommunity = s.notifCommunity,
                        gameSoundEnabled = s.gameSoundEnabled
                    )
                )
            )
        }
    }

    fun clearCache(): String {
        repo.clearMemoryCaches()
        val freedBytes = settingsStore.clearAppCache()
        val mb = freedBytes / (1024.0 * 1024.0)
        return if (mb >= 0.1) "Đã dọn %.1f MB bộ nhớ đệm.".format(mb) else "Đã dọn sạch bộ nhớ đệm."
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settingsStore.settings.collectAsStateWithLifecycle()
    var confirmClearCache by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    if (confirmClearCache) {
        UriiConfirmWarningDialog(
            title = "Xóa bộ nhớ đệm?",
            message = "Ứng dụng sẽ dọn dữ liệu ảnh tạm và danh mục đã lưu cache để giải phóng dung lượng. Tài khoản, giỏ hàng và Xu Urii của bạn vẫn được giữ nguyên.",
            confirmLabel = "Xóa cache",
            isDestructive = false,
            onConfirm = {
                confirmClearCache = false
                onShowMessage(viewModel.clearCache())
            },
            onDismiss = { confirmClearCache = false }
        )
    }

    if (confirmDeleteAccount) {
        UriiConfirmWarningDialog(
            title = "Yêu cầu xóa tài khoản?",
            message = "Hành động này sẽ gửi yêu cầu xóa vĩnh viễn tài khoản và dữ liệu cá nhân tới uriiuicathegioi@gmail.com (xử lý trong vòng 7 ngày làm việc). Bạn có chắc chắn muốn tiếp tục?",
            confirmLabel = "Gửi yêu cầu xóa",
            isDestructive = true,
            onConfirm = {
                confirmDeleteAccount = false
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:uriiuicathegioi@gmail.com".toUri()
                    putExtra(Intent.EXTRA_SUBJECT, "[Urii Shopping] Yêu cầu xóa tài khoản")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Xin chào đội ngũ Urii,\nTôi muốn yêu cầu xóa vĩnh viễn tài khoản Urii Shopping và toàn bộ dữ liệu cá nhân liên quan."
                    )
                }
                val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
                if (launched) {
                    onShowMessage("Đã mở ứng dụng email để gửi yêu cầu xóa tài khoản.")
                } else {
                    onShowMessage("Vui lòng gửi email tới uriiuicathegioi@gmail.com để xóa tài khoản.")
                }
                onLogout()
            },
            onDismiss = { confirmDeleteAccount = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        UriiTopBar(com.urii.app.core.designsystem.UriiStrings.t("Cài đặt", "Settings"), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Mode
            SettingsSectionCard(title = com.urii.app.core.designsystem.UriiStrings.t("Giao diện", "Appearance"), icon = Icons.Filled.DarkMode) {
                Text(
                    com.urii.app.core.designsystem.UriiStrings.t("Chế độ sáng / tối", "Light / Dark mode"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "light" to com.urii.app.core.designsystem.UriiStrings.t("Sáng", "Light"),
                        "dark" to com.urii.app.core.designsystem.UriiStrings.t("Tối", "Dark")
                    ).forEach { (id, label) ->
                        val active = settings.themeMode == id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) UriiColors.Primary else UriiColors.HeroCream,
                            border = BorderStroke(0.9.dp, if (active) UriiColors.Primary else UriiColors.SoftCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    viewModel.settingsStore.setThemeMode(id)
                                    viewModel.syncSettingsToBackend()
                                    onShowMessage(com.urii.app.core.designsystem.UriiStrings.t("Đã đổi giao diện: $label", "Theme changed: $label"))
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) UriiColors.OnPrimary else UriiColors.PrimaryDark
                                )
                            }
                        }
                    }
                }
            }

            // Language
            SettingsSectionCard(title = com.urii.app.core.designsystem.UriiStrings.t("Ngôn ngữ", "Language"), icon = Icons.Filled.Language) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "vi" to "Tiếng Việt",
                        "en" to "English"
                    ).forEach { (id, label) ->
                        val active = settings.language == id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) UriiColors.Primary else UriiColors.HeroCream,
                            border = BorderStroke(0.9.dp, if (active) UriiColors.Primary else UriiColors.SoftCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    viewModel.settingsStore.setLanguage(id)
                                    com.urii.app.core.designsystem.UriiStrings.language = id
                                    viewModel.syncSettingsToBackend()
                                    onShowMessage(
                                        if (id == "vi") "Đã chuyển sang Tiếng Việt"
                                        else "Switched language to English!"
                                    )
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) UriiColors.OnPrimary else UriiColors.PrimaryDark
                                )
                            }
                        }
                    }
                }
            }

            // Notifications
            SettingsSectionCard(title = com.urii.app.core.designsystem.UriiStrings.t("Thông báo", "Notifications"), icon = Icons.Filled.NotificationsActive) {
                SettingsToggleRow(
                    label = com.urii.app.core.designsystem.UriiStrings.t("Cập nhật đơn hàng & vận chuyển", "Order & shipping updates"),
                    checked = settings.notifOrders,
                    onCheckedChange = { viewModel.settingsStore.setNotifOrders(it); viewModel.syncSettingsToBackend() }
                )
                HorizontalDivider(color = UriiColors.OutlineVariant.copy(alpha = 0.6f))
                SettingsToggleRow(
                    label = com.urii.app.core.designsystem.UriiStrings.t("Khuyến mãi & Voucher mới", "Promotions & new vouchers"),
                    checked = settings.notifPromo,
                    onCheckedChange = { viewModel.settingsStore.setNotifPromo(it); viewModel.syncSettingsToBackend() }
                )
                HorizontalDivider(color = UriiColors.OutlineVariant.copy(alpha = 0.6f))
                SettingsToggleRow(
                    label = com.urii.app.core.designsystem.UriiStrings.t("Tương tác cộng đồng Blog", "Community blog activity"),
                    checked = settings.notifCommunity,
                    onCheckedChange = { viewModel.settingsStore.setNotifCommunity(it); viewModel.syncSettingsToBackend() }
                )
            }

            // Experience & Storage
            SettingsSectionCard(title = com.urii.app.core.designsystem.UriiStrings.t("Trải nghiệm & Bộ nhớ", "Experience & Storage"), icon = Icons.AutoMirrored.Filled.VolumeUp) {
                SettingsToggleRow(
                    label = com.urii.app.core.designsystem.UriiStrings.t("Âm thanh trò chơi Urii Game", "Urii Game sound & music"),
                    checked = settings.gameSoundEnabled,
                    onCheckedChange = { viewModel.settingsStore.setGameSoundEnabled(it); viewModel.syncSettingsToBackend() }
                )
                HorizontalDivider(color = UriiColors.OutlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmClearCache = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.CleaningServices, null, tint = UriiColors.Primary, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Xóa bộ nhớ đệm", "Clear cache"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Giúp giải phóng dung lượng ảnh & dữ liệu tạm", "Free up cached images & temp data"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // App info & Danger zone
            SettingsSectionCard(title = com.urii.app.core.designsystem.UriiStrings.t("Thông tin ứng dụng", "App Information"), icon = Icons.Filled.Info) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(com.urii.app.core.designsystem.UriiStrings.t("Phiên bản", "Version"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Urii Shopping v$versionName", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = UriiColors.ErrorContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, UriiColors.Error.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { confirmDeleteAccount = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.DeleteForever, null, tint = UriiColors.Error, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Xóa tài khoản", "Delete Account"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Error)
                        Text(
                            com.urii.app.core.designsystem.UriiStrings.t("Gửi yêu cầu xóa vĩnh viễn dữ liệu cá nhân theo chính sách", "Request permanent deletion of personal data"),
                            style = MaterialTheme.typography.bodySmall,
                            color = UriiColors.OnErrorContainer
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UriiColors.Error)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.9.dp, UriiColors.OutlineVariant.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = UriiColors.Primary, modifier = Modifier.size(19.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = UriiColors.OnPrimary,
                checkedTrackColor = UriiColors.Primary
            )
        )
    }
}
