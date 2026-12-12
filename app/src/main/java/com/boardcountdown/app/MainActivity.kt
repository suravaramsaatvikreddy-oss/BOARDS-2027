package com.boardcountdown.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneOffset

class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Scheduler.scheduleAll(this)
        setContent { BoardTheme { MainScreen(refresh) } }
    }

    override fun onResume() {
        super.onResume()
        refresh++ // re-check permissions after returning from system settings
        Scheduler.scheduleAll(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(refreshKey: Int) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var target by remember { mutableStateOf(prefs.target) }
    var morning by remember { mutableIntStateOf(prefs.morning) }
    var night by remember { mutableIntStateOf(prefs.night) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var bump by remember { mutableIntStateOf(0) }

    val notifOk = remember(refreshKey, bump) { Perms.notificationsOk(ctx) }
    val exactOk = remember(refreshKey, bump) { Perms.exactOk(ctx) }
    val fsiOk = remember(refreshKey, bump) { Perms.fullScreenOk(ctx) }
    val days = remember(refreshKey, target) { Countdown.daysLeft(target) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        bump++
        if (!granted) Perms.openNotifications(ctx)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        if (days > 0) {
            Text(
                "$days", fontSize = 128.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                if (days == 1L) "day to go" else "days to go",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        } else {
            Text(
                Countdown.title(days), style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Boards start ${Countdown.formatDate(target)}",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(24.dp))

        SectionCard("Reminders") {
            SettingRow("Exam date", Countdown.formatDate(target)) { dialog = "date" }
            SettingRow("Morning reminder", Countdown.formatTime(morning)) { dialog = "morning" }
            SettingRow("Night reminder", Countdown.formatTime(night)) { dialog = "night" }
        }
        Spacer(Modifier.height(16.dp))

        SectionCard("Make alerts reliable") {
            PermRow("Notifications", notifOk) {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else Perms.openNotifications(ctx)
            }
            PermRow("Exact alarms (on-time 06:30 / 21:00)", exactOk) { Perms.openExact(ctx) }
            PermRow("Full-screen alerts on lock screen", fsiOk) { Perms.openFullScreen(ctx) }
        }
        Spacer(Modifier.height(16.dp))

        Button(onClick = { Notifier.show(ctx, Scheduler.MORNING) }, modifier = Modifier.fillMaxWidth()) {
            Text("Send test alert now")
        }
        TextButton(onClick = {
            prefs.reset()
            target = prefs.target; morning = prefs.morning; night = prefs.night
            Scheduler.scheduleAll(ctx)
        }) { Text("Reset to defaults (17 Feb 2027, 06:30, 21:00)") }
    }

    when (dialog) {
        "date" -> {
            val st = rememberDatePickerState(
                initialSelectedDateMillis = target.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { dialog = null },
                confirmButton = {
                    TextButton(onClick = {
                        st.selectedDateMillis?.let {
                            target = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                            prefs.target = target
                        }
                        dialog = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } }
            ) { DatePicker(state = st) }
        }
        "morning", "night" -> {
            val isMorning = dialog == "morning"
            val initial = if (isMorning) morning else night
            val st = rememberTimePickerState(initial / 60, initial % 60, false)
            AlertDialog(
                onDismissRequest = { dialog = null },
                confirmButton = {
                    TextButton(onClick = {
                        val m = st.hour * 60 + st.minute
                        if (isMorning) { morning = m; prefs.morning = m } else { night = m; prefs.night = m }
                        Scheduler.scheduleAll(ctx)
                        dialog = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
                title = { Text(if (isMorning) "Morning reminder" else "Night reminder") },
                text = { TimePicker(state = st) }
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick) { Text(value) }
    }
}

@Composable
private fun PermRow(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        if (ok) Text("On", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        else TextButton(onClick = onFix) { Text("Turn on") }
    }
}
