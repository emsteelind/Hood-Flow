package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CarbonFilterType
import com.example.domain.DcvTechnology
import com.example.domain.PcuFanType
import com.example.domain.PreFilterType
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.components.MetricReadoutTile
import com.example.ui.components.ParameterSlider
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DcvScopeScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val effective = uiState.bundle.effectiveInput
    val pcuInput = input.pcuInput
    val pcu = uiState.bundle.pcuResult
    val dcv = uiState.bundle.dcvResult
    val supply = uiState.bundle.supplyAirResult
    val scopes = uiState.bundle.contractorScopes
    val regulatoryNotes = uiState.bundle.generalRegulatoryNotes
    val dosAndDontsList = uiState.bundle.contractorDosAndDonts
    val engColors = LocalEngineeringColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Pollution Control Unit (PCU) Selector & Sizer
            item {
                EngineeringSectionCard(
                    title = "Pollution Control Unit (PCU) Selector & Sizer",
                    icon = Icons.Outlined.FilterAlt,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "TSP ${pcu.totalStaticPressurePa} Pa",
                                style = MonoMetricStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    // Number of Hoods Connected
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Number of Hoods Connected",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Per hood: ${fmt0(pcu.perHoodFlowM3h)} m³/h • Hood ΔP: ${pcu.hoodPressureDropPa} Pa (${effective.treatmentOption.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.updatePcuConnectedHoods(pcuInput.numberOfHoodsConnected - 1) },
                                enabled = pcuInput.numberOfHoodsConnected > 1,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pcu_hoods_minus")
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease connected hoods")
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "${pcu.numberOfHoodsConnected}",
                                    style = MonoMetricStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("pcu_hoods_count")
                                )
                            }
                            IconButton(
                                onClick = { viewModel.updatePcuConnectedHoods(pcuInput.numberOfHoodsConnected + 1) },
                                enabled = pcuInput.numberOfHoodsConnected < 12,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pcu_hoods_plus")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase connected hoods")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Total Extraction Flow Toggle & Readouts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto Total Extraction Flow (Hood × Count)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = if (pcuInput.autoTotalFlowFromHoods) {
                                    "Linked to hood extraction rate × ${pcu.numberOfHoodsConnected} hood(s)"
                                } else {
                                    "Manual total PCU extraction flow override"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pcuInput.autoTotalFlowFromHoods,
                            onCheckedChange = { viewModel.setPcuAutoTotalFlow(it) },
                            modifier = Modifier.testTag("pcu_auto_flow_switch")
                        )
                    }

                    if (!pcuInput.autoTotalFlowFromHoods) {
                        Spacer(Modifier.height(6.dp))
                        ParameterSlider(
                            label = "Manual Total Extraction Flow",
                            value = pcuInput.manualTotalFlowM3h.toFloat().coerceIn(500f, 60000f),
                            valueText = "${fmt0(pcuInput.manualTotalFlowM3h)} m³/h",
                            valueRange = 500f..60000f,
                            onValueChange = { viewModel.updatePcuManualTotalFlowM3h(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "PCU Total Extraction",
                            value = fmt0(pcu.totalExtractionFlowM3h),
                            unit = "m³/h",
                            subLabel = "${fmt0(pcu.totalExtractionFlowCfm)} CFM • ${fmt0(pcu.totalExtractionFlowLs)} L/s",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pcu_total_flow_tile")
                        )
                        MetricReadoutTile(
                            label = "PCU Face & Spigot",
                            value = "${pcu.gridColumns}×${pcu.gridRows}",
                            unit = "cells",
                            subLabel = "${fmt2(pcu.pcuFaceVelocityMs)} m/s • Ø${pcu.spigotDiameterMm} mm",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    // External Static Pressure & Total Static Pressure
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto Fan External Static Pressure (ESP)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Hood ΔP (${pcu.hoodPressureDropPa} Pa) + Duct/Louver Loss (${pcu.ductworkAndDischargeLossPa} Pa)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pcuInput.autoCalculateExternalStaticPressure,
                            onCheckedChange = { viewModel.setPcuAutoExternalStatic(it) },
                            modifier = Modifier.testTag("pcu_auto_esp_switch")
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    if (pcuInput.autoCalculateExternalStaticPressure) {
                        ParameterSlider(
                            label = "External Ductwork, Damper & Louver Loss",
                            value = pcuInput.ductworkAndDischargeLossPa.toFloat().coerceIn(50f, 1200f),
                            valueText = "${pcu.ductworkAndDischargeLossPa} Pa",
                            valueRange = 50f..1200f,
                            onValueChange = { viewModel.updatePcuDuctworkLossPa(it.toDouble()) }
                        )
                    } else {
                        ParameterSlider(
                            label = "Manual Extraction Fan External Static Pressure",
                            value = pcuInput.manualExternalStaticPressurePa.toFloat().coerceIn(100f, 2500f),
                            valueText = "${pcu.externalStaticPressurePa} Pa",
                            valueRange = 100f..2500f,
                            onValueChange = { viewModel.updatePcuManualExternalStaticPa(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Fan External Static (ESP)",
                            value = "${pcu.externalStaticPressurePa}",
                            unit = "Pa",
                            subLabel = "Hood ${pcu.hoodPressureDropPa} + Ext ${pcu.ductworkAndDischargeLossPa} Pa",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pcu_esp_tile")
                        )
                        MetricReadoutTile(
                            label = "Fan Total Static (TSP)",
                            value = "${pcu.totalStaticPressurePa}",
                            unit = "Pa",
                            subLabel = "ESP + PCU Internal (${pcu.pcuInternalStaticPressurePa} Pa)",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pcu_tsp_tile")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    // Pre-Filter Selection
                    Text(
                        text = "1. Pre-Filter (Washable / Disposable)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreFilterType.entries.forEach { pre ->
                            FilterChip(
                                selected = pcuInput.preFilter == pre,
                                onClick = { viewModel.selectPcuPreFilter(pre) },
                                label = {
                                    Text(
                                        if (pre == PreFilterType.NONE) pre.shortLabel
                                        else "${pre.shortLabel} (${pre.pressureDropPa} Pa)"
                                    )
                                },
                                modifier = Modifier.testTag("pcu_prefilter_${pre.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Inline Filtration & Abatement Modules (Bag / UVC / ESP / HEPA)
                    Text(
                        text = "2. Filtration & Grease / Smoke Abatement Stages",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = pcuInput.bagFilterEnabled,
                            onClick = { viewModel.setPcuBagFilter(!pcuInput.bagFilterEnabled) },
                            label = { Text("Bag Filter (180 Pa)") },
                            modifier = Modifier.testTag("pcu_bag_chip")
                        )
                        FilterChip(
                            selected = pcuInput.uvcFilterEnabled,
                            onClick = { viewModel.setPcuUvcFilter(!pcuInput.uvcFilterEnabled) },
                            label = { Text("UVC Filter (45 Pa)") },
                            modifier = Modifier.testTag("pcu_uvc_chip")
                        )
                        FilterChip(
                            selected = pcuInput.espEnabled,
                            onClick = { viewModel.setPcuEsp(!pcuInput.espEnabled) },
                            label = { Text("ESP (130 Pa)") },
                            modifier = Modifier.testTag("pcu_esp_chip")
                        )
                        FilterChip(
                            selected = pcuInput.hepaFilterEnabled,
                            onClick = { viewModel.setPcuHepaFilter(!pcuInput.hepaFilterEnabled) },
                            label = { Text("HEPA Filter (260 Pa)") },
                            modifier = Modifier.testTag("pcu_hepa_chip")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Carbon Filter Selection
                    Text(
                        text = "3. Carbon Filter (V-Bank Box or Cylindrical)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CarbonFilterType.entries.forEach { carbon ->
                            FilterChip(
                                selected = pcuInput.carbonFilter == carbon,
                                onClick = { viewModel.selectPcuCarbonFilter(carbon) },
                                label = {
                                    Text(
                                        if (carbon == CarbonFilterType.NONE) carbon.shortLabel
                                        else "${carbon.shortLabel} (${carbon.pressureDropPa} Pa)"
                                    )
                                },
                                modifier = Modifier.testTag("pcu_carbon_${carbon.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    // Fan & VFD Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Air,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "4. Integrated Extraction FAN",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (pcuInput.fanEnabled) {
                                        "${pcuInput.fanType.shortLabel} • Shaft ${fmt1(pcu.estimatedShaftPowerKw)} kW • Motor ${fmt1(pcu.recommendedMotorKw)} kW"
                                    } else {
                                        "Fan section omitted (external roof/inline fan)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = pcuInput.fanEnabled,
                            onCheckedChange = { viewModel.setPcuFanEnabled(it) },
                            modifier = Modifier.testTag("pcu_fan_switch")
                        )
                    }

                    if (pcuInput.fanEnabled) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PcuFanType.entries.forEach { fan ->
                                FilterChip(
                                    selected = pcuInput.fanType == fan,
                                    onClick = { viewModel.selectPcuFanType(fan) },
                                    label = { Text(fan.shortLabel) },
                                    modifier = Modifier.testTag("pcu_fan_${fan.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "5. VFD (Variable Frequency Drive)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (pcuInput.vfdEnabled) {
                                        "Sized ${fmt1(pcu.recommendedVfdKw)} kW VFD (DCV modulation & dirty-filter speed boost)"
                                    } else {
                                        "DOL / Constant speed starter"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = pcuInput.vfdEnabled,
                                onCheckedChange = { viewModel.setPcuVfdEnabled(it) },
                                modifier = Modifier.testTag("pcu_vfd_switch")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // PCU Sizing Schedule & Stage Pressure Drop Summary Box
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PCU Unit Dimensions: ${pcu.cabinetLengthMm} × ${pcu.cabinetWidthMm} × ${pcu.cabinetHeightMm} mm (L × W × H)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Module Bank: ${pcu.gridColumns}W × ${pcu.gridRows}H (${pcu.filterCellCount} × 610×610 mm cells) @ ${fmt2(pcu.pcuFaceVelocityMs)} m/s • Discharge Spigot: Ø${pcu.spigotDiameterMm} mm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            pcu.stageBreakdown.forEach { stage ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${stage.stageName} (${stage.sectionLengthMm} mm)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${stage.pressureDropPa} Pa",
                                        style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            pcu.pcuComplianceNotes.forEach { note ->
                                val isAlert = note.startsWith("ALERT") || note.startsWith("WARNING")
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = if (isAlert) Icons.Outlined.WarningAmber else Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = if (isAlert) engColors.alert else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isAlert) engColors.alert else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. DCV Demand Control Ventilation Provision
            item {
                EngineeringSectionCard(
                    title = "DCV — Demand Control Ventilation",
                    icon = Icons.Outlined.Sensors,
                    trailing = {
                        Switch(
                            checked = input.dcvEnabled,
                            onCheckedChange = { viewModel.setDcvEnabled(it) },
                            modifier = Modifier.testTag("dcv_enable_switch")
                        )
                    }
                ) {
                    Text(
                        text = if (input.dcvEnabled) {
                            "DCV Enabled for ${input.hoodPositionNumber} (${input.hoodTag}) — VFD modulation with synchronous Make-Up Air tracking."
                        } else {
                            "Constant Volume (100% continuous fan speed). Enable DCV above to compute VFD turndown flows, energy savings, and contractor scope."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (input.dcvEnabled) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Sensing & Control Technology",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DcvTechnology.entries.forEach { tech ->
                                FilterChip(
                                    selected = input.dcvTechnology == tech,
                                    onClick = { viewModel.selectDcvTechnology(tech) },
                                    label = { Text(tech.shortLabel) },
                                    modifier = Modifier.testTag("dcv_tech_${tech.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricReadoutTile(
                                label = "Idle Turndown Flow",
                                value = fmt0(dcv.idleFlowM3h),
                                unit = "m³/h",
                                subLabel = "${fmt0(dcv.idleFlowCfm)} CFM (${dcv.turndownPercent}%)",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricReadoutTile(
                                label = "Idle Duct / Face",
                                value = fmt2(dcv.idleDuctVelocityMs),
                                unit = "m/s",
                                subLabel = "Face: ${fmt2(dcv.idleFaceVelocityMs)} m/s",
                                accentColor = if (dcv.idleMeetsNfpaMinDuct) engColors.pass else engColors.alert,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = engColors.passContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, engColors.pass.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = engColors.pass,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Estimated Fan Power Savings: ~${dcv.estimatedFanEnergySavingsPercent}% (Affinity Laws)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Peak cooking share ${fmt0(input.dcvPeakOperatingShare * 100)}% • Idle share ${fmt0((1.0 - input.dcvPeakOperatingShare) * 100)}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        ParameterSlider(
                            label = "Minimum Idle Turndown Ratio",
                            value = input.dcvIdleTurndownRatio.toFloat(),
                            valueText = "${dcv.turndownPercent}%",
                            valueRange = 0.40f..0.80f,
                            onValueChange = { viewModel.updateDcvIdleTurndown(it.toDouble()) },
                            helperText = "Idle duct velocity must stay ≥ 2.54 m/s (NFPA 96 §8.2.2 minimum)."
                        )

                        ParameterSlider(
                            label = "Peak Full-Load Operating Share",
                            value = input.dcvPeakOperatingShare.toFloat(),
                            valueText = "${fmt0(input.dcvPeakOperatingShare * 100)}%",
                            valueRange = 0.15f..0.90f,
                            onValueChange = { viewModel.updateDcvPeakShare(it.toDouble()) }
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Text(
                            text = "DCV System Technical Requirements",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        dcv.controlRequirements.forEach { req ->
                            val isWarn = req.startsWith("WARNING")
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (isWarn) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = if (isWarn) engColors.alert else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = req,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isWarn) engColors.alert else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 2. Supply Air Summary Banner (BOH vs Open Kitchen)
            item {
                EngineeringSectionCard(
                    title = "Supply Air Provision — ${supply.kitchenLayout.shortLabel}",
                    icon = Icons.Outlined.Engineering
                ) {
                    Text(
                        text = "${supply.deliveryMethod.label} • ${supply.designTempC}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Mechanical Supply: ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM) | Transfer Air: ${fmt0(supply.transferAirM3h)} m³/h | Target Pressure: ${supply.targetNegativePressurePa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Detailed Contractor Scope of Works Matrix
            items(scopes, key = { it.tradeCode }) { scope ->
                EngineeringSectionCard(
                    title = scope.tradeTitle,
                    icon = Icons.Outlined.Engineering,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = scope.tradeCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    Text(
                        text = scope.summary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(8.dp))
                    scope.responsibilities.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(20.dp)
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 4. General Regulatory Notes for All Contractors
            item {
                EngineeringSectionCard(
                    title = "General Regulatory Notes (All Contractors)",
                    icon = Icons.Outlined.Gavel
                ) {
                    Text(
                        text = "Applicable Standards: BESA DW172 • ASHRAE Ch. 34 / Std 154 • ASTM F1704 / F2474 • NFPA 96 • IMC Ch. 5 • UL 710 / 1046 / 300 / 762 • NSF 2 • VDI 2052 • SS 53",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(10.dp))
                    regulatoryNotes.forEach { note ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 5. Contractor Do's & Don'ts Matrix (Per Trade)
            items(dosAndDontsList, key = { "dnd_${it.tradeCode}" }) { guide ->
                EngineeringSectionCard(
                    title = "${guide.tradeTitle} — Do's & Don'ts",
                    icon = Icons.Outlined.CheckCircleOutline,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = guide.tradeCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    Text(
                        text = guide.governingStandards,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "MANDATORY DO's",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = engColors.pass
                    )
                    Spacer(Modifier.height(4.dp))
                    guide.dos.forEach { item ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircleOutline,
                                contentDescription = null,
                                tint = engColors.pass,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(15.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "STRICTLY PROHIBITED DON'Ts",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = engColors.alert
                    )
                    Spacer(Modifier.height(4.dp))
                    guide.donts.forEach { item ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Cancel,
                                contentDescription = null,
                                tint = engColors.alert,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(15.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
