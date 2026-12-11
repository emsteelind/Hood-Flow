package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CarbonFilterType
import com.example.domain.DuctShape
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodType
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun ReportExportScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val primary = bundle.primaryResult
    val supply = bundle.supplyAirResult
    val dcv = bundle.dcvResult
    val rec = bundle.hoodRecommendation
    val spigots = bundle.spigotSizing
    val pcu = bundle.pcuResult

    val engColors = LocalEngineeringColors.current
    val royalOwnerBrush = Brush.linearGradient(
        colors = listOf(engColors.royalStart, engColors.royalEnd)
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, engColors.royalGold.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(royalOwnerBrush)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8F5EE))
                                .border(1.2.dp, engColors.royalGold, RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hoodflow_logo),
                                contentDescription = "HoodFlow Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "HoodFlow Ventilation Calculator (Beta)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "$CREATOR_BETA_LABEL • Full multi-trade PDF schedule",
                                style = MaterialTheme.typography.bodySmall,
                                color = engColors.royalGold.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Project & Hood Metadata",
                    icon = Icons.Outlined.Assignment
                ) {
                    OutlinedTextField(
                        value = input.projectName,
                        onValueChange = { viewModel.updateProjectMetadata(projectName = it) },
                        label = { Text("Project Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_project_name")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.hoodPositionNumber,
                            onValueChange = { viewModel.updateHoodPositionNumber(it) },
                            label = { Text("Hood Position No.") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_hood_position")
                        )
                        OutlinedTextField(
                            value = input.hoodTag,
                            onValueChange = { viewModel.updateProjectMetadata(hoodTag = it) },
                            label = { Text("Hood Tag / Ref") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_hood_tag")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.engineerName,
                            onValueChange = { viewModel.updateProjectMetadata(engineerName = it) },
                            label = { Text("Engineer Name") },
                            placeholder = { Text("Enter engineer name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_engineer_name")
                        )
                        OutlinedTextField(
                            value = input.clientName,
                            onValueChange = { viewModel.updateProjectMetadata(clientName = it) },
                            label = { Text("Client Name") },
                            placeholder = { Text("Enter client name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_client_name")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = input.projectNotes,
                        onValueChange = { viewModel.updateProjectMetadata(projectNotes = it) },
                        label = { Text("Engineering / Site Notes (Optional)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_notes")
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportPdfClick,
                            enabled = !uiState.isExportingPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("export_pdf_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            if (uiState.isExportingPdf) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("Save PDF")
                        }
                        Button(
                            onClick = onSharePdfClick,
                            enabled = !uiState.isExportingPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("share_pdf_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Share PDF")
                        }
                    }
                    OutlinedButton(
                        onClick = onPrintPdfClick,
                        enabled = !uiState.isExportingPdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("print_pdf_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Print Report")
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "PDF Engineering Sheet Preview",
                    icon = Icons.Outlined.Preview
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "KITCHEN HOOD EXTRACTION, SUPPLY & DCV REPORT",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$CREATOR_BETA_LABEL • ${input.projectName.ifBlank { "Untitled Project" }} • ${input.hoodPositionNumber.ifBlank { "POS-01" }} (${input.hoodTag.ifBlank { "KH-01" }})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()

                            ReportKeyValue("Engineer Name", input.engineerName.ifBlank { "Not specified (manual entry)" })
                            ReportKeyValue("Client Name", input.clientName.ifBlank { "Not specified (manual entry)" })
                            ReportKeyValue("Primary Standard", "${primary.standard.fullTitle} (${primary.standard.editionLabel})")
                            ReportKeyValue("Flow Rate (m³/h / L/s)", "${fmt0(primary.flowM3PerHour)} m³/h  (${fmt0(primary.flowLitersPerSec)} L/s)")
                            ReportKeyValue("Flow Rate (CFM)", "${fmt0(primary.flowCfm)} CFM")
                            ReportKeyValue("Face / Capture Vel.", "${fmt2(primary.faceVelocityMs)} m/s face  |  ${fmt2(primary.captureVelocityMs)} m/s capture")
                            ReportKeyValue("Duct Velocity", "${fmt2(primary.ductVelocityMs)} m/s (${fmt0(primary.ductVelocityFpm)} fpm) — ${primary.ductVelocityStatus.label}")
                            ReportKeyValue(
                                "Treatment & Hood ΔP",
                                if (effective.hoodType == HoodType.CONDENSATE_HOOD) {
                                    "Condensate Hood (${bundle.hoodPressureDropPa} Pa)"
                                } else {
                                    "${effective.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)"
                                }
                            )
                            if (effective.hoodType == HoodType.VENTILATED_CEILING) {
                                ReportKeyValue(
                                    "Ceiling Install Height",
                                    "${fmt2(effective.ventilatedCeilingHeightM)} m (Plume H = ${fmt2(effective.clearanceHeightM)} m)"
                                )
                            }
                            ReportKeyValue("Kitchen Layout", "${supply.kitchenLayout.label} (${supply.targetNegativePressurePa})")
                            ReportKeyValue("Supply Air (${fmt0(input.makeUpAirRatio * 100)}%)", "${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM) via ${supply.deliveryMethod.shortLabel}")
                            ReportKeyValue(
                                "Supply Through Hood",
                                if (supply.supplyThroughHood) {
                                    "${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s) | Room Bal: ${fmt0(supply.roomDiffuserRemainingSupplyM3h)} m³/h"
                                } else {
                                    "No (100% External Room Diffusers)"
                                }
                            )
                            ReportKeyValue("Transfer Air Balance", "${fmt0(supply.transferAirM3h)} m³/h (${fmt0(supply.transferAirCfm)} CFM)")
                            ReportKeyValue("DCV Provision", if (dcv.enabled) "${dcv.technology.shortLabel} • Idle ${fmt0(dcv.idleFlowM3h)} m³/h (${dcv.turndownPercent}%, ~${dcv.estimatedFanEnergySavingsPercent}% savings)" else "Constant Volume (DCV Disabled)")
                            ReportKeyValue("Suggested Hood Type", "${rec.suggestedHoodType.label} (DW172 +${rec.recommendedOverhangMm} mm overhang)")
                            ReportKeyValue("Calculated Hood Size", "${fmt2(effective.hoodLengthM)} m × ${fmt2(effective.hoodDepthM)} m (${fmt0(effective.hoodLengthM * 1000)} × ${fmt0(effective.hoodDepthM * 1000)} mm)")
                            ReportKeyValue(
                                "Exhaust Spigots",
                                "${spigots.exhaustSpigotCount} × Ø${spigots.exhaustCircularDiameterMm} mm (${fmt2(spigots.exhaustCircularVelocityMs)} m/s) or ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm (${fmt2(spigots.exhaustRectVelocityMs)} m/s) | Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} / Max Main ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s"
                            )
                            ReportKeyValue(
                                "Supply Spigots",
                                "${spigots.supplySpigotCount} × Ø${spigots.supplyCircularDiameterMm} mm (${fmt2(spigots.supplyCircularVelocityMs)} m/s) or ${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm} mm (${fmt2(spigots.supplyRectVelocityMs)} m/s) | Opt ${fmt1(spigots.optimumSupplySpigotVelocityMs)} / Max Main ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s"
                            )
                            ReportKeyValue(
                                "Exhaust Main Duct",
                                if (input.ductShape == DuctShape.RECTANGULAR) {
                                    "${fmt0(input.ductWidthMm)} × ${fmt0(input.ductHeightMm)} mm Rect"
                                } else {
                                    "Ø ${fmt0(input.ductDiameterMm)} mm Round"
                                }
                            )
                            ReportKeyValue(
                                "PCU (${pcu.numberOfHoodsConnected} Hoods)",
                                "${fmt0(pcu.totalExtractionFlowM3h)} m³/h (${fmt0(pcu.totalExtractionFlowCfm)} CFM) • ESP ${pcu.externalStaticPressurePa} Pa • TSP ${pcu.totalStaticPressurePa} Pa"
                            )
                            ReportKeyValue(
                                "PCU Filtration & Size",
                                buildString {
                                    append("Pre: ${input.pcuInput.preFilter.shortLabel}")
                                    if (input.pcuInput.bagFilterEnabled) append(" + Bag")
                                    if (input.pcuInput.uvcFilterEnabled) append(" + UVC")
                                    if (input.pcuInput.espEnabled) append(" + ESP")
                                    if (input.pcuInput.hepaFilterEnabled) append(" + HEPA")
                                    if (input.pcuInput.carbonFilter != CarbonFilterType.NONE) {
                                        append(" + Carbon(${input.pcuInput.carbonFilter.shortLabel})")
                                    }
                                    append(" • ${pcu.cabinetLengthMm}×${pcu.cabinetWidthMm}×${pcu.cabinetHeightMm} mm")
                                    if (input.pcuInput.fanEnabled) {
                                        append(" • Motor ${fmt1(pcu.recommendedMotorKw)} kW")
                                        if (input.pcuInput.vfdEnabled) append(" + VFD")
                                    }
                                }
                            )

                            HorizontalDivider()
                            Text(
                                text = "Included Comparison Matrix (All 5 Standards) + Contractor Scopes (GC, MC, KEC, BMS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            bundle.allStandardResults.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = row.standard.shortName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${fmt0(row.flowM3PerHour)} m³/h  |  ${fmt0(row.flowCfm)} CFM  |  ${fmt2(row.ductVelocityMs)} m/s",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text(
                                text = "General Regulatory Notes & Contractor Do's / Don'ts (DW172, ASHRAE, ASTM, NFPA 96, UL, NSF, IMC)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Includes ${bundle.generalRegulatoryNotes.size} cross-trade regulatory notes and ${bundle.contractorDosAndDonts.size} trade-specific Do's & Don'ts schedules (GC, MC, KEC, BMS/FAS, Plumbing/Gas/Electrical) in every exported PDF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            Text(
                                text = "General Disclaimer, Creator Safety & Mandatory Report Notes",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = CREATOR_SAFETY_DISCLAIMER,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            GENERAL_REPORT_NOTES.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReportKeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.3f)
        )
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
