package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private class ProfileAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * ورقة البروفايل: تصعد من الأسفل إلى نصف الشاشة وعلى حافتها العليا صورة دائرية، تحتها الاسم وأزرار سريعة.
 * بالسحب للأعلى تكبر الورقة وتنزل الصورة داخلها وتظهر كل البيانات؛ وبالسحب للأسفل تعود أو تُغلق.
 */
@Composable
fun LabProfileSheet(
    state: LabChatState,
    onDismiss: () -> Unit,
    onLeave: () -> Unit,
    onCopyLink: () -> Unit,
    onSearch: () -> Unit = {}
) {
    val kind = state.kind
    val cfg = LocalSettingsTheme.current
    val theme = cfg.theme
    val accent = cfg.accent
    val fieldBg = if (theme.isDark) Color(0xFF2B2B2B) else Color(0xFFEDEDF2)
    val scope = rememberCoroutineScope()

    val collapsedFrac = 0.52f
    val expandedFrac = 0.93f
    val heightFrac = remember { Animatable(0f) }
    LaunchedEffect(Unit) { heightFrac.animateTo(collapsedFrac, spring(dampingRatio = 0.85f, stiffness = 300f)) }
    var closing by remember { mutableStateOf(false) }
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                heightFrac.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
                onDismiss()
            }
        }
    }
    BackHandler {
        if (heightFrac.value > collapsedFrac + 0.05f) scope.launch { heightFrac.animateTo(collapsedFrac, tween(260, easing = FastOutSlowInEasing)) }
        else close()
    }
    val expanded by remember { derivedStateOf { heightFrac.value > 0.8f } }
    val progress: () -> Float = { ((heightFrac.value - collapsedFrac) / (expandedFrac - collapsedFrac)).coerceIn(0f, 1f) }
    val scroll = rememberScrollState()

    val pair = when (kind) {
        LabKind.CHANNEL -> Color(0xFF8B5CF6) to Color(0xFF6366F1)
        LabKind.GROUP -> Color(0xFFF59E0B) to Color(0xFFEA580C)
        LabKind.BOT -> Color(0xFF10B981) to Color(0xFF059669)
        LabKind.PRIVATE -> Color(0xFF3B82F6) to Color(0xFF2563EB)
    }
    val subtitle = when (kind) {
        LabKind.CHANNEL -> "12400 مشترك"
        LabKind.GROUP -> "٣ أعضاء · ٢ متصلان"
        LabKind.BOT -> "@owlino_bot · بوت"
        LabKind.PRIVATE -> "@sara · متصلة الآن"
    }
    val bio = when (kind) {
        LabKind.CHANNEL -> "القناة الرسمية لتجربة شاشات الرسائل وتحسين تصميمها."
        LabKind.GROUP -> "مجموعة الأصدقاء لتجربة شاشات الرسائل."
        LabKind.BOT -> "بوت تجريبي لاختبار الأزرار والأوامر ولوحات الرد."
        LabKind.PRIVATE -> "مصممة منتجات تهتم بالبساطة وسهولة الاستخدام."
    }
    val linkText = "owlino.app/" + (if (kind == LabKind.BOT) "owlino_bot" else if (kind == LabKind.PRIVATE) "sara" else kind.name.lowercase())
    val mediaUrls = state.messages.flatMap { it.attachments }.filter { it.type == AttachmentType.IMAGE }.map { it.url }
    val people = when (kind) {
        LabKind.CHANNEL -> listOf("Owlino" to "مالك", "سارة" to "مشرفة")
        LabKind.GROUP -> listOf("أنا" to "مالك", "ياسين" to "عضو", "سارة" to "عضو")
        else -> emptyList()
    }
    val bell = ProfileAction(
        if (state.muted) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications,
        if (state.muted) "مكتوم" else "إشعارات"
    ) { state.muted = !state.muted }
    val actions = when (kind) {
        LabKind.CHANNEL, LabKind.GROUP -> listOf(
            bell,
            ProfileAction(Icons.Outlined.Search, "بحث") { onSearch(); close() },
            ProfileAction(Icons.Outlined.Share, "مشاركة") { onCopyLink() },
            ProfileAction(Icons.AutoMirrored.Outlined.ExitToApp, "مغادرة") { onLeave() }
        )
        LabKind.BOT -> listOf(
            ProfileAction(Icons.Outlined.ChatBubbleOutline, "رسالة") { close() },
            bell,
            ProfileAction(Icons.Outlined.Share, "مشاركة") { onCopyLink() },
            ProfileAction(Icons.Outlined.Block, "حظر") { state.showToast("Blocked", ToastType.INFO) }
        )
        LabKind.PRIVATE -> listOf(
            ProfileAction(Icons.Outlined.ChatBubbleOutline, "رسالة") { close() },
            bell,
            ProfileAction(Icons.Outlined.Search, "بحث") { onSearch(); close() },
            ProfileAction(
                if (state.following) Icons.Outlined.PersonRemove else Icons.Outlined.PersonAdd,
                if (state.following) "إلغاء المتابعة" else "متابعة"
            ) { state.following = !state.following }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = constraints.maxHeight.toFloat()

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (heightFrac.value / collapsedFrac).coerceIn(0f, 1f) * 0.5f }
                .background(Color.Black)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
        )

        val settle: () -> Unit = {
            scope.launch {
                val f = heightFrac.value
                when {
                    f < 0.34f -> close()
                    f > 0.72f -> heightFrac.animateTo(expandedFrac, spring(dampingRatio = 0.85f, stiffness = 300f))
                    else -> heightFrac.animateTo(collapsedFrac, spring(dampingRatio = 0.85f, stiffness = 300f))
                }
            }
        }
        // عند التمدد: تمرير المحتوى أولًا، وإذا وصل أعلاه وسُحب للأسفل تنطوي الورقة
        val nestedConn = remember {
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 0f && heightFrac.value > 0.7f) {
                        scope.launch { heightFrac.snapTo((heightFrac.value - available.y / screenH).coerceIn(0.1f, expandedFrac)) }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (heightFrac.value < expandedFrac - 0.01f) settle()
                    return Velocity.Zero
                }
            }
        }
        val dragMod = Modifier.pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragEnd = { settle() },
                onDragCancel = { settle() },
                onVerticalDrag = { change, dy ->
                    change.consume()
                    scope.launch { heightFrac.snapTo((heightFrac.value - dy / screenH).coerceIn(0.1f, expandedFrac)) }
                }
            )
        }

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .layout { measurable, c ->
                    val h = (heightFrac.value * c.maxHeight).roundToInt().coerceAtLeast(0)
                    val p = measurable.measure(c.copy(minHeight = h, maxHeight = h))
                    layout(p.width, p.height) { p.place(0, 0) }
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val r = lerp(32.dp.toPx(), 20.dp.toPx(), progress())
                        shape = RoundedCornerShape(topStart = r, topEnd = r, bottomStart = 0f, bottomEnd = 0f)
                        clip = true
                    }
                    .background(theme.surfaceColor)
                    .nestedScroll(nestedConn)
                    .then(if (!expanded) dragMod else Modifier)
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll, enabled = expanded)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.fillMaxWidth().layout { _, c ->
                        layout(c.maxWidth, lerp(60.dp.toPx(), 116.dp.toPx(), progress()).roundToInt()) {}
                    })
                    Text(kind.title, color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = theme.textSecondary, fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val start = 80.dp.toPx()
                                val t = ((scroll.value - start) / 60.dp.toPx()).coerceIn(0f, 1f)
                                val sc = 1f - 0.45f * t
                                scaleX = sc
                                scaleY = sc
                                alpha = 1f - t
                            },
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        actions.forEach { a ->
                            Column(
                                Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable { a.onClick() }.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(fieldBg), contentAlignment = Alignment.Center) {
                                    Icon(a.icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(a.label, color = theme.textPrimary, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    ProfileCard(fieldBg) {
                        ProfileRow(Icons.Outlined.Info, "نبذة", bio, theme.textPrimary, theme.textSecondary)
                        ProfileRow(Icons.Outlined.Link, "الرابط", linkText, theme.textPrimary, theme.textSecondary)
                        if (kind == LabKind.PRIVATE || kind == LabKind.BOT) {
                            ProfileRow(Icons.Outlined.LocationOn, "الموقع", "Algeria", theme.textPrimary, theme.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ProfileCard(fieldBg) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            when (kind) {
                                LabKind.CHANNEL -> {
                                    StatItem("12.4K", "مشترك", theme.textPrimary, theme.textSecondary)
                                    StatItem("${state.messages.size}", "منشور", theme.textPrimary, theme.textSecondary)
                                }
                                LabKind.GROUP -> {
                                    StatItem("3", "عضو", theme.textPrimary, theme.textSecondary)
                                    StatItem("${state.messages.size}", "رسالة", theme.textPrimary, theme.textSecondary)
                                }
                                else -> {
                                    val base = if (kind == LabKind.BOT) 1280 else 342
                                    StatItem("${base + if (state.following) 1 else 0}", "متابع", theme.textPrimary, theme.textSecondary)
                                    StatItem(if (kind == LabKind.BOT) "0" else "118", "يتابع", theme.textPrimary, theme.textSecondary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ProfileCard(fieldBg) {
                        Text("الوسائط", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                        if (mediaUrls.isEmpty()) {
                            Text("لا توجد وسائط بعد", color = theme.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 14.dp))
                        } else {
                            mediaUrls.take(9).chunked(3).forEach { rowItems ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    rowItems.forEach { u ->
                                        AsyncImage(
                                            model = u, contentDescription = null, contentScale = ContentScale.Crop,
                                            modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    if (people.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        ProfileCard(fieldBg) {
                            Text(if (kind == LabKind.CHANNEL) "المشرفون" else "الأعضاء", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                            val palette = listOf(Color(0xFF34D399) to Color(0xFF059669), Color(0xFFFB923C) to Color(0xFFEA580C), Color(0xFF60A5FA) to Color(0xFF2563EB))
                            people.forEachIndexed { i, person ->
                                val c = palette[i % 3]
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(c.first, c.second))), contentAlignment = Alignment.Center) {
                                        Text(person.first.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(person.first, color = theme.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(person.second, color = theme.textSecondary, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ProfileCard(fieldBg) {
                        Row(
                            Modifier.fillMaxWidth().clickable { state.showToast("Report sent", ToastType.INFO) }.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("إبلاغ", color = Color(0xFFEF4444), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }

            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val size = 96.dp.toPx()
                        // تصعد مع التمرير ثم تصغر وتختفي عند بلوغها أعلى الورقة
                        val t = (scroll.value / 110.dp.toPx()).coerceIn(0f, 1f)
                        translationY = lerp(-size / 2f, 16.dp.toPx(), progress()) - scroll.value
                        val sc = lerp(1f, 0.86f, progress()) * (1f - 0.6f * t)
                        scaleX = sc
                        scaleY = sc
                        alpha = 1f - t
                    }
                    .size(96.dp)
                    .border(5.dp, theme.surfaceColor, CircleShape)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(pair.first, pair.second))),
                contentAlignment = Alignment.Center
            ) {
                Text(kind.title.take(1), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            }

            // اسم القناة/البوت/المجموعة ثابت في أعلى الورقة أثناء التمرير
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer { alpha = ((scroll.value - 90.dp.toPx()) / 40.dp.toPx()).coerceIn(0f, 1f) }
                    .background(theme.surfaceColor),
                contentAlignment = Alignment.Center
            ) {
                Text(kind.title, color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(theme.textSecondary.copy(alpha = 0.15f)))
            }
        }
    }
}

@Composable
private fun ProfileCard(bg: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).padding(horizontal = 16.dp), content = content)
}

@Composable
private fun ProfileRow(icon: ImageVector, title: String, value: String, primary: Color, secondary: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = secondary, modifier = Modifier.size(22.dp).padding(top = 2.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(value, color = primary, fontSize = 15.sp)
            Text(title, color = secondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatItem(value: String, label: String, primary: Color, secondary: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = secondary, fontSize = 13.sp)
    }
}
