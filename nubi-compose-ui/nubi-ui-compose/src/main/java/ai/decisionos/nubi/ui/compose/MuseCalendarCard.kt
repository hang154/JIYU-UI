// Lucian UX/UI Prompt #059 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#059
package ai.decisionos.nubi.ui.compose

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlin.random.Random

@Immutable
data class NubiCalendarCard(
    val id: String, val title: String, val start: String, val end: String,
    val zone: String, val place: String, val allDay: Boolean, val reminder: Int,
    val target: String, val status: String,
) {
    val interactive get() = status == "pending" || status == "saving"
    val time: String get() {
        val date = start.take(10)
        val until = if (end.take(10) == date) "" else end.take(10) + " "
        return if (allDay) "$date · 종일" else
            "$date  "+start.drop(11).take(5)+" – "+until+end.drop(11).take(5)
    }
}

private val motion059 = CubicBezierEasing(.34f,1.45f,.64f,1f)

@Composable
internal fun MuseCalendarCard(card: NubiCalendarCard, decide: (String, Boolean) -> Unit) {
    val c = MuseColors
    val pending = card.status == "pending"
    val colors = listOf(c.AccentGreen,c.Warning,c.AccentDanger)
    val labels = listOf("참석","미정","불참")
    var selection by rememberSaveable(card.id) { mutableIntStateOf(-1) }
    var burst by remember(card.id) { mutableIntStateOf(0) }
    val focus = remember { List(3) { FocusRequester() } }
    fun choose(index: Int) {
        if (!pending || index == selection) return
        selection = index
        if (index == 0) burst++
    }
    Column(Modifier.widthIn(max=340.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp))
        .background(c.Surface).border(1.dp,c.Hairline,RoundedCornerShape(30.dp))) {
        Box(Modifier.fillMaxWidth().height(if(pending) 128.dp else 86.dp)
            .background(Brush.linearGradient(listOf(Color(0xff22c3a6),Color(0xff3d8bff),Color(0xff7b61ff))))) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.radialGradient(listOf(Color.White.copy(.45f),Color.Transparent),
                    Offset(size.width-36.dp.toPx(),0f),120.dp.toPx()))
                for (i in -10..10) {
                    val x=size.width/2+i*22.dp.toPx()
                    drawLine(Color.White.copy(.14f), Offset(x,size.height-35.dp.toPx()),
                        Offset(x+i*5.dp.toPx(),size.height),2.dp.toPx())
                }
            }
            Column(Modifier.padding(start=18.dp,top=if(pending) 18.dp else 12.dp).size(56.dp,62.dp)
                .background(Color.White,RoundedCornerShape(14.dp)),Arrangement.Center,Alignment.CenterHorizontally) {
                Text(card.start.substring(5,7).trimStart('0')+"월",color=Color(0xffcf3644),fontSize=12.sp,fontWeight=FontWeight.Bold)
                Text(card.start.substring(8,10),fontWeight=FontWeight.ExtraBold,color=Color(0xff16151b),fontSize=24.sp)
            }
            Text(card.target,Modifier.align(Alignment.TopEnd).padding(start=82.dp,end=16.dp,top=18.dp)
                .background(Color.White.copy(.22f),CircleShape).padding(horizontal=10.dp,vertical=4.dp),
                color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Bold)
        }
        Column(Modifier.padding(horizontal=18.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text(card.title,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,color=c.TextPrimary)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Icon(MuseIcons.Clock,null,Modifier.size(15.dp),tint=c.TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text(card.time,color=c.TextSecondary,fontSize=13.sp)
            }
            Text(listOf(card.place,card.zone,if(card.reminder<0)"알림 없음" else "알림 ${card.reminder}분 전")
                .filter { it.isNotBlank() }.joinToString(" · "),fontSize=12.sp,color=c.TextMuted)
            if (!pending) {
                Text(when(card.status) {
                    "applied" -> "달력에 추가했어요"
                    "declined" -> "일정 추가를 취소했어요"
                    "expired" -> "확인 시간이 지났어요"
                    "saving" -> "달력에 추가하는 중…"
                    else -> "저장 결과를 확인하지 못했어요"
                },Modifier.semantics { liveRegion=LiveRegionMode.Polite },fontWeight=FontWeight.Bold,
                    color=if(card.status=="applied") c.AccentGreen else c.TextSecondary)
                return@Column
            }
            val yes = selection==0
            Row(Modifier.fillMaxWidth().heightIn(min=40.dp),verticalAlignment=Alignment.CenterVertically) {
                AnimatedVisibility(yes, enter=expandHorizontally(tween(500,easing=motion059))+fadeIn(tween(300))+
                    scaleIn(tween(500,easing=motion059),initialScale=.3f),exit=shrinkHorizontally(tween(500,easing=motion059))+fadeOut(tween(300))) {
                    Box(Modifier.padding(end=8.dp).size(36.dp).background(
                        Brush.linearGradient(listOf(Color(0xffffb547),Color(0xffff6b8b))), CircleShape),Alignment.Center) {
                        Text("나",color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp)
                    }
                }
                Text("내 응답  ",color=c.TextSecondary,fontSize=13.sp)
                AnimatedContent(if(yes)1 else 0,transitionSpec={
                    val d=if(targetState==1)1 else -1
                    slideInVertically(tween(600,easing=motion059)){it*d} togetherWith
                        slideOutVertically(tween(600,easing=motion059)){-it*d}
                },label="참석 수") { Text("$it",color=c.TextPrimary,fontWeight=FontWeight.Bold) }
                Text("명 참석",color=c.TextSecondary,fontSize=13.sp)
            }
            Box {
                Row(Modifier.fillMaxWidth().background(c.SurfaceElevated,RoundedCornerShape(16.dp))
                    .padding(4.dp).selectableGroup().semantics { contentDescription="참석 여부" }) {
                    labels.forEachIndexed { index,label ->
                        val active = selection == index
                        var focused by remember { mutableStateOf(false) }
                        Box(Modifier.weight(1f).heightIn(min=46.dp).focusRequester(focus[index])
                            .onFocusChanged { focused=it.isFocused }
                            .onPreviewKeyEvent {
                                val step=when(it.key) {
                                    Key.DirectionRight -> 1
                                    Key.DirectionLeft -> -1
                                    else -> return@onPreviewKeyEvent false
                                }
                                if(it.type==KeyEventType.KeyDown) {
                                    val next=(index+step+3)%3
                                    choose(next);focus[next].requestFocus()
                                }
                                true
                            }.clip(RoundedCornerShape(12.dp)).background(if(active)colors[index] else Color.Transparent)
                            .then(if(focused)Modifier.border(2.dp,c.AccentBlue,RoundedCornerShape(12.dp)) else Modifier)
                            .selectable(active,role=Role.RadioButton){choose(index)},Alignment.Center) {
                            Text(label,fontSize=14.sp,fontWeight=FontWeight.Bold,
                                color=if(active) (if(c.dark)Color.Black else Color.White) else c.TextSecondary)
                        }
                    }
                }
                if(burst>0 && yes) key(burst) { CalendarBurst(Modifier.matchParentSize()) }
            }
            Text("참석 여부는 주최자에게 전송되지 않아요.",fontSize=12.sp,color=c.TextMuted)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),
                verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={decide(card.id,false)}) { Text("취소",color=c.TextSecondary) }
                Button(onClick={decide(card.id,true)},enabled=selection!=2,
                    modifier=Modifier.weight(1f).heightIn(min=46.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=if(yes)c.AccentGreen else c.AccentBlue,
                        contentColor=if(c.dark && yes)Color.Black else Color.White)) {
                    Icon(MuseIcons.Calendar,null,Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("캘린더에 추가",fontSize=14.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CalendarBurst(modifier: Modifier) {
    val progress=remember { Animatable(0f) }
    val particles=remember { List(16) {
        val a=-PI.toFloat()/2+(Random.nextFloat()-.5f)*2.2f
        val v=70+Random.nextFloat()*70
        Triple(Offset(cos(a)*v,sin(a)*v),900+Random.nextInt(300),Random.nextFloat()*720)
    } }
    LaunchedEffect(Unit) { progress.animateTo(1f,tween(1200,easing=LinearEasing)) }
    val ease=remember { CubicBezierEasing(.2f,.7f,.4f,1f) }
    val colors=listOf(Color(0xffffb547),Color(0xffff6b8b),Color(0xff22c3a6),Color(0xff7b61ff),Color(0xff3d8bff))
    Canvas(modifier) {
        particles.forEachIndexed { i,(delta,ms,spin) ->
            val t=ease.transform((progress.value*1200/ms).coerceAtMost(1f))
            if(t>=1f)return@forEachIndexed
            val up=(t/.6f).coerceAtMost(1f)
            val down=((t-.6f)/.4f).coerceAtLeast(0f)
            val pos=Offset(size.width/6+delta.x*density*(up+.2f*down),10.dp.toPx()+density*(delta.y*up+60*down))
            rotate(spin*t,pos) {
                drawRoundRect(colors[i%5],pos,Size(7.dp.toPx(),10.dp.toPx()),CornerRadius(2.dp.toPx()),alpha=1-down)
            }
        }
    }
}
