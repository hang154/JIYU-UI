package ai.decisionos.nubi.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Host capabilities affect presentation only. The transport must enforce its own policy. */
interface NubiPairingPort {
    val pairingVisible: Boolean
    val policyUrl: String
    @Composable fun Pairing()
    fun closePairing()
}

val LocalAgentPolicy = staticCompositionLocalOf<String?> { null }


@Composable
fun NubiDevicePairing(name: String, fingerprint: String, candidate: String?, error: String?,
                      export: () -> Unit, choose: () -> Unit, confirm: () -> Unit, cancel: () -> Unit) {
    NubiMuseTheme {
        Box(Modifier.fillMaxSize().background(MuseColors.Canvas), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 460.dp).systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Image(painterResource(R.drawable.nubi_avatar_idle), null, Modifier.size(74.dp))
                Text(name, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MuseColors.TextPrimary)
                val reviewing = candidate != null
                Text(if (reviewing) "연결 파일 확인" else "내 PC와 연결하기",
                    color = MuseColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(if (reviewing) "내 PC가 표시한 파일 지문과 아래 값이 모두 일치할 때만 연결하세요."
                    else "이 기기의 공개키를 PC에 전달한 뒤 PC에서 만든 연결 파일을 가져오세요. 연결 전에는 메시지를 보내지 않아요.",
                    color = MuseColors.TextSecondary, fontSize = 15.sp, lineHeight = 23.sp)
                Surface(shape = MaterialTheme.shapes.large, color = MuseColors.Surface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (reviewing) "연결 파일 지문" else "내 기기 지문", color = MuseColors.Link)
                        Text((candidate ?: fingerprint).chunked(16).joinToString("\n"),
                            fontFamily = FontFamily.Monospace, fontSize = 15.sp, color = MuseColors.TextPrimary)
                    }
                }
                PolicyLink()
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(if (reviewing) confirm else export, Modifier.fillMaxWidth(), enabled = fingerprint.isNotBlank()) {
                    Text(if (reviewing) "지문이 같아요 · 연결" else "공개키 파일 저장")
                }
                OutlinedButton(if (reviewing) cancel else choose, Modifier.fillMaxWidth(), enabled = fingerprint.isNotBlank()) {
                    Text(if (reviewing) "취소" else "연결 파일 가져오기")
                }
            }
        }
    }
}

@Composable
internal fun PolicyLink() {
    val url = LocalAgentPolicy.current ?: return
    val handler = androidx.compose.ui.platform.LocalUriHandler.current
    TextButton(onClick = { runCatching { handler.openUri(url) } }) {
        Text("개인정보 처리방침")
    }
}
