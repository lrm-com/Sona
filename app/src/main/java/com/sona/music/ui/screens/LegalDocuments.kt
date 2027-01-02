// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sona.music.ui.components.SonaTextButton
import com.sona.music.ui.theme.SonaUi

internal const val USER_AGREEMENT = """Sona 用户协议

运营者：个人开发者。联系方式：lrm-com@outlook.com。
Sona 是独立的第三方酷狗音乐概念客户端，不是酷狗官方产品。使用在线功能需要网络，登录和音乐内容由第三方服务提供，其可用性、权限、收费和内容受该服务的规则约束。请仅在有权使用的范围内访问、播放和管理内容，不得侵犯他人权利或滥用服务。
本软件按 GPL-3.0-or-later 发布，第三方内容、商标及组件各有其权利和许可。本协议不授予音乐及其他第三方内容的权利。您可以停止使用并卸载应用；法律规定的权利不受本协议限制。
更新日期：2026 年 12 月 5 日。"""

internal const val PRIVACY_POLICY = """Sona 隐私政策

运营者：个人开发者；联系邮箱：lrm-com@outlook.com。我们仅为提供您选择的功能处理必要的信息。
设备本地保存设置、播放队列、缓存及登录会话；登录后，本应用向酷狗服务请求账号资料、歌单、历史及播放相关数据，用于显示和操作。搜索词、歌曲标识、歌单操作及网络请求所必需的网络信息会发送给提供服务的第三方。第三方如何处理信息，适用其自身隐私政策；请在使用前了解。
桌面歌词仅在您主动启用并授予悬浮窗权限后显示；可在系统设置撤销。应用不会因拒绝该可选权限而阻止其他功能。退出登录可清除本地会话；清除应用数据或卸载可删除本地数据。第三方服务保存的信息需通过相应服务的渠道处理。
您可以联系上述邮箱咨询、申请访问、更正、删除个人信息或撤回同意；我们将依法处理。停止使用或清除应用数据可撤回对本应用处理的同意，但不影响撤回前已进行的处理。未成年人应在监护人指导下阅读并使用。
更新日期：2026 年 12 月 5 日。"""

/**
 * 协议 / 隐私政策展示。
 *
 * 原来用 `AlertDialog` 装整篇法律文本：对话框在手机上只有半屏高、正文挤在 420dp 的
 * 小滚动区里，字号与行距都被压扁，是典型的"长内容误用 dialog"。改成底部弹层：
 * 宽高都更充裕、可以滚动、关闭手势与系统一致。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun LegalDocumentDialog(title: String, content: String, onDismiss: () -> Unit) {
    ModalBottomSheet(
        shape = SonaUi.sheetShape,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            )
            SonaTextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
            ) { Text("关闭") }
        }
    }
}
