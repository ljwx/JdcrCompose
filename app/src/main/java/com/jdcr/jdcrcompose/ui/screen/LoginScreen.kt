package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.ui.unit.dp
import com.jdcr.jdcrcompose.auth.DemoAuthService.Companion.DEMO_ACCOUNT
import com.jdcr.jdcrcompose.auth.DemoAuthService.Companion.DEMO_CODE
import com.jdcr.jdcrcompose.auth.DemoAuthService.Companion.DEMO_PASSWORD
import com.jdcr.jdcrcompose.auth.DemoAuthService.Companion.DEMO_PHONE
import com.jdcr.jdcrcompose.auth.DemoAuthService.Companion.LOCAL_PROFILE
import com.jdcr.jdcrcompose.data.ProductCatalog
import com.jdcr.jdcrcompose.ui.component.*
import com.jdcr.navigation.common.auth.*

@Composable
internal fun LoginScreen(options: LoginOptions, state: AuthLoginState, onLogin: (AuthLoginType) -> Unit, onLeave: () -> Unit) {
    var method by rememberSaveable { mutableStateOf(options.initialMethod.value) }
    val busy = state is AuthLoginState.Loading
    val phone = method == LoginMethod.Phone.value
    val account = remember(method) { TextFieldState(if (phone) DEMO_PHONE else DEMO_ACCOUNT) }
    val code = remember(method) { TextFieldState(if (phone) DEMO_CODE else DEMO_PASSWORD) }
    var attempted by remember(method) { mutableStateOf(false) }
    LaunchedEffect(account.text, code.text) { attempted = false }
    StoreFrame("登录", back = onLeave) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Artwork(ProductCatalog.products.first(), Modifier.size(124.dp))
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(when (options.reason) {
                    LoginReason.SessionExpired -> "登录已过期"
                    LoginReason.ProtectedRoute -> "登录后继续查看"
                    else -> "欢迎来到日用精选"
                }, style = MaterialTheme.typography.headlineMedium)
                Hint("只使用本机演示账号。无需注册，不发送短信，请勿输入真实信息。")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(LoginMethod.Social to "一键登录", LoginMethod.Account to "账号", LoginMethod.Phone to "验证码")
                        .forEach { (value, label) ->
                            FilterChip(method == value.value, { method = value.value; attempted = false },
                                { Text(label) }, enabled = !busy,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ))
                        }
                }
                if (method != LoginMethod.Social.value) {
                    LoginField(if (phone) "手机号" else "账号", account, !busy, number = phone)
                    LoginField(if (phone) "验证码" else "密码", code, !busy, number = phone, secret = !phone)
                    Hint(if (phone) "演示号码  $DEMO_PHONE    验证码  $DEMO_CODE" else "演示账号  $DEMO_ACCOUNT    密码  $DEMO_PASSWORD")
                }
                if (attempted && state is AuthLoginState.Error) {
                    Text(state.throwable.message ?: "登录失败，请重试", color = MaterialTheme.colorScheme.error)
                }
                Primary(if (busy) "正在登录…" else "使用演示账号登录", Modifier.fillMaxWidth(),
                    !busy && account.text.isNotBlank() && code.text.isNotBlank()) {
                    attempted = true
                    onLogin(when (method) {
                        LoginMethod.Phone.value -> AuthLoginType.SMS(account.text.toString(), code.text.toString())
                        LoginMethod.Account.value -> AuthLoginType.Account(account.text.toString(), code.text.toString())
                        else -> AuthLoginType.Social(LOCAL_PROFILE)
                    })
                }
                TextButton(onLeave, Modifier.align(Alignment.CenterHorizontally), enabled = !busy) { Text("暂不登录，回到精选") }
            }
        }
    }
}

@Composable
private fun LoginField(label: String, value: TextFieldState, enabled: Boolean, number: Boolean, secret: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
    Row(Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(12.dp)).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.widthIn(min = 64.dp), style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant)
        val field = Modifier.weight(1f).semantics { contentDescription = label }.padding(8.dp, 14.dp)
        if (secret) {
            BasicSecureTextField(value, field, enabled = enabled, textStyle = style, cursorBrush = SolidColor(colors.primary))
        } else {
            BasicTextField(value, field, enabled = enabled, textStyle = style, cursorBrush = SolidColor(colors.primary),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))
        }
    }
}
