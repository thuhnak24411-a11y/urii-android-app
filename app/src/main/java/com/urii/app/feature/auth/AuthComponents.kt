package com.urii.app.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing

enum class NoticeTone { INFO, SUCCESS, WARNING, ERROR }

@Composable
fun UriiBannerNotice(
    message: String,
    tone: NoticeTone,
    modifier: Modifier = Modifier
) {
    val container: Color
    val content: Color
    val icon: ImageVector
    when (tone) {
        NoticeTone.SUCCESS -> {
            container = UriiColors.SuccessContainer
            content = UriiColors.OnSuccessContainer
            icon = Icons.Filled.CheckCircle
        }
        NoticeTone.WARNING -> {
            container = UriiColors.WarningContainer
            content = UriiColors.OnWarningContainer
            icon = Icons.Filled.WarningAmber
        }
        NoticeTone.ERROR -> {
            container = UriiColors.ErrorContainer
            content = UriiColors.OnErrorContainer
            icon = Icons.Filled.ErrorOutline
        }
        NoticeTone.INFO -> {
            container = UriiColors.PrimaryContainer
            content = UriiColors.OnPrimaryContainer
            icon = Icons.Filled.Info
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = UriiSpacing.Md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = content
            )
        }
    }
}

@Composable
fun UriiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = UriiColors.Primary,
            contentColor = UriiColors.OnPrimary,
            disabledContainerColor = UriiColors.Primary.copy(alpha = 0.45f),
            disabledContentColor = UriiColors.OnPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = UriiSpacing.MinTouchTarget)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = UriiColors.OnPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun UriiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (enabled) UriiColors.Primary else UriiColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = UriiColors.SurfaceCard,
            contentColor = UriiColors.Primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = UriiSpacing.MinTouchTarget)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun UriiFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = UriiColors.OnSurface
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            singleLine = true,
            enabled = enabled,
            isError = errorText != null,
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = UriiColors.OnSurfaceVariant) }
            },
            trailingIcon = if (isPassword && onTogglePassword != null) {
                {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu",
                            tint = UriiColors.OnSurfaceVariant
                        )
                    }
                }
            } else {
                null
            },
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UriiColors.SurfaceCard,
                unfocusedContainerColor = UriiColors.SurfaceContainer,
                disabledContainerColor = UriiColors.SurfaceContainer,
                focusedBorderColor = UriiColors.Primary,
                unfocusedBorderColor = UriiColors.OutlineVariant,
                errorBorderColor = UriiColors.Error,
                cursorColor = UriiColors.Primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = UriiColors.Error
            )
        }
    }
}

/**
 * Matches `guest-auth-sheet` from Google Stitch (`trang_ch_urii/code.html`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestAuthBottomSheet(
    onDismiss: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    title: String = "Đăng nhập tài khoản Urii",
    description: String = "Bạn đang xem với tư cách khách. Hãy đăng nhập hoặc tạo tài khoản để lưu đơn hàng, địa chỉ giao nhận và map yêu thích."
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = UriiColors.SurfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UriiSpacing.Xl)
                .padding(bottom = UriiSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Sm),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.PrimaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonOutline,
                            contentDescription = null,
                            tint = UriiColors.Primary,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = UriiColors.OnSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Đóng",
                        tint = UriiColors.OnSurface
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = UriiSpacing.Xs),
                horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)
            ) {
                UriiPrimaryButton(
                    text = "Đăng nhập",
                    onClick = onLoginClick,
                    modifier = Modifier.weight(1f)
                )
                UriiSecondaryButton(
                    text = "Đăng ký",
                    onClick = onRegisterClick,
                    modifier = Modifier.weight(1f)
                )
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "Tiếp tục khám phá",
                    style = MaterialTheme.typography.labelLarge,
                    color = UriiColors.OnSurfaceVariant
                )
            }
        }
    }
}
