package com.aistudio.feslibrary.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.feslibrary.R
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.CoverFormData
import com.aistudio.feslibrary.data.model.OfficialFaculty
import com.aistudio.feslibrary.data.util.CoverPdfRenderer
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverpageScreen(
    initialData: CoverFormData,
    courses: List<Course>,
    faculty: List<OfficialFaculty>,
    onSaveDraft: (CoverFormData) -> Unit,
    onSaveProfilePreset: (CoverFormData) -> Unit,
    onLoadProfilePreset: suspend () -> CoverFormData?,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var form by remember(initialData) { mutableStateOf(initialData) }
    var coursePickerExpanded by remember { mutableStateOf(false) }
    var teacherPickerExpanded by remember { mutableStateOf(false) }

    fun updateForm(transform: (CoverFormData) -> CoverFormData) {
        val next = transform(form)
        form = next
        onSaveDraft(next)
    }

    val coverTypes = listOf("Assignment", "Lab Report", "Field Tour Report", "Project Proposal")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "A4 Vector Studio",
                title = strings.coverpage,
                subtitle = "Generate print-ready SUST FES assignments and lab report coverpages in 9 designs"
            )
        }

        // Design Picker
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Cover Design", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CoverPdfRenderer.COVER_DESIGNS, key = { it.id }) { design ->
                        val selected = form.designId == design.id
                        Card(
                            modifier = Modifier
                                .width(190.dp)
                                .clickable { updateForm { it.copy(designId = design.id) } }
                                .testTag("cover_design_${design.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(design.swatchPrimaryHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(design.swatchAccentHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(design.swatchPaperHex))
                                            .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(design.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(design.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    design.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cover Type & Live Preview
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(coverTypes) { type ->
                    FilterChip(
                        selected = form.coverType == type,
                        onClick = { updateForm { it.copy(coverType = type) } },
                        label = { Text(type) }
                    )
                }
            }
        }

        // Scaled A4 Live Preview Card
        item {
            CoverLivePreviewCard(data = form)
        }

        // Export Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        CoverPdfRenderer.exportAndSharePdf(context, form)
                            .onFailure { Toast.makeText(context, "PDF export failed", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_cover_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
                FilledTonalButton(
                    onClick = {
                        CoverPdfRenderer.exportAndSharePng(context, form)
                            .onFailure { Toast.makeText(context, "PNG export failed", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_cover_png_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PNG")
                }
            }
        }

        // Course & Document Fields
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Course & Topic", style = MaterialTheme.typography.titleMedium)
                        ExposedDropdownMenuBox(
                            expanded = coursePickerExpanded,
                            onExpandedChange = { coursePickerExpanded = it }
                        ) {
                            TextButton(
                                onClick = { coursePickerExpanded = true },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                            ) {
                                Text("Pick OBE Course")
                            }
                            ExposedDropdownMenu(
                                expanded = coursePickerExpanded,
                                onDismissRequest = { coursePickerExpanded = false }
                            ) {
                                courses.take(40).forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.code} · ${c.title}", maxLines = 1) },
                                        onClick = {
                                            updateForm { it.copy(courseCode = c.code, courseTitle = c.title) }
                                            coursePickerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = form.courseCode,
                        onValueChange = { v -> updateForm { it.copy(courseCode = v) } },
                        label = { Text("Course Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cover_course_code_input")
                    )
                    OutlinedTextField(
                        value = form.courseTitle,
                        onValueChange = { v -> updateForm { it.copy(courseTitle = v) } },
                        label = { Text("Course Title") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (form.coverType == "Lab Report") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.experimentNo,
                                onValueChange = { v -> updateForm { it.copy(experimentNo = v) } },
                                label = { Text("Expt. No.") },
                                singleLine = true,
                                modifier = Modifier.width(110.dp)
                            )
                            OutlinedTextField(
                                value = form.experimentDate,
                                onValueChange = { v -> updateForm { it.copy(experimentDate = v) } },
                                label = { Text("Expt. Date") },
                                placeholder = { Text("DD/MM/YYYY") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = form.experimentName,
                            onValueChange = { v -> updateForm { it.copy(experimentName = v) } },
                            label = { Text("Experiment Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.reportSubmissionDate,
                            onValueChange = { v -> updateForm { it.copy(reportSubmissionDate = v) } },
                            label = { Text("Date of Submission") },
                            placeholder = { Text("DD/MM/YYYY") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = form.topicTitle,
                            onValueChange = { v -> updateForm { it.copy(topicTitle = v) } },
                            label = { Text("Topic / Assignment Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.submissionDate,
                            onValueChange = { v -> updateForm { it.copy(submissionDate = v) } },
                            label = { Text("Date of Submission") },
                            placeholder = { Text("DD/MM/YYYY") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Submitted To (Faculty)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Submitted To", style = MaterialTheme.typography.titleMedium)
                        ExposedDropdownMenuBox(
                            expanded = teacherPickerExpanded,
                            onExpandedChange = { teacherPickerExpanded = it }
                        ) {
                            TextButton(
                                onClick = { teacherPickerExpanded = true },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                            ) {
                                Text("Pick Faculty")
                            }
                            ExposedDropdownMenu(
                                expanded = teacherPickerExpanded,
                                onDismissRequest = { teacherPickerExpanded = false }
                            ) {
                                faculty.forEach { f ->
                                    DropdownMenuItem(
                                        text = { Text("${f.name} (${f.designation})") },
                                        onClick = {
                                            updateForm {
                                                it.copy(
                                                    teacherName = f.name,
                                                    teacherDesignation = if (f.isHead) "${f.designation} & Head" else f.designation
                                                )
                                            }
                                            teacherPickerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = form.teacherName,
                        onValueChange = { v -> updateForm { it.copy(teacherName = v) } },
                        label = { Text("Course Teacher Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = form.teacherDesignation,
                        onValueChange = { v -> updateForm { it.copy(teacherDesignation = v) } },
                        label = { Text("Designation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = form.hasSecondTeacher,
                            onCheckedChange = { checked -> updateForm { it.copy(hasSecondTeacher = checked) } }
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Include 2nd Course Teacher", style = MaterialTheme.typography.bodyMedium)
                    }

                    if (form.hasSecondTeacher) {
                        OutlinedTextField(
                            value = form.teacher2Name,
                            onValueChange = { v -> updateForm { it.copy(teacher2Name = v) } },
                            label = { Text("2nd Teacher Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.teacher2Designation,
                            onValueChange = { v -> updateForm { it.copy(teacher2Designation = v) } },
                            label = { Text("2nd Teacher Designation") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Submitted By (Student Profile)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Submitted By", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                onSaveProfilePreset(form)
                                Toast.makeText(context, "Student profile saved", Toast.LENGTH_SHORT).show()
                            }) { Text("Save Profile") }
                            TextButton(onClick = {
                                scope.launch {
                                    val saved = onLoadProfilePreset()
                                    if (saved != null) {
                                        updateForm {
                                            it.copy(
                                                studentName = saved.studentName,
                                                registrationNo = saved.registrationNo,
                                                batch = saved.batch,
                                                group = saved.group,
                                                semester = saved.semester,
                                                session = saved.session
                                            )
                                        }
                                        Toast.makeText(context, "Profile loaded", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "No saved profile yet", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) { Text("Load") }
                        }
                    }

                    OutlinedTextField(
                        value = form.studentName,
                        onValueChange = { v -> updateForm { it.copy(studentName = v) } },
                        label = { Text("Student Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cover_student_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = form.registrationNo,
                            onValueChange = { v -> updateForm { it.copy(registrationNo = v) } },
                            label = { Text("Reg. No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = form.session,
                            onValueChange = { v -> updateForm { it.copy(session = v) } },
                            label = { Text("Session") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = form.semester,
                            onValueChange = { v -> updateForm { it.copy(semester = v) } },
                            label = { Text("Year / Semester") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = form.group,
                            onValueChange = { v -> updateForm { it.copy(group = v) } },
                            label = { Text("Group / Batch") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = form.showLogo,
                                onCheckedChange = { checked -> updateForm { it.copy(showLogo = checked) } }
                            )
                            Text("SUST Crest Logo", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = form.monochromePrint,
                                onCheckedChange = { checked -> updateForm { it.copy(monochromePrint = checked) } }
                            )
                            Text("B&W Print", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverLivePreviewCard(data: CoverFormData) {
    val pal = remember(data.designId, data.monochromePrint) {
        CoverPdfRenderer.resolvePalette(data.designId, data.monochromePrint)
    }
    val paperColor = Color(pal.paper)
    val primaryColor = Color(pal.primary)
    val accentColor = Color(pal.accent)
    val inkColor = Color(pal.ink)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = paperColor),
        border = BorderStroke(2.dp, primaryColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (data.designId == "emerald-banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(primaryColor, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            data.universityName.uppercase(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Department of ${data.department}",
                            color = Color(0xFFBBC4A6),
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    data.universityName.uppercase(),
                    color = primaryColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Department of ${data.department}",
                    color = accentColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            if (data.showLogo) {
                Image(
                    painter = painterResource(id = R.drawable.sust_logo),
                    contentDescription = "SUST Logo",
                    modifier = Modifier.size(44.dp)
                )
            }

            Surface(
                color = primaryColor,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = data.coverType.uppercase(),
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            Surface(
                color = Color(pal.plaqueBg),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color(pal.plaqueBorder)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = data.courseCode,
                        color = accentColor,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = data.courseTitle,
                        color = inkColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(
                text = if (data.coverType == "Lab Report") {
                    "Expt ${data.experimentNo}: ${data.experimentName}"
                } else {
                    data.topicTitle
                },
                color = inkColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = Color(pal.plaqueBg),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("SUBMITTED TO", fontSize = 8.sp, color = primaryColor, fontWeight = FontWeight.Bold)
                        Text(data.teacherName, fontSize = 9.5.sp, color = inkColor, fontWeight = FontWeight.Bold)
                        Text(data.teacherDesignation, fontSize = 8.sp, color = inkColor.copy(alpha = 0.8f))
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = Color(pal.plaqueBg),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("SUBMITTED BY", fontSize = 8.sp, color = primaryColor, fontWeight = FontWeight.Bold)
                        Text(data.studentName, fontSize = 9.5.sp, color = inkColor, fontWeight = FontWeight.Bold)
                        Text("Reg: ${data.registrationNo}", fontSize = 8.sp, color = inkColor.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}
