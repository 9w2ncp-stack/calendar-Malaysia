package my.calendar.malaysia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val Ink = Color(0xFF14243A)
private val Teal = Color(0xFF00A99A)
private val Canvas = Color(0xFFF4F7F8)
private val Muted = Color(0xFF788694)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KalendarMalaysiaApp() }
    }
}

@Composable
private fun KalendarMalaysiaApp() {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var tab by remember { mutableIntStateOf(0) }
    val locale = Locale("ms", "MY")

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Teal,
            secondary = Ink,
            background = Canvas,
            surface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    val labels = listOf("Kalendar", "Acara", "Peringatan", "Tetapan")
                    val icons = listOf(Icons.Default.CalendarMonth, Icons.Default.Event,
                        Icons.Default.Notifications, Icons.Default.Settings)
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("KALENDAR MALAYSIA", color = Teal, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Rancang hari anda.", color = Ink, fontSize = 25.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Box(
                        Modifier.size(44.dp).background(Ink, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarMonth, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (tab == 0) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Ink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text("HARI INI", color = Color(0xFF8ADBD2),
                                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp)
                            Text(
                                LocalDate.now().format(
                                    java.time.format.DateTimeFormatter.ofPattern(
                                        "EEEE, d MMMM yyyy", locale
                                    )
                                ).replaceFirstChar { it.uppercase(locale) },
                                color = Color.White, fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Kalendar • Cuti • Peristiwa Malaysia",
                                color = Color(0xFFB9C8D4), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            month.month.getDisplayName(TextStyle.FULL, locale)
                                .replaceFirstChar { it.uppercase(locale) } + " " + month.year,
                            color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹", fontSize = 25.sp) }
                        TextButton(onClick = { month = month.plusMonths(1) }) { Text("›", fontSize = 25.sp) }
                    }
                    CalendarGrid(month, selectedDate, locale) { selectedDate = it }
                    Spacer(Modifier.height(14.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))
                                    .replaceFirstChar { it.uppercase(locale) },
                                color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp
                            )
                            Spacer(Modifier.height(5.dp))
                            Text("Belum ada acara untuk tarikh ini.",
                                color = Muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("PINTASAN", color = Muted, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickTile("Cuti umum", Modifier.weight(1f))
                        QuickTile("Cuti sekolah", Modifier.weight(1f))
                        QuickTile("Hijrah", Modifier.weight(1f))
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text(listOf("Kalendar", "Acara Malaysia", "Peringatan", "Tetapan")[tab],
                                color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Modul ini akan dibangunkan dalam fasa seterusnya.",
                                color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    selected: LocalDate,
    locale: Locale,
    onSelect: (LocalDate) -> Unit
) {
    val firstDayOffset = (month.atDay(1).dayOfWeek.value % 7)
    val days = (0 until firstDayOffset).map<Int, LocalDate?> { null } +
        (1..month.lengthOfMonth()).map { month.atDay(it) }
    val weekdays = listOf("A", "I", "S", "R", "K", "J", "S")
    Column {
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(6 * 43.dp),
            userScrollEnabled = false
        ) {
            items(days) { date ->
                Box(Modifier.height(43.dp), contentAlignment = Alignment.Center) {
                    if (date != null) {
                        val isSelected = date == selected
                        val isToday = date == LocalDate.now()
                        Box(
                            Modifier.size(36.dp)
                                .background(
                                    when {
                                        isSelected -> Teal
                                        isToday -> Color(0xFFDDF4F1)
                                        else -> Color.Transparent
                                    }, CircleShape
                                )
                                .clickable { onSelect(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                date.dayOfMonth.toString(),
                                color = if (isSelected) Color.White else Ink,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text(label, modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp),
            color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center)
    }
}
