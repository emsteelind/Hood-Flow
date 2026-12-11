package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.report.PdfReportGenerator
import com.example.ui.AppTab
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DcvScopeScreen
import com.example.ui.screens.ReportExportScreen
import com.example.ui.screens.StandardsComparisonScreen
import com.example.ui.theme.HoodFlowTheme
import com.example.ui.theme.LocalEngineeringColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HoodFlowTheme {
                HoodFlowApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoodFlowApp(
    viewModel: HoodCalculatorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.setExportingPdf(true)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        PdfReportGenerator.writePdfToUri(context, uri, uiState.bundle)
                    }
                }
                viewModel.setExportingPdf(false)
                if (result.isSuccess) {
                    viewModel.setStatusMessage("PDF calculation report saved successfully.")
                } else {
                    viewModel.setStatusMessage("Failed to save PDF: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
                }
            }
        }
    }

    val launchSavePdf: () -> Unit = {
        savePdfLauncher.launch(PdfReportGenerator.suggestedFileName(uiState.bundle))
    }

    val launchSharePdf: () -> Unit = {
        scope.launch {
            viewModel.setExportingPdf(true)
            val shareResult = runCatching {
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfReportGenerator.createShareablePdfFile(context, uiState.bundle)
                }
                PdfReportGenerator.buildShareIntent(context, pdfFile, uiState.bundle)
            }
            viewModel.setExportingPdf(false)
            shareResult.onSuccess { intent ->
                context.startActivity(Intent.createChooser(intent, "Share HoodFlow PDF Report"))
            }.onFailure { err ->
                viewModel.setStatusMessage("Unable to share PDF: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val launchPrintPdf: () -> Unit = {
        scope.launch {
            viewModel.setExportingPdf(true)
            val printResult = runCatching {
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfReportGenerator.createShareablePdfFile(context, uiState.bundle)
                }
                PdfReportGenerator.printPdfReport(context, pdfFile, uiState.bundle)
            }
            viewModel.setExportingPdf(false)
            printResult.onFailure { err ->
                viewModel.setStatusMessage("Unable to print PDF: ${err.message ?: "Unknown error"}")
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.setStatusMessage(null)
        }
    }

    if (uiState.selectedTab != AppTab.CALCULATOR) {
        BackHandler {
            viewModel.selectTab(AppTab.CALCULATOR)
        }
    }

    val engColors = LocalEngineeringColors.current
    val royalTopBrush = Brush.linearGradient(
        colors = listOf(engColors.royalStart, engColors.royalEnd)
    )
    val goldHairlineBrush = Brush.horizontalGradient(
        colors = listOf(
            engColors.royalGold.copy(alpha = 0.25f),
            engColors.royalGold,
            engColors.royalGold.copy(alpha = 0.25f)
        )
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.background(royalTopBrush)) {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.selectTab(AppTab.ABOUT) },
                                modifier = Modifier.testTag("top_bar_logo_about_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF8F5EE))
                                        .border(1.dp, engColors.royalGold, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.hoodflow_logo),
                                        contentDescription = "Open About HoodFlow Application",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        },
                        title = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "VENTILATION CALCULATOR • ${uiState.input.selectedStandard.shortName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = engColors.royalGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showDisclaimerDialog = true },
                                modifier = Modifier.testTag("disclaimer_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Gavel,
                                    contentDescription = "General Disclaimer and Creator Safety",
                                    tint = engColors.royalGold
                                )
                            }
                            IconButton(
                                onClick = { viewModel.resetDefaults() },
                                modifier = Modifier.testTag("reset_defaults_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = stringResource(R.string.cd_reset_defaults),
                                    tint = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(goldHairlineBrush)
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = engColors.royalGoldSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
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
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = engColors.royalGoldSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (uiState.selectedTab) {
                    AppTab.CALCULATOR -> CalculatorScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onExportPdfClick = launchSavePdf,
                        onSharePdfClick = launchSharePdf,
                        onOpenScopeTab = { viewModel.selectTab(AppTab.SCOPE_DCV) }
                    )
                    AppTab.STANDARDS -> StandardsComparisonScreen(
                        uiState = uiState,
                        onSelectStandard = { std ->
                            viewModel.selectStandard(std)
                            viewModel.selectTab(AppTab.CALCULATOR)
                        }
                    )
                    AppTab.SCOPE_DCV -> DcvScopeScreen(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AppTab.REPORT -> ReportExportScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onExportPdfClick = launchSavePdf,
                        onSharePdfClick = launchSharePdf,
                        onPrintPdfClick = launchPrintPdf
                    )
                    AppTab.ABOUT -> AboutAppScreen()
                }
            }
        }
    }

    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            title = { Text("General Disclaimer & Creator Safety") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = CREATOR_SAFETY_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    GENERAL_REPORT_NOTES.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisclaimerDialog = false }) {
                    Text("Acknowledge")
                }
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALCULATOR -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
    AppTab.STANDARDS -> if (selected) Icons.AutoMirrored.Filled.CompareArrows else Icons.AutoMirrored.Outlined.CompareArrows
    AppTab.SCOPE_DCV -> if (selected) Icons.Filled.Engineering else Icons.Outlined.Engineering
    AppTab.REPORT -> if (selected) Icons.Filled.PictureAsPdf else Icons.Outlined.PictureAsPdf
    AppTab.ABOUT -> if (selected) Icons.Filled.Info else Icons.Outlined.Info
}
