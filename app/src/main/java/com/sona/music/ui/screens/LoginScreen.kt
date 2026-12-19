package com.sona.music.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.sona.music.data.KugouDirectClient
import com.sona.music.data.KugouAccountSelectionRequired
import com.sona.music.data.KugouLoginCandidate
import com.sona.music.ui.components.SonaCircularProgressIndicator
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.sona.music.ui.theme.GroupPosition
import com.sona.music.ui.theme.SonaUi

private enum class LoginMethod(val label: String) {
    CONCEPT_QR("概念版扫码"),
    SMS("短信验证码"),
    WECHAT("微信扫码"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(client: KugouDirectClient, onBack: () -> Unit, onLogin: () -> Unit) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selected = LoginMethod.entries[selectedIndex]

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        TopAppBar(
            title = { Text("登录酷狗") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
            },
        )
        TabRow(selectedTabIndex = selectedIndex) {
            LoginMethod.entries.forEachIndexed { index, method ->
                Tab(
                    selected = selectedIndex == index,
                    onClick = { selectedIndex = index },
                    text = { Text(method.label, maxLines = 1) },
                )
            }
        }
        when (selected) {
            LoginMethod.CONCEPT_QR -> ConceptQrLogin(client, onLogin)
            LoginMethod.SMS -> SmsLogin(client, onLogin)
            LoginMethod.WECHAT -> WeChatLogin(client, onLogin)
        }
    }
}

@Composable
private fun ConceptQrLogin(client: KugouDirectClient, onLogin: () -> Unit) {
    var refreshToken by remember { mutableIntStateOf(0) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf("正在生成二维码") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshToken) {
        qrBitmap = null
        errorText = null
        statusText = "正在生成二维码"
        runCatching {
            val ticket = client.createQrTicket()
            qrBitmap = createQrBitmap(ticket.url)
            statusText = "等待扫码"
            while (true) {
                delay(2500)
                val result = client.checkQr(ticket)
                when (result.status) {
                    0 -> {
                        statusText = "二维码已过期"
                        return@runCatching
                    }
                    1 -> statusText = "等待扫码"
                    2 -> statusText = "请在酷狗概念版中确认"
                    4 -> {
                        statusText = "登录成功"
                        onLogin()
                        return@runCatching
                    }
                }
            }
        }.onFailure {
            errorText = it.message ?: "二维码加载失败"
            statusText = "登录暂不可用"
        }
    }

    QrLoginContent(
        qrBitmap = qrBitmap,
        status = statusText,
        hint = errorText ?: "使用酷狗概念版扫描并确认登录",
        isError = errorText != null,
        canRetry = errorText != null || statusText == "二维码已过期",
        onRetry = { refreshToken++ },
    )
}

@Composable
private fun WeChatLogin(client: KugouDirectClient, onLogin: () -> Unit) {
    var refreshToken by remember { mutableIntStateOf(0) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf("正在连接微信") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshToken) {
        qrBitmap = null
        errorText = null
        statusText = "正在连接微信"
        runCatching {
            val ticket = client.createWxTicket()
            qrBitmap = createQrBitmap(ticket.url)
            statusText = "等待微信扫码"
            while (true) {
                val result = client.checkWx(ticket)
                when (result.status) {
                    408 -> statusText = "等待微信扫码"
                    404 -> statusText = "已扫码，请在微信中确认"
                    403 -> {
                        statusText = "已取消登录"
                        return@runCatching
                    }
                    402 -> {
                        statusText = "二维码已过期"
                        return@runCatching
                    }
                    405 -> {
                        check(result.session != null) { "微信授权后未能登录酷狗" }
                        statusText = "登录成功"
                        onLogin()
                        return@runCatching
                    }
                }
                delay(2500)
            }
        }.onFailure {
            errorText = it.message ?: "微信登录失败"
            statusText = "微信登录暂不可用"
        }
    }

    QrLoginContent(
        qrBitmap = qrBitmap,
        status = statusText,
        hint = errorText ?: "使用微信扫描并确认登录",
        isError = errorText != null,
        canRetry = errorText != null || statusText == "二维码已过期" || statusText == "已取消登录",
        onRetry = { refreshToken++ },
    )
}

@Composable
private fun SmsLogin(client: KugouDirectClient, onLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var mobile by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var countdown by rememberSaveable { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var accountChoices by remember { mutableStateOf<List<KugouLoginCandidate>>(emptyList()) }

    fun submitLogin(userId: Long? = null) {
        scope.launch {
            busy = true
            message = null
            runCatching { client.loginBySms(mobile, code, userId) }
                .onSuccess { onLogin() }
                .onFailure { error ->
                    if (error is KugouAccountSelectionRequired && error.accounts.isNotEmpty()) {
                        accountChoices = error.accounts
                        message = "这个手机号绑定了多个账号，请选择一个"
                    } else {
                        message = error.message?.take(120) ?: "登录失败"
                    }
                }
            busy = false
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown--
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("短信验证码登录", style = MaterialTheme.typography.headlineSmall)
        Text(
            "验证码将发送到酷狗账号绑定的手机号",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it.filter(Char::isDigit).take(11) },
            label = { Text("手机号") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(8) },
                label = { Text("验证码") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                enabled = !busy && countdown == 0 && mobile.length == 11,
                onClick = {
                    scope.launch {
                        busy = true
                        message = null
                        runCatching { client.sendSmsCode(mobile) }
                            .onSuccess {
                                countdown = 60
                                message = "验证码已发送"
                                accountChoices = emptyList()
                            }
                            .onFailure { message = it.message?.take(120) ?: "验证码发送失败" }
                        busy = false
                    }
                },
            ) {
                Text(if (countdown > 0) "${countdown}s" else "获取验证码")
            }
        }
        if (message != null) {
            Text(
                message.orEmpty(),
                color = if (message == "验证码已发送") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
        if (accountChoices.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accountChoices.forEach { account ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) { submitLogin(account.userId) },
                        shape = SonaUi.groupedShape(GroupPosition.SINGLE),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                if (account.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = account.avatarUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(account.nickname, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "酷狗 ID ${account.userId}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            Text("选择", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Button(
            enabled = !busy && mobile.length == 11 && code.isNotBlank(),
            onClick = {
                accountChoices = emptyList()
                submitLogin()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(50.dp),
        ) {
            if (busy) SonaCircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            else Text("登录")
        }
    }
}

@Composable
private fun QrLoginContent(
    qrBitmap: Bitmap?,
    status: String,
    hint: String,
    isError: Boolean,
    canRetry: Boolean,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(208.dp)
                .clip(SonaUi.groupedShape(GroupPosition.SINGLE))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            when {
                qrBitmap != null -> Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "登录二维码",
                    modifier = Modifier.size(184.dp),
                )
                isError -> Icon(
                    Icons.Rounded.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(112.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> SonaCircularProgressIndicator()
            }
        }
        Text(status, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 24.dp))
        Text(
            hint,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (canRetry) {
            Button(onClick = onRetry, modifier = Modifier.padding(top = 24.dp)) { Text("重新获取") }
        }
        Spacer(Modifier.height(40.dp))
    }
}

private fun createQrBitmap(content: String): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 512, 512)
    val pixels = IntArray(512 * 512)
    for (y in 0 until 512) {
        for (x in 0 until 512) {
            pixels[y * 512 + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    return Bitmap.createBitmap(pixels, 512, 512, Bitmap.Config.ARGB_8888)
}
