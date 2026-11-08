package com.sona.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.sona.music.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        TopAppBar(title = { Text("关于 Sona") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回") }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Sona", style = MaterialTheme.typography.headlineMedium)
            Text("版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）", style = MaterialTheme.typography.bodyLarge)
            Text("一个使用 Kotlin、Jetpack Compose、Material 3 和 Media3 构建的音乐播放器。", style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text("项目与反馈", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { uriHandler.openUri("https://github.com/lrm-com/Sona") }) { Text("查看项目") }
            TextButton(onClick = { uriHandler.openUri("https://github.com/lrm-com/Sona/issues") }) { Text("反馈问题") }
            HorizontalDivider()
            Text("使用的组件", style = MaterialTheme.typography.titleMedium)
            Text("AndroidX、Coil、OkHttp、Kotlin。相关许可请参阅各组件的官方项目。", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
