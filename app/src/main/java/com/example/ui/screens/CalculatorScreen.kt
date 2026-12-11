package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WindPower
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.FuelType
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.SupplyAirDeliveryMethod
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.DuctVelocityStatusPill
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.components.HoodDiagramCanvas
import com.example.ui.components.MetricReadoutTile
import com.example.ui.components.ParameterSlider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onOpenScopeTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val result = bundle.primaryResult
    val recommendation = bundle.hoodRecommendation
    val supply = bundle.supplyAirResult
    val dcv = bundle.dcvResult
    val spigots = bundle.spigotSizing
    val pcu = bundle.pcuResult
    val engColors = LocalEngineeringColors.current

    var showFormulaDetails by remember { mutableStateOf(true) }
    var editingAppliance by remember { mutableStateOf<KitchenAppliance?>(null) }

    // Pull-down equipment selector state
    val dw172Catalogue = remember { dw172EquipmentCatalogue() }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var draftPreset by remember { mutableStateOf(dw172Catalogue[7]) } // 6-Burner Gas Open Top Range
    var draftFuel by remember { mutableStateOf(draftPreset.fuelType) }
    var draftLengthMm by remember { mutableStateOf(draftPreset.lengthMm.toInt().toString()) }
    var draftDepthMm by remember { mutableStateOf(draftPreset.depthMm.toInt().toString()) }
    var draftPowerKw by remember { mutableStateOf(draftPreset.powerKw.toString()) }
    var draftQty by remember { mutableStateOf("1") }

    val isCondensateHood = input.hoodType == HoodType.CONDENSATE_HOOD
    val hasCookingEquipment = KitchenHoodCalculator.hasCookingEquipment(input)
    val solidFuelActive = KitchenHoodCalculator.isSolidFuelActive(input)
    val selectableCatalogue = remember(isCondensateHood) {
        if (isCondensateHood) {
            dw172Catalogue.filter { it.isDishwasherEquipment }
        } else {
            dw172Catalogue
        }
    }

    LaunchedEffect(isCondensateHood) {
        if (isCondensateHood && !draftPreset.isDishwasherEquipment) {
            val dw = dw172Catalogue.first { it.isDishwasherEquipment }
            draftPreset = dw
            draftFuel = FuelType.ELECTRIC
            draftLengthMm = dw.lengthMm.toInt().toString()
            draftDepthMm = dw.depthMm.toInt().toString()
            draftPowerKw = dw.powerKw.toString()
        }
    }

    var ceilingHeightText by remember(input.ventilatedCeilingHeightM) {
        mutableStateOf(fmt2(input.ventilatedCeilingHeightM))
    }

    val isImperial = input.unitSystem == DimensionUnitSystem.IMPERIAL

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
            // STEP 1: Project Details (Entered First)
            item {
                EngineeringSectionCard(
                    title = "1. Project Details",
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "Beta Reference",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = input.projectName,
                        onValueChange = { viewModel.updateProjectMetadata(projectName = it) },
                        label = { Text("Project Name") },
                        placeholder = { Text("Enter project name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("step1_project_name")
                    )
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
                                .testTag("step1_engineer_name")
                        )
                        OutlinedTextField(
                            value = input.clientName,
                            onValueChange = { viewModel.updateProjectMetadata(clientName = it) },
                            label = { Text("Client Name") },
                            placeholder = { Text("Enter client name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("step1_client_name")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Kitchen Layout Type (Supply Air Basis)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KitchenLayoutType.entries.forEach { layout ->
                            FilterChip(
                                selected = input.kitchenLayout == layout,
                                onClick = { viewModel.selectKitchenLayout(layout) },
                                label = { Text(layout.shortLabel) },
                                modifier = Modifier.testTag("kitchen_layout_${layout.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // STEP 2: Hood Position Number & Configuration
            item {
                EngineeringSectionCard(
                    title = "2. Hood Position Number",
                    icon = Icons.Outlined.LocationOn
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.hoodPositionNumber,
                            onValueChange = { viewModel.updateHoodPositionNumber(it) },
                            label = { Text("Hood Position No.") },
                            placeholder = { Text("POS-01") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_hood_position_number")
                        )
                        OutlinedTextField(
                            value = input.hoodTag,
                            onValueChange = { viewModel.updateProjectMetadata(hoodTag = it) },
                            label = { Text("Hood Tag / Ref") },
                            placeholder = { Text("KH-01") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_hood_tag")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hood Mounting Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HoodType.entries.forEach { type ->
                            val chipEnabled = !(type == HoodType.CONDENSATE_HOOD && hasCookingEquipment)
                            FilterChip(
                                selected = input.hoodType == type,
                                enabled = chipEnabled,
                                onClick = { viewModel.selectHoodType(type) },
                                label = { Text(type.shortLabel) },
                                modifier = Modifier.testTag("hood_type_${type.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = input.hoodType.openSidesDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasCookingEquipment) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Note: Condensate Hood is locked while cooking equipment is selected below.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = engColors.warn
                        )
                    }

                    // Required Ceiling Installation Height when Ventilated Ceiling is selected
                    AnimatedVisibility(visible = input.hoodType == HoodType.VENTILATED_CEILING) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, engColors.royalGold)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Required: Ventilated Ceiling Installation Height (m)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Floor-to-plenum ceiling height is always required to compute thermal plume rise H = ceiling height − 0.90 m cooking surface.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = ceilingHeightText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }
                                            ceilingHeightText = filtered
                                            filtered.toDoubleOrNull()?.let { parsed ->
                                                if (parsed in 2.10..4.00) {
                                                    viewModel.updateVentilatedCeilingHeightM(parsed)
                                                }
                                            }
                                        },
                                        label = { Text("Ceiling Installation Height (m, 2.10–4.00)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_ventilated_ceiling_height")
                                    )
                                    ParameterSlider(
                                        label = "Adjust Ceiling Height",
                                        value = input.ventilatedCeilingHeightM.toFloat(),
                                        valueText = "${fmt2(input.ventilatedCeilingHeightM)} m (Plume H = ${fmt2(effective.clearanceHeightM)} m)",
                                        valueRange = 2.10f..4.00f,
                                        onValueChange = { viewModel.updateVentilatedCeilingHeightM(it.toDouble()) }
                                    )
                                }
                            }
                        }
                    }

                    // Treatment / Filtration Option for Cooking Hoods & Ventilated Ceilings
                    if (!isCondensateHood) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hood / Ventilated Ceiling Treatment Option",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = engColors.royalGoldSoft,
                                border = BorderStroke(1.dp, engColors.royalGold),
                                modifier = Modifier.testTag("hood_pressure_drop_badge")
                            ) {
                                Text(
                                    text = "Hood ΔP: ${bundle.hoodPressureDropPa} Pa",
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HoodTreatmentOption.entries.forEach { option ->
                                val enabled = if (solidFuelActive) {
                                    option == HoodTreatmentOption.WATER_MIST
                                } else {
                                    !option.requiresSolidFuelOnly
                                }
                                FilterChip(
                                    selected = input.treatmentOption == option,
                                    enabled = enabled,
                                    onClick = { viewModel.selectTreatmentOption(option) },
                                    label = {
                                        Text(
                                            text = if (option == HoodTreatmentOption.WATER_MIST && !solidFuelActive) {
                                                "Water Mist (${option.pressureDropPa} Pa • Solid Fuel Only)"
                                            } else {
                                                "${option.label} (${option.pressureDropPa} Pa)"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("treatment_option_${option.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (solidFuelActive) {
                                "Charcoal / Wood / Solid Fuel active (${bundle.hoodPressureDropPa} Pa): Water Mist is exclusively required (${input.treatmentOption.description})."
                            } else {
                                "${input.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa): ${input.treatmentOption.description}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (solidFuelActive) engColors.warn else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Type II Dishwasher Condensate Hood active — baffle-free sloped condensate gutter (cooking equipment & grease treatments disabled).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // STEP 3: Equipment Under the Hood (Pull-Down Menu, Gas/Electricity, Equipment Dimensions)
            item {
                EngineeringSectionCard(
                    title = "3. Equipment Under Hood (DW172)",
                    icon = Icons.Outlined.LocalFireDepartment
                ) {
                    if (isCondensateHood) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = engColors.warnContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, engColors.warn),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = engColors.warn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Condensate Hood selected: cooking equipment cannot be added. Only dishwashers / warewashers are permitted.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Pull-down Dropdown Menu
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = "${draftPreset.name} (${draftPreset.duty.shortLabel})",
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text(
                                    if (isCondensateHood) {
                                        "Select Dishwasher Equipment (Type II)"
                                    } else {
                                        "Select DW172 Equipment"
                                    }
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                                .testTag("dw172_equipment_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            selectableCatalogue.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = "${item.duty.shortLabel} • ${item.fuelType.shortLabel} • ${item.lengthMm.toInt()}×${item.depthMm.toInt()} mm • ${fmt1(item.powerKw)} kW",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        draftPreset = item
                                        draftFuel = item.fuelType
                                        draftLengthMm = item.lengthMm.toInt().toString()
                                        draftDepthMm = item.depthMm.toInt().toString()
                                        draftPowerKw = item.powerKw.toString()
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Gas or Electricity selector for the selected equipment
                    Text(
                        text = "Equipment Energy Source (Gas / Electricity)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FuelType.entries.forEach { fuel ->
                            val fuelEnabled = !isCondensateHood || fuel == FuelType.ELECTRIC
                            FilterChip(
                                selected = draftFuel == fuel,
                                enabled = fuelEnabled,
                                onClick = { draftFuel = fuel },
                                label = { Text(fuel.label) },
                                modifier = Modifier.testTag("draft_fuel_${fuel.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Equipment Dimensions (Length mm, Depth mm), kW & Qty
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftLengthMm,
                            onValueChange = { draftLengthMm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Length (mm)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_length_mm")
                        )
                        OutlinedTextField(
                            value = draftDepthMm,
                            onValueChange = { draftDepthMm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Depth (mm)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_depth_mm")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftPowerKw,
                            onValueChange = { draftPowerKw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Power (kW)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_power_kw")
                        )
                        OutlinedTextField(
                            value = draftQty,
                            onValueChange = { draftQty = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Qty") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.7f)
                                .testTag("draft_equip_qty")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val len = draftLengthMm.toDoubleOrNull()?.coerceIn(200.0, 5000.0) ?: draftPreset.lengthMm
                            val dep = draftDepthMm.toDoubleOrNull()?.coerceIn(200.0, 3000.0) ?: draftPreset.depthMm
                            val kw = draftPowerKw.toDoubleOrNull()?.coerceIn(0.5, 250.0) ?: draftPreset.powerKw
                            val qty = draftQty.toIntOrNull()?.coerceIn(1, 20) ?: 1
                            viewModel.addAppliance(
                                draftPreset.copy(
                                    fuelType = if (isCondensateHood) FuelType.ELECTRIC else draftFuel,
                                    lengthMm = len,
                                    depthMm = dep,
                                    powerKw = kw,
                                    quantity = qty
                                )
                            )
                        },
                        enabled = !(isCondensateHood && !draftPreset.isDishwasherEquipment),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_appliance_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isCondensateHood) "Add Dishwasher Under Hood" else "Add Equipment Under Hood")
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected Equipment Under ${input.hoodPositionNumber.ifBlank { "POS-01" }}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Total Load: ${fmt1(input.effectiveConnectedKw)} kW • Footprint: ${fmt0(recommendation.totalEquipmentLengthMm)} × ${fmt0(recommendation.maxEquipmentDepthMm)} mm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Switch(
                            checked = input.useApplianceSchedule,
                            onCheckedChange = { viewModel.setUseApplianceSchedule(it) },
                            modifier = Modifier.testTag("toggle_appliance_schedule")
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    if (input.useApplianceSchedule) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            input.appliances.forEach { appliance ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Kitchen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = appliance.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${appliance.fuelType.shortLabel} • ${fmt0(appliance.lengthMm)}×${fmt0(appliance.depthMm)} mm • ${fmt1(appliance.powerKw)} kW ea",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingAppliance = appliance },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit dimensions or fuel",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.updateApplianceQuantity(appliance.id, -1) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity")
                                        }
                                        Text(
                                            text = "${appliance.quantity}",
                                            style = MonoMetricStyle.copy(fontSize = 13.sp),
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateApplianceQuantity(appliance.id, +1) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Increase quantity")
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeAppliance(appliance.id) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove appliance",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ParameterSlider(
                            label = "Total Connected Thermal Load (kW)",
                            value = input.manualTotalKw.toFloat(),
                            valueText = "${fmt1(input.manualTotalKw)} kW",
                            valueRange = 5f..250f,
                            onValueChange = { viewModel.updateManualTotalKw(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    ParameterSlider(
                        label = "Simultaneity / Diversity Factor (φ)",
                        value = input.simultaneityFactor.toFloat(),
                        valueText = fmt2(input.simultaneityFactor),
                        valueRange = 0.4f..1.0f,
                        onValueChange = { viewModel.updateSimultaneityFactor(it.toDouble()) },
                        helperText = "Commercial diversity: 0.65 – 0.85 • Dominant Fuel: ${input.fuelType.label} • Duty: ${input.duty.shortLabel}"
                    )
                }
            }

            // STEP 4: Auto-Calculated Hood Dimensions (DW172 Overhang) & Suggested Hood Type
            item {
                EngineeringSectionCard(
                    title = "4. Auto-Calculated Hood Size (DW172 Overhang)",
                    icon = Icons.Outlined.Straighten,
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.toggleUnitSystem() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("toggle_units_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isImperial) "ft / in" else "m / mm",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Size Hood from Equipment + DW172 Overhang",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "DW172 Overhang: +${recommendation.recommendedOverhangMm} mm on open sides",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Switch(
                            checked = input.autoSizeHoodFromEquipment,
                            onCheckedChange = { viewModel.setAutoSizeHoodFromEquipment(it) },
                            modifier = Modifier.testTag("toggle_auto_size_hood")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Hood Length (L)",
                            value = if (isImperial) fmt2(effective.hoodLengthM * 3.28084) else fmt2(effective.hoodLengthM),
                            unit = if (isImperial) "ft" else "m",
                            subLabel = "${fmt0(effective.hoodLengthM * 1000)} mm (Equip: ${fmt0(recommendation.totalEquipmentLengthMm)} mm)",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_hood_length_tile")
                        )
                        MetricReadoutTile(
                            label = "Hood Depth (W)",
                            value = if (isImperial) fmt2(effective.hoodDepthM * 3.28084) else fmt2(effective.hoodDepthM),
                            unit = if (isImperial) "ft" else "m",
                            subLabel = "${fmt0(effective.hoodDepthM * 1000)} mm (Equip: ${fmt0(recommendation.maxEquipmentDepthMm)} mm)",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_hood_depth_tile")
                        )
                    }

                    if (!input.autoSizeHoodFromEquipment) {
                        Spacer(Modifier.height(10.dp))
                        ParameterSlider(
                            label = "Manual Hood Length (L)",
                            value = input.hoodLengthM.toFloat(),
                            valueText = "${fmt2(input.hoodLengthM)} m (${fmt0(input.hoodLengthM * 1000)} mm)",
                            valueRange = 1.0f..8.0f,
                            onValueChange = { viewModel.updateHoodLengthM(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Manual Hood Depth (W)",
                            value = input.hoodDepthM.toFloat(),
                            valueText = "${fmt2(input.hoodDepthM)} m (${fmt0(input.hoodDepthM * 1000)} mm)",
                            valueRange = 0.7f..3.0f,
                            onValueChange = { viewModel.updateHoodDepthM(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Manual Overhang",
                            value = input.overhangM.toFloat(),
                            valueText = "${fmt0(input.overhangM * 1000)} mm",
                            valueRange = 0.05f..0.45f,
                            onValueChange = { viewModel.updateOverhangM(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (input.hoodType == HoodType.VENTILATED_CEILING) {
                        val ceilingDisplay = if (isImperial) {
                            "${fmt2(input.ventilatedCeilingHeightM * 3.28084)} ft"
                        } else {
                            "${fmt2(input.ventilatedCeilingHeightM)} m (Plume H = ${fmt2(effective.clearanceHeightM)} m)"
                        }
                        ParameterSlider(
                            label = "Ventilated Ceiling Installation Height",
                            value = input.ventilatedCeilingHeightM.toFloat(),
                            valueText = ceilingDisplay,
                            valueRange = 2.10f..4.00f,
                            onValueChange = { viewModel.updateVentilatedCeilingHeightM(it.toDouble()) },
                            helperText = "Open perimeter: ${fmt2(result.openPerimeterM)} m • Curtain area: ${fmt2(result.openCurtainAreaM2)} m²"
                        )
                    } else {
                        val heightDisplay = if (isImperial) {
                            "${fmt2(effective.clearanceHeightM * 3.28084)} ft"
                        } else {
                            "${fmt2(effective.clearanceHeightM)} m (${fmt0(effective.clearanceHeightM * 1000)} mm)"
                        }
                        ParameterSlider(
                            label = "Cooking Surface to Hood Clearance (H)",
                            value = effective.clearanceHeightM.toFloat(),
                            valueText = heightDisplay,
                            valueRange = 0.5f..2.3f,
                            onValueChange = { viewModel.updateClearanceHeightM(it.toDouble()) },
                            helperText = "Open perimeter: ${fmt2(result.openPerimeterM)} m • Curtain area: ${fmt2(result.openCurtainAreaM2)} m²"
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Suggested Hood Type Banner
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (recommendation.warningIfMismatch != null) {
                            engColors.warnContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (recommendation.warningIfMismatch != null) engColors.warn else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Suggested Hood: ${recommendation.suggestedHoodType.label}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = recommendation.canopyClassTitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = recommendation.rationale,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Filtration: ${recommendation.filtrationSpec}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (recommendation.warningIfMismatch != null) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = engColors.warn,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = recommendation.warningIfMismatch,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = engColors.warn
                                    )
                                }
                            }
                            if (!recommendation.matchesCurrentSelection || recommendation.warningIfMismatch != null) {
                                Button(
                                    onClick = { viewModel.applyRecommendedHood() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("apply_suggested_hood_button")
                                ) {
                                    Text("Apply Suggested Hood & DW172 Overhang")
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        HoodDiagramCanvas(
                            input = effective,
                            result = result,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }

            // STEP 5: Calculation Standard & Extraction Flow Results (m3/h, CFM, m/s)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5. Extraction Standard & Results",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = result.standard.editionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalculationStandard.entries.forEach { std ->
                            val selected = std == input.selectedStandard
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectStandard(std) },
                                label = {
                                    Text(
                                        text = std.shortName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("standard_chip_${std.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                val royalHeroBrush = Brush.linearGradient(
                    colors = listOf(engColors.royalStart, engColors.royalEnd)
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, engColors.royalGold.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(royalHeroBrush)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${effective.hoodPositionNumber.ifBlank { "POS-01" }} • ${result.standard.fullTitle}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = result.governingBasis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = engColors.royalGold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DuctVelocityStatusPill(status = result.ductVelocityStatus)
                        }

                        Column(modifier = Modifier.padding(16.dp)) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricReadoutTile(
                                label = "Airflow Rate",
                                value = fmt0(result.flowM3PerHour),
                                unit = "m³/h",
                                subLabel = "${fmt0(result.flowLitersPerSec)} L/s • ${fmt2(result.flowM3PerSec)} m³/s",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_m3h")
                            )
                            MetricReadoutTile(
                                label = "Imperial Flow",
                                value = fmt0(result.flowCfm),
                                unit = "CFM",
                                subLabel = "Supply ${fmt0(input.makeUpAirRatio * 100)}%: ${fmt0(supply.mechanicalSupplyCfm)} CFM",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_cfm")
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        val ductColor = when (result.ductVelocityStatus) {
                            DuctVelocityStatus.OPTIMAL -> engColors.pass
                            DuctVelocityStatus.LOW_GREASE_TRANSPORT,
                            DuctVelocityStatus.HIGH_VELOCITY -> engColors.warn
                            DuctVelocityStatus.FAIL_NFPA_MIN -> engColors.alert
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricReadoutTile(
                                label = "Hood Face Vel.",
                                value = fmt2(result.faceVelocityMs),
                                unit = "m/s",
                                subLabel = "Capture: ${fmt2(result.captureVelocityMs)} m/s",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_face_ms")
                            )
                            MetricReadoutTile(
                                label = "Duct Velocity",
                                value = fmt2(result.ductVelocityMs),
                                unit = "m/s",
                                subLabel = "${fmt0(result.ductVelocityFpm)} fpm (NFPA ≥ 2.54)",
                                accentColor = ductColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_duct_ms")
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportPdfClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_export_pdf_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                            Button(
                                onClick = onSharePdfClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_share_pdf_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Share Report")
                            }
                        }
                        }
                    }
                }
            }

            // STEP 6: Supply Air Details (BOH vs Open Kitchen)
            item {
                EngineeringSectionCard(
                    title = "6. Kitchen Supply Air Details (${supply.kitchenLayout.shortLabel})",
                    icon = Icons.Outlined.WindPower
                ) {
                    Text(
                        text = "Make-Up Air Delivery Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupplyAirDeliveryMethod.entries.forEach { method ->
                            FilterChip(
                                selected = input.supplyDeliveryMethod == method,
                                onClick = { viewModel.selectSupplyDeliveryMethod(method) },
                                label = { Text(method.shortLabel) },
                                modifier = Modifier.testTag("supply_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Option: Supply Air Provided Through Hood
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (input.supplyThroughHood) {
                            engColors.royalGoldSoft.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (input.supplyThroughHood) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Supply Air Provided Through Hood?",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Calculates optimum laminar hood-integrated MUA from hood size (${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = input.supplyThroughHood,
                                    onCheckedChange = { viewModel.setSupplyThroughHood(it) },
                                    modifier = Modifier.testTag("switch_supply_through_hood")
                                )
                            }

                            AnimatedVisibility(visible = supply.supplyThroughHood) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MetricReadoutTile(
                                            label = "Optimum Hood Supply",
                                            value = fmt0(supply.hoodIntegratedSupplyM3h),
                                            unit = "m³/h",
                                            subLabel = "${fmt0(supply.hoodIntegratedSupplyCfm)} CFM • ${fmt0(supply.hoodIntegratedSupplyLs)} L/s",
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("metric_hood_supply_m3h")
                                        )
                                        MetricReadoutTile(
                                            label = "Room Diffuser Bal.",
                                            value = fmt0(supply.roomDiffuserRemainingSupplyM3h),
                                            unit = "m³/h",
                                            subLabel = "Laminar slot ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s (${supply.hoodIntegratedSupplySharePct}%)",
                                            accentColor = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("metric_room_diffuser_balance")
                                        )
                                    }
                                    Text(
                                        text = supply.hoodSupplySizingNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    ParameterSlider(
                        label = "Mechanical Make-Up Air (MUA) Ratio",
                        value = input.makeUpAirRatio.toFloat(),
                        valueText = "${fmt0(input.makeUpAirRatio * 100)}%",
                        valueRange = 0.65f..1.0f,
                        onValueChange = { viewModel.updateMakeUpAirRatio(it.toDouble()) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Mechanical Supply",
                            value = fmt0(supply.mechanicalSupplyM3h),
                            unit = "m³/h",
                            subLabel = "${fmt0(supply.mechanicalSupplyCfm)} CFM • ${fmt0(supply.mechanicalSupplyLs)} L/s",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricReadoutTile(
                            label = "Transfer Air Bal.",
                            value = fmt0(supply.transferAirM3h),
                            unit = "m³/h",
                            subLabel = "${fmt0(supply.transferAirCfm)} CFM (${supply.targetNegativePressurePa})",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Supply Temp: ${supply.designTempC} • Max Diffuser Vel: ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            supply.supplyNotes.forEach { note ->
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

            // STEP 7: Spigot Sizes, Main Duct Velocity, PCU Link & DCV Provision
            item {
                EngineeringSectionCard(
                    title = "7. Spigots, Main Duct Velocity & DCV",
                    icon = Icons.Outlined.Tune
                ) {
                    // Exhaust & Supply Spigots (Cross-checked with Hood Dimensions)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, engColors.royalGold)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Hood Spigot Sizes (Cross-Checked: ${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "EXHAUST (${spigots.exhaustSpigotCount} × Spigot @ ${fmt0(spigots.exhaustFlowPerSpigotM3h)} m³/h ea)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricReadoutTile(
                                    label = "Circular Exhaust",
                                    value = "Ø${spigots.exhaustCircularDiameterMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.exhaustCircularVelocityMs)} m/s (Opt: ${fmt1(spigots.optimumExhaustSpigotVelocityMs)})",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("exhaust_spigot_circular_tile")
                                )
                                MetricReadoutTile(
                                    label = "Rect. Exhaust",
                                    value = "${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.exhaustRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s",
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("exhaust_spigot_rect_tile")
                                )
                            }
                            Text(
                                text = spigots.exhaustCrossCheckNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (spigots.mainExhaustDuctExceedsMax) engColors.alert else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = engColors.royalGold.copy(alpha = 0.4f))

                            Text(
                                text = "SUPPLY — ${spigots.supplySpigotSourceLabel} (${spigots.supplySpigotCount} × Spigot @ ${fmt0(spigots.supplyDesignFlowForSpigotM3h / spigots.supplySpigotCount)} m³/h ea)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricReadoutTile(
                                    label = "Circular Supply",
                                    value = "Ø${spigots.supplyCircularDiameterMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.supplyCircularVelocityMs)} m/s (Opt: ${fmt1(spigots.optimumSupplySpigotVelocityMs)})",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("supply_spigot_circular_tile")
                                )
                                MetricReadoutTile(
                                    label = "Rect. Supply",
                                    value = "${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.supplyRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s",
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("supply_spigot_rect_tile")
                                )
                            }
                            Text(
                                text = spigots.supplyCrossCheckNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Main Exhaust Duct Sizing (Max Suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DuctShape.entries.forEach { shape ->
                            FilterChip(
                                selected = input.ductShape == shape,
                                onClick = { viewModel.selectDuctShape(shape) },
                                label = { Text(shape.label) },
                                modifier = Modifier.testTag("duct_shape_${shape.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (input.ductShape == DuctShape.RECTANGULAR) {
                        ParameterSlider(
                            label = "Main Duct Width",
                            value = input.ductWidthMm.toFloat(),
                            valueText = "${fmt0(input.ductWidthMm)} mm",
                            valueRange = 200f..1400f,
                            onValueChange = { viewModel.updateDuctWidthMm(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Main Duct Height",
                            value = input.ductHeightMm.toFloat(),
                            valueText = "${fmt0(input.ductHeightMm)} mm",
                            valueRange = 200f..1000f,
                            onValueChange = { viewModel.updateDuctHeightMm(it.toDouble()) },
                            helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s (Max suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)"
                        )
                    } else {
                        ParameterSlider(
                            label = "Circular Main Duct Diameter (Ø)",
                            value = input.ductDiameterMm.toFloat(),
                            valueText = "Ø ${fmt0(input.ductDiameterMm)} mm",
                            valueRange = 200f..1200f,
                            onValueChange = { viewModel.updateDuctDiameterMm(it.toDouble()) },
                            helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s (Max suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)"
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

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
                                imageVector = Icons.Outlined.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "DCV (Demand Control Ventilation)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (dcv.enabled) {
                                        "Idle: ${fmt0(dcv.idleFlowM3h)} m³/h (${dcv.turndownPercent}%) • ~${dcv.estimatedFanEnergySavingsPercent}% fan savings"
                                    } else {
                                        "Disabled (Constant 100% flow)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = input.dcvEnabled,
                            onCheckedChange = { viewModel.setDcvEnabled(it) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "PCU Summary (${pcu.numberOfHoodsConnected} hood(s)): ${fmt0(pcu.totalExtractionFlowM3h)} m³/h • Hood ΔP ${pcu.hoodPressureDropPa} Pa • Fan ESP ${pcu.externalStaticPressurePa} Pa • Fan TSP ${pcu.totalStaticPressurePa} Pa",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onOpenScopeTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_dcv_scope_button")
                    ) {
                        Text("Open PCU Selector & Sizer / DCV / Scopes")
                    }
                }
            }

            // STEP 8: Formula Trace & Compliance Notes
            item {
                EngineeringSectionCard(
                    title = "8. Formula Trace & Compliance Notes",
                    icon = Icons.Outlined.Description,
                    trailing = {
                        IconButton(
                            onClick = { showFormulaDetails = !showFormulaDetails },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showFormulaDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = "Toggle formula breakdown"
                            )
                        }
                    }
                ) {
                    Text(
                        text = result.standard.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedVisibility(visible = showFormulaDetails) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    result.formulaBreakdown.forEach { step ->
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            result.complianceNotes.forEach { note ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp)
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
                }
            }

            // STEP 9: General Disclaimer, Creator Safety & Mandatory Report Notes
            item {
                EngineeringSectionCard(
                    title = "General Disclaimer & Creator Safety",
                    icon = Icons.Outlined.Gavel
                ) {
                    Text(
                        text = CREATOR_SAFETY_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    GENERAL_REPORT_NOTES.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingAppliance?.let { target ->
        EditApplianceDimensionsDialog(
            appliance = target,
            onDismiss = { editingAppliance = null },
            onSave = { lenMm, depMm, kw, fuel ->
                viewModel.updateApplianceDetails(
                    id = target.id,
                    lengthMm = lenMm,
                    depthMm = depMm,
                    powerKw = kw,
                    fuelType = fuel
                )
                editingAppliance = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditApplianceDimensionsDialog(
    appliance: KitchenAppliance,
    onDismiss: () -> Unit,
    onSave: (lengthMm: Double, depthMm: Double, powerKw: Double, fuel: FuelType) -> Unit
) {
    var lenText by remember { mutableStateOf(appliance.lengthMm.toInt().toString()) }
    var depText by remember { mutableStateOf(appliance.depthMm.toInt().toString()) }
    var kwText by remember { mutableStateOf(appliance.powerKw.toString()) }
    var selectedFuel by remember { mutableStateOf(appliance.fuelType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${appliance.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Energy Source",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FuelType.entries.forEach { fuel ->
                        FilterChip(
                            selected = selectedFuel == fuel,
                            onClick = { selectedFuel = fuel },
                            label = { Text(fuel.shortLabel) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lenText,
                        onValueChange = { lenText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Length (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = depText,
                        onValueChange = { depText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Depth (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = kwText,
                    onValueChange = { kwText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Thermal Power (kW)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val l = lenText.toDoubleOrNull()?.coerceIn(200.0, 5000.0) ?: appliance.lengthMm
                    val d = depText.toDoubleOrNull()?.coerceIn(200.0, 3000.0) ?: appliance.depthMm
                    val k = kwText.toDoubleOrNull()?.coerceIn(0.5, 250.0) ?: appliance.powerKw
                    onSave(l, d, k, selectedFuel)
                }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
