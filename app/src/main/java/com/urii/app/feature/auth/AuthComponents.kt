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
import androidx.compose.ui.text.font.FontWeight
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
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(0.8.dp, content.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = UriiSpacing.Md, vertical = 11.dp),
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
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = UriiColors.Primary,
            contentColor = UriiColors.OnPrimary,
            disabledContainerColor = UriiColors.Primary.copy(alpha = 0.45f),
            disabledContentColor = UriiColors.OnPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = UriiColors.OnPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold
            )
        )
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
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.2.dp, if (enabled) UriiColors.Primary.copy(alpha = 0.72f) else UriiColors.SoftCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = UriiColors.SurfaceCard,
            contentColor = UriiColors.Primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold
            )
        )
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
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = UriiColors.OnSurface
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant.copy(alpha = 0.65f)
                )
            },
            singleLine = true,
            enabled = enabled,
            isError = errorText != null,
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = UriiColors.Primary.copy(alpha = 0.75f)) }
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
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UriiColors.SurfaceCard,
                unfocusedContainerColor = UriiColors.SoftInputBg,
                disabledContainerColor = UriiColors.SoftInputBg,
                focusedBorderColor = UriiColors.Primary,
                unfocusedBorderColor = UriiColors.SoftCardBorder,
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
        containerColor = UriiColors.Surface,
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
                        border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonOutline,
                            contentDescription = null,
                            tint = UriiColors.Primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = UriiColors.Primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Đóng",
                        tint = UriiColors.OnSurfaceVariant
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
