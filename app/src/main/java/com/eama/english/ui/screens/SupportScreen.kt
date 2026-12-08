package com.eama.english.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eama.english.ui.theme.Cjk
import com.eama.english.ui.theme.serifRun

/**
 * 自愿支持页（开源版本）。
 *
 * 原始构建里曾包含一张微信收款码。公开源码版本不包含任何收款码、
 * 付款链接或相关图片：这些属于个人财务信息，只保留在作者的本地构建中。
 * 本页只说明项目免费、功能不设门槛，不提供任何付款入口。
 */
@Composable
fun SupportScreen() {
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(0.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            scheme.primaryContainer,
                            lerp(scheme.primaryContainer, scheme.tertiaryContainer, 0.32f),
                        ),
                    )
                )
                .padding(horizontal = 20.dp, vertical = 13.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(scheme.secondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = scheme.onSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        serifRun("Eama 一直免费", "Eama"),
                        style = Cjk.display,
                        color = scheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "无论是否支持，功能都不会有任何差别。",
                    style = Cjk.lead,
                    color = scheme.onPrimaryContainer,
                )
            }
        }

        ValuePoint(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            tint = scheme.primary,
            title = serifRun("10 个真实生活场景", "10"),
            detail = "本机词库 + 规则引擎生成，随时换一批。",
        )
        ValuePoint(
            icon = Icons.Default.RecordVoiceOver,
            tint = scheme.tertiary,
            title = AnnotatedString("内置高质量离线语音"),
            detail = "模型就在安装包里，不用另外下载语音包。",
        )
        ValuePoint(
            icon = Icons.Default.CheckCircle,
            tint = scheme.secondary,
            title = AnnotatedString("全部功能一视同仁"),
            detail = "收藏、朗读、对话小测，免费用户一个都不少。",
        )

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(scheme.surface)
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "开源版本不包含收款码",
                    style = Cjk.title,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "为了不公开个人收款信息，公开源码中已移除收款码、付款链接和分享逻辑。" +
                        "这不影响任何学习功能；本页也不再提供付款入口。",
                    style = Cjk.body,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text(
            serifRun("Eama 开源，协议 GPL-3.0。", "Eama"),
            style = Cjk.micro,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

/** 一条价值说明：左侧一个圆形色块图标，右侧标题加一行说明。 */
@Composable
private fun ValuePoint(
    icon: ImageVector,
    tint: Color,
    title: AnnotatedString,
    detail: String,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceVariant)
            .padding(horizontal = 13.dp, vertical = 10.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = Cjk.title,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                detail,
                style = Cjk.caption,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}
