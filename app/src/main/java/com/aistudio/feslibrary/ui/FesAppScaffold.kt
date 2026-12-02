package com.aistudio.feslibrary.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aistudio.feslibrary.R
import com.aistudio.feslibrary.ui.navigation.AppRoute
import com.aistudio.feslibrary.ui.screens.*
import com.aistudio.feslibrary.ui.theme.ForestInk
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import com.aistudio.feslibrary.ui.theme.WarmPaper
import com.aistudio.feslibrary.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private data class DrawerNavItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FesAppScaffold(
    viewModel: MainViewModel,
    widthSizeClass: WindowWidthSizeClass
) {
    val strings = LocalFesStrings.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val faculty by viewModel.faculty.collectAsStateWithLifecycle()
    val resources by viewModel.resources.collectAsStateWithLifecycle()
    val bookmarkIds by viewModel.bookmarkIds.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val species by viewModel.species.collectAsStateWithLifecycle()
    val gallery by viewModel.gallery.collectAsStateWithLifecycle()
    val studentPhotos by viewModel.studentPhotos.collectAsStateWithLifecycle()
    val theses by viewModel.theses.collectAsStateWithLifecycle()
    val quickLinks by viewModel.quickLinks.collectAsStateWithLifecycle()
    val batchFunds by viewModel.batchFunds.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val contributionRequests by viewModel.contributionRequests.collectAsStateWithLifecycle()
    val syllabusProgress by viewModel.syllabusProgress.collectAsStateWithLifecycle()
    val cgpaEntries by viewModel.cgpaEntries.collectAsStateWithLifecycle()
    val coverFormData by viewModel.coverFormData.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateTo(route: AppRoute) {
        navController.navigate(route) {
            launchSingleTop = true
        }
        scope.launch { drawerState.close() }
    }

    val drawerGroups = remember(strings) {
        listOf(
            strings.navGroupAcademics to listOf(
                DrawerNavItem(AppRoute.Catalog, strings.catalog, Icons.AutoMirrored.Filled.LibraryBooks, "drawer_catalog"),
                DrawerNavItem(AppRoute.ExamBank, strings.pyq, Icons.Outlined.Description, "drawer_pyq"),
                DrawerNavItem(AppRoute.Syllabus, strings.syllabus, Icons.AutoMirrored.Filled.MenuBook, "drawer_syllabus"),
                DrawerNavItem(AppRoute.Progress, strings.progress, Icons.Outlined.TrackChanges, "drawer_progress"),
                DrawerNavItem(AppRoute.Notices, strings.notices, Icons.Outlined.Campaign, "drawer_notices")
            ),
            strings.navGroupTools to listOf(
                DrawerNavItem(AppRoute.Coverpage, strings.coverpage, Icons.AutoMirrored.Outlined.Article, "drawer_coverpage"),
                DrawerNavItem(AppRoute.Cgpa, strings.cgpa, Icons.Outlined.Calculate, "drawer_cgpa"),
                DrawerNavItem(AppRoute.BatchFund, strings.batchFund, Icons.Outlined.AccountBalanceWallet, "drawer_batch_fund"),
                DrawerNavItem(AppRoute.Bookmarks, strings.bookmarks, Icons.Outlined.BookmarkBorder, "drawer_bookmarks")
            ),
            strings.navGroupForestry to listOf(
                DrawerNavItem(AppRoute.Species, strings.species, Icons.Outlined.Park, "drawer_species"),
                DrawerNavItem(AppRoute.Gallery, strings.gallery, Icons.Outlined.Collections, "drawer_gallery"),
                DrawerNavItem(AppRoute.Theses, strings.theses, Icons.Outlined.School, "drawer_theses")
            ),
            strings.navGroupDepartment to listOf(
                DrawerNavItem(AppRoute.Faculty, strings.faculty, Icons.Outlined.Groups, "drawer_faculty"),
                DrawerNavItem(AppRoute.About, strings.about, Icons.Outlined.Info, "drawer_about"),
                DrawerNavItem(AppRoute.Manage, strings.manage, Icons.Outlined.AdminPanelSettings, "drawer_manage")
            )
        )
    }

    val railAndBarItems = remember(strings) {
        listOf(
            DrawerNavItem(AppRoute.Catalog, strings.mobileNavHome, Icons.AutoMirrored.Filled.LibraryBooks, "nav_catalog"),
            DrawerNavItem(AppRoute.ExamBank, strings.mobileNavExams, Icons.Outlined.Description, "nav_exams"),
            DrawerNavItem(AppRoute.Notices, strings.mobileNavNotices, Icons.Outlined.Campaign, "nav_notices"),
            DrawerNavItem(AppRoute.Species, strings.mobileNavSpecies, Icons.Outlined.Park, "nav_species")
        )
    }

    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sust_logo),
                            contentDescription = "SUST Emblem",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                        Column {
                            Text(strings.appBarTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(strings.taskbarTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Quick Theme & Language Switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.toggleDarkMode() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("drawer_theme_toggle")
                        ) {
                            Icon(
                                if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDarkMode) strings.lightMode else strings.darkMode)
                        }
                        FilledTonalButton(
                            onClick = { viewModel.toggleLanguage() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("drawer_lang_toggle")
                        ) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.switchLangLabel)
                        }
                    }

                    Button(
                        onClick = { navigateTo(AppRoute.Contribute) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("drawer_contribute_btn")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.contributeResource)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    drawerGroups.forEach { (groupTitle, items) ->
                        Text(
                            text = groupTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 8.dp)
                        )
                        items.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationDrawerItem(
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ForestInk,
                        titleContentColor = WarmPaper,
                        navigationIconContentColor = WarmPaper,
                        actionIconContentColor = WarmPaper
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.size(48.dp).testTag("open_drawer_btn")
                        ) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sust_logo),
                                contentDescription = "SUST Logo",
                                modifier = Modifier.size(30.dp).clip(CircleShape)
                            )
                            Column {
                                Text(
                                    text = strings.appBarTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmPaper,
                                    maxLines = 1
                                )
                                Text(
                                    text = "SUST · Sylhet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBBC4A6),
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleLanguage() },
                            modifier = Modifier.size(48.dp).testTag("topbar_lang_btn")
                        ) {
                            Text(
                                text = if (language == "en") "বাং" else "EN",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmPaper,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleDarkMode() },
                            modifier = Modifier.size(48.dp).testTag("topbar_theme_btn")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = WarmPaper
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        railAndBarItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                        NavigationBarItem(
                            selected = false,
                            onClick = { scope.launch { drawerState.open() } },
                            icon = { Icon(Icons.Filled.GridView, contentDescription = strings.mobileNavMenu) },
                            label = { Text(strings.mobileNavMenu, maxLines = 1) },
                            modifier = Modifier.testTag("nav_menu_drawer")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        railAndBarItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.tag}")
                            )
                        }
                        NavigationRailItem(
                            selected = false,
                            onClick = { navigateTo(AppRoute.Contribute) },
                            icon = { Icon(Icons.Filled.AddCircleOutline, contentDescription = strings.mobileNavAdd) },
                            label = { Text(strings.mobileNavAdd) }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Catalog,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        composable<AppRoute.Catalog> {
                            CatalogScreen(
                                resources = resources,
                                courses = courses,
                                notices = notices,
                                routines = routines,
                                quickLinks = quickLinks,
                                bookmarkIds = bookmarkIds,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onNavigate = ::navigateTo
                            )
                        }
                        composable<AppRoute.ExamBank> {
                            ExamBankScreen(
                                resources = resources,
                                courses = courses,
                                bookmarkIds = bookmarkIds,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onNavigate = ::navigateTo
                            )
                        }
                        composable<AppRoute.Syllabus> {
                            SyllabusScreen(
                                courses = courses,
                                progress = syllabusProgress,
                                onCourseClick = { id -> navigateTo(AppRoute.CourseDetail(id)) },
                                onNavigate = ::navigateTo
                            )
                        }
                        composable<AppRoute.CourseDetail> { backEntry ->
                            val route = backEntry.toRoute<AppRoute.CourseDetail>()
                            CourseDetailScreen(
                                courseId = route.courseId,
                                courses = courses,
                                resources = resources,
                                progress = syllabusProgress,
                                bookmarkIds = bookmarkIds,
                                onToggleCourseCompletion = viewModel::toggleCourseCompletion,
                                onToggleTopicCompletion = viewModel::toggleTopicCompletion,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<AppRoute.Progress> {
                            ProgressTrackerScreen(
                                courses = courses,
                                progress = syllabusProgress,
                                onToggleCourseCompletion = viewModel::toggleCourseCompletion,
                                onToggleTopicCompletion = viewModel::toggleTopicCompletion,
                                onResetProgress = viewModel::resetSyllabusProgress
                            )
                        }
                        composable<AppRoute.Notices> {
                            NoticesScreen(
                                notices = notices,
                                routines = routines
                            )
                        }
                        composable<AppRoute.Coverpage> {
                            CoverpageScreen(
                                initialData = coverFormData,
                                courses = courses,
                                faculty = faculty,
                                onSaveDraft = viewModel::saveCoverDraft,
                                onSaveProfilePreset = viewModel::saveStudentProfilePreset,
                                onLoadProfilePreset = viewModel::loadStudentProfilePreset
                            )
                        }
                        composable<AppRoute.BatchFund> {
                            BatchFundScreen(batchFunds = batchFunds)
                        }
                        composable<AppRoute.Cgpa> {
                            CgpaScreen(
                                courses = courses,
                                savedEntries = cgpaEntries,
                                onSaveEntries = viewModel::saveCgpaEntries
                            )
                        }
                        composable<AppRoute.Species> {
                            SpeciesScreen(
                                speciesList = species,
                                studentPhotos = studentPhotos,
                                onSubmitStudentPhoto = viewModel::submitStudentPhoto
                            )
                        }
                        composable<AppRoute.Gallery> {
                            GalleryScreen(
                                galleryItems = gallery,
                                studentPhotos = studentPhotos,
                                speciesList = species,
                                onSubmitStudentPhoto = viewModel::submitStudentPhoto
                            )
                        }
                        composable<AppRoute.Theses> {
                            ThesesScreen(theses = theses)
                        }
                        composable<AppRoute.Faculty> {
                            FacultyScreen(facultyList = faculty)
                        }
                        composable<AppRoute.Bookmarks> {
                            BookmarksScreen(
                                resources = resources,
                                courses = courses,
                                bookmarkIds = bookmarkIds,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onNavigate = ::navigateTo
                            )
                        }
                        composable<AppRoute.Contribute> {
                            ContributeScreen(
                                requests = contributionRequests,
                                onSubmit = viewModel::submitContribution
                            )
                        }
                        composable<AppRoute.About> {
                            AboutScreen()
                        }
                        composable<AppRoute.Manage> {
                            AdminScreen(
                                isUnlocked = isAdminUnlocked,
                                onVerifyPin = viewModel::verifyPin,
                                onLock = viewModel::lockAdmin,
                                contributions = contributionRequests,
                                resources = resources,
                                notices = notices,
                                speciesList = species,
                                courses = courses,
                                routines = routines,
                                batchFunds = batchFunds,
                                gallery = gallery,
                                studentPhotos = studentPhotos,
                                theses = theses,
                                quickLinks = quickLinks,
                                onApproveContribution = viewModel::approveContribution,
                                onRejectContribution = viewModel::rejectContribution,
                                onDeleteContribution = viewModel::deleteContribution,
                                onUpsertResource = viewModel::upsertResource,
                                onDeleteResource = viewModel::deleteResource,
                                onUpsertNotice = viewModel::upsertNotice,
                                onDeleteNotice = viewModel::deleteNotice,
                                onUpsertSpecies = viewModel::upsertSpecies,
                                onDeleteSpecies = viewModel::deleteSpecies,
                                onUpsertRoutine = viewModel::upsertRoutine,
                                onUpsertBatchFund = viewModel::upsertBatchFund,
                                onDeleteBatchFund = viewModel::deleteBatchFund,
                                onUpsertStudentPhoto = viewModel::upsertStudentPhoto,
                                onDeleteGalleryItem = viewModel::deleteGalleryItem,
                                onDeleteStudentPhoto = viewModel::deleteStudentPhoto,
                                onDeleteThesis = viewModel::deleteThesis,
                                onDeleteQuickLink = viewModel::deleteQuickLink,
                                onExportBackup = viewModel::exportMasterBackup,
                                onImportBackup = viewModel::importMasterBackup,
                                onChangePin = viewModel::changeAdminPin,
                                onResetDefaults = viewModel::resetLibraryToDefaults
                            )
                        }
                    }
                }
            }
        }
    }
}
