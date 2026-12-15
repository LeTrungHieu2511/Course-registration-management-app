package com.example.courseregistrationapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courseregistrationapp.model.*
import com.example.courseregistrationapp.service.RegistrationValidator
import com.example.courseregistrationapp.repository.FirestoreCourseRepository
import com.google.firebase.firestore.ListenerRegistration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable

private val Ink = Color(0xFF14213D)
private val Muted = Color(0xFF61708A)
private val Blue = Color(0xFF3157D5)
private val Canvas = Color(0xFFF5F7FB)
private val Border = Color(0xFFE5EAF2)
private val Teal = Color(0xFF10A99A)
private val Green = Color(0xFF178B62)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RegistrationApp() }
    }
}

private data class Course(
    val section: CourseSection,
    val credits: Int,
    val day: String,
    val time: String,
    val required: Boolean = false,
    val seatsLabel: String = "Còn chỗ"
)

private fun sampleCourses(): List<Course> = listOf(
    Course(CourseSection("INT301", "INT301", "Lập trình Java nâng cao", 40, 32, listOf(TimeSlot(2, 1, 3, "A302"))), 3, "Thứ 2", "7:30–10:00", true),
    Course(CourseSection("DBI302", "DBI302", "Cơ sở dữ liệu phân tán", 40, 32, listOf(TimeSlot(4, 4, 6, "B204"))), 3, "Thứ 4", "13:00–15:30"),
    Course(CourseSection("SWE301", "SWE301", "Phân tích thiết kế phần mềm", 35, 33, listOf(TimeSlot(6, 2, 4, "C105"))), 3, "Thứ 6", "9:00–11:30", true, "Sắp đầy"),
    Course(CourseSection("NET201", "NET201", "Mạng máy tính căn bản", 40, 26, listOf(TimeSlot(3, 7, 9, "A204"))), 3, "Thứ 3", "14:00–16:30")
)

@Composable
private fun RegistrationApp() {
    val validator = remember { RegistrationValidator() }
    val repository = remember { FirestoreCourseRepository() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val student = remember { User("sv-01", "SV001", "Nguyễn Văn A", "sv001@huce.edu.vn", Role.STUDENT) }
    val admin = remember { User("ad-01", "AD001", "Phòng Đào Tạo", "daotao@huce.edu.vn", Role.ADMIN) }
    var currentUser by remember { mutableStateOf(student) }
    var sections by remember { mutableStateOf<List<CourseSection>>(emptyList()) }
    val registered = remember { mutableStateListOf<CourseSection>() }
    var periodOpen by remember { mutableStateOf(true) }
    var choosingRole by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCancel by remember { mutableStateOf<CourseSection?>(null) }
    val courses = sections.map { section ->
        val slot = section.slots.firstOrNull()
        val (day, time) = when (section.id) {
            "DBI302" -> "Thứ 4" to "13:00–15:30"
            "INT3306" -> "Thứ 2" to "07:00–09:30"
            "INT2204" -> "Thứ 2" to "08:00–10:30"
            "SWE301" -> "Thứ 6" to "09:00–11:30"
            else -> "Thứ ${slot?.dayOfWeek ?: 2}" to "Tiết ${slot?.startPeriod ?: 1}–${slot?.endPeriod ?: 3}"
        }
        Course(section, 3, day, time, seatsLabel = if (section.enrolled >= section.capacity) "Đã đầy" else "Còn chỗ")
    }
    val enrolledCredits = registered.size * 3

    DisposableEffect(repository) {
        repository.seedIfEmpty()
        val registration = repository.listen { fresh ->
            sections = fresh
            val registeredIds = registered.map { it.id }.toSet()
            registered.clear()
            registered.addAll(fresh.filter { it.id in registeredIds })

        }
        onDispose { registration.remove() }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Canvas, surface = Color.White)) {
        Scaffold(containerColor = Canvas, bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Text("⌂", fontSize = 20.sp) }, label = { Text("Đăng ký", fontSize = 10.sp) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Text("▤", fontSize = 18.sp) }, label = { Text("Đã đăng ký", fontSize = 10.sp) })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Header(selectedTab, if (currentUser.role == Role.STUDENT) "ĐA" else "AD") { choosingRole = true }
                if (selectedTab == 0) {
                    RegistrationScreen(courses, registered, query, { query = it }, filter, { filter = it }, enrolledCredits) { course ->
                        val result = validator.validateAndRegister(currentUser, student.studentId, periodOpen, course.section, registered.toList())
                        if (!result.isSuccess) {
                            message = (result.error?.name ?: "ERROR") to result.message
                        } else {
                            repository.register(student.studentId, course.section) { error ->
                                if (error == null) {
                                    registered.add(course.section)
                                    message = "Thành công" to result.message
                                } else {
                                    registered.removeAll { it.id == course.section.id }
                                    course.section.enrolled = (course.section.enrolled - 1).coerceAtLeast(0)
                                    message = "FIRESTORE" to (error.localizedMessage ?: "Không thể lưu đăng ký lên Firestore")
                                }
                            }
                        }
                    }
                } else {
                MyCoursesScreen(registered.toList(), courses, enrolledCredits) { pendingCancel = it }
                }
            }
        }
    }

    pendingCancel?.let { course ->
        AlertDialog(
            onDismissRequest = { pendingCancel = null },
            title = { Text("Huỷ học phần?", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("Bạn có chắc muốn huỷ ${course.sectionCode} · ${course.courseName} không?", color = Muted) },
            confirmButton = { TextButton(onClick = {
                val result = validator.cancelRegistration(currentUser, student.studentId, periodOpen, course, registered)
                if (!result.isSuccess) message = (result.error?.name ?: "ERROR") to result.message
                else repository.cancel(student.studentId, course) { error ->
                    if (error == null) message = "Thành công" to result.message
                    else {
                        registered.add(course)
                        course.enrolled += 1
                        message = "FIRESTORE" to (error.localizedMessage ?: "Không thể lưu thao tác hủy lên Firestore")
                    }
                }
                pendingCancel = null
            }) { Text("Huỷ học phần", color = Color(0xFFC34444)) } },
            dismissButton = { TextButton(onClick = { pendingCancel = null }) { Text("Giữ lại", color = Muted) } },
            containerColor = Color.White
        )
    }
    if (choosingRole) {
        AlertDialog(onDismissRequest = { choosingRole = false }, title = { Text("Chọn tài khoản", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Column {
                TextButton(onClick = { currentUser = student; choosingRole = false }) { Text("Sinh viên: Nguyễn Văn A (SV001 - Role: STUDENT)") }
                TextButton(onClick = { currentUser = admin; choosingRole = false }) { Text("Quản trị viên: Phòng Đào Tạo (AD001 - Role: ADMIN)") }
            } }, confirmButton = { TextButton(onClick = { choosingRole = false }) { Text("Đóng") } }, containerColor = Color.White)
    }
    message?.let { (code, detail) ->
        AlertDialog(onDismissRequest = { message = null }, title = { Text(if (code == "Thành công") "Đã cập nhật" else "Thao tác thất bại · $code", color = Ink, fontWeight = FontWeight.Bold) }, text = { Text(detail, color = Muted) }, confirmButton = { TextButton(onClick = { message = null }) { Text("Đóng", color = Blue) } }, containerColor = Color.White)
    }
}

@Composable
private fun Header(tab: Int, avatar: String, onAvatarClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (tab == 0) "Đăng ký học phần" else "Học phần của tôi", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text("Học kỳ 1  ·  Năm học 2026–2027", fontSize = 11.sp, color = Muted)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFEAF0FF)).clickable(onClick = onAvatarClick), contentAlignment = Alignment.Center) {
            Text(avatar, color = Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RegistrationScreen(
    courses: List<Course>, registered: List<CourseSection>, query: String, onQuery: (String) -> Unit,
    filter: Int, onFilter: (Int) -> Unit, credits: Int, onAdd: (Course) -> Unit
) {
    val shown = courses.filter { course ->
        val matchesText = course.section.courseName.contains(query, true) || course.section.sectionCode.contains(query, true)
        val matchesFilter = filter == 0 || (filter == 1 && course.required) || (filter == 2 && !course.required)
        matchesText && matchesFilter && registered.none { it.id == course.section.id }
    }
    LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { CreditMeter(credits) }
        item { SearchField(query, onQuery) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tất cả", "Bắt buộc", "Tự chọn").forEachIndexed { index, label ->
                    FilterChip(selected = filter == index, onClick = { onFilter(index) }, label = { Text(label, fontSize = 11.sp) }, shape = RoundedCornerShape(15.dp), border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filter == index, borderColor = Border), colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Blue, selectedLabelColor = Color.White, containerColor = Color.White, labelColor = Muted))
                }
            }
        }
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("Học phần phù hợp", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f)); Text("${shown.size} môn", fontSize = 11.sp, color = Muted) } }
        if (shown.isEmpty()) item { EmptyState("Không tìm thấy học phần phù hợp") }
        items(shown, key = { it.section.id }) { course -> CourseCard(course, onAction = { onAdd(course) }, action = "Thêm vào kế hoạch  +", destructive = false) }
    }
}

@Composable
private fun CreditMeter(credits: Int) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tiến độ đăng ký", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("$credits / 18 tín chỉ", fontSize = 11.sp, color = Muted, modifier = Modifier.padding(top = 3.dp))
                }
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFE6F6EF)) { Text("Còn ${(18 - credits).coerceAtLeast(0)} tín chỉ", Modifier.padding(horizontal = 10.dp, vertical = 7.dp), fontSize = 10.sp, color = Green, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { (credits / 18f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = Teal, trackColor = Border)
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("⌕", fontSize = 21.sp, color = Muted)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.fillMaxWidth()) {
                if (query.isEmpty()) Text("Tìm theo mã hoặc tên học phần", fontSize = 12.sp, color = Muted)
                BasicTextField(value = query, onValueChange = onQuery, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 12.sp), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CourseCard(course: Course, onAction: () -> Unit, action: String, destructive: Boolean) {
    val section = course.section
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(section.sectionCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Blue, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(12.dp), color = if (course.seatsLabel == "Sắp đầy") Color(0xFFFFF4DD) else Color(0xFFE6F6EF)) {
                    Text(course.seatsLabel, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 9.sp, color = if (course.seatsLabel == "Sắp đầy") Color(0xFFB87513) else Green, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(section.courseName, Modifier.padding(top = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${course.day}  ·  ${course.time}  ·  ${section.slots.firstOrNull()?.room ?: "A302"}", Modifier.padding(top = 6.dp), fontSize = 10.sp, color = Muted)
            Text("${course.credits} tín chỉ  ·  Còn ${section.capacity - section.enrolled} chỗ", Modifier.padding(top = 5.dp), fontSize = 10.sp, color = Green)
            Spacer(Modifier.height(10.dp))
            Button(onClick = onAction, modifier = Modifier.fillMaxWidth().height(34.dp), shape = RoundedCornerShape(9.dp), contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.buttonColors(containerColor = if (destructive) Color(0xFFFFF0F0) else Color(0xFFEAF0FF), contentColor = if (destructive) Color(0xFFC34444) else Blue), elevation = ButtonDefaults.buttonElevation(0.dp)) {
                Text(action, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MyCoursesScreen(registered: List<CourseSection>, courses: List<Course>, credits: Int, onCancel: (CourseSection) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SummaryCell("$credits", "Tín chỉ", Modifier.weight(1f)); SummaryCell("${registered.size}", "Học phần", Modifier.weight(1f)); SummaryCell("${(credits * 100 / 18).coerceAtMost(100)}%", "Kế hoạch", Modifier.weight(1f))
                }
            }
        }
        item { Text("Danh sách học phần", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 2.dp)) }
        if (registered.isEmpty()) item { EmptyState("Bạn chưa đăng ký học phần nào") }
        items(registered, key = { it.id }) { section ->
            val course = courses.firstOrNull { it.section.id == section.id } ?: Course(section, 3, "Thứ 2", "7:30–10:00")
            CourseCard(course, onAction = { onCancel(section) }, action = "Huỷ học phần", destructive = true)
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFEAF0FF)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("Lưu ý thời hạn điều chỉnh", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Bạn có thể thêm hoặc huỷ học phần trong thời gian đăng ký của học kỳ.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun EmptyState(text: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(text, fontSize = 12.sp, color = Muted) }
    }
}
