package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.CalculationStandard
import com.example.domain.CarbonFilterType
import com.example.domain.CookingDuty
import com.example.domain.DcvTechnology
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.FuelType
import com.example.domain.FullCalculationBundle
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.PcuFanType
import com.example.domain.PreFilterType
import com.example.domain.SupplyAirDeliveryMethod
import com.example.domain.dw172EquipmentCatalogue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab(val label: String) {
    CALCULATOR("Calculator"),
    STANDARDS("Compare"),
    SCOPE_DCV("PCU & Scope"),
    REPORT("Report"),
    ABOUT("About")
}

data class HoodCalculatorUiState(
    val selectedTab: AppTab = AppTab.CALCULATOR,
    val input: HoodCalculationInput = HoodCalculationInput(),
    val bundle: FullCalculationBundle = KitchenHoodCalculator.calculateAll(HoodCalculationInput()),
    val isExportingPdf: Boolean = false,
    val statusMessage: String? = null
)

class HoodCalculatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HoodCalculatorUiState())
    val uiState: StateFlow<HoodCalculatorUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectStandard(standard: CalculationStandard) {
        updateInput { it.copy(selectedStandard = standard) }
    }

    fun selectHoodType(hoodType: HoodType) {
        val snapshot = _uiState.value.input
        if (hoodType == HoodType.CONDENSATE_HOOD && KitchenHoodCalculator.hasCookingEquipment(snapshot)) {
            setStatusMessage("Condensate Hood cannot be selected while cooking equipment is added. Remove cooking equipment first.")
            return
        }
        updateInput { current ->
            when (hoodType) {
                HoodType.CONDENSATE_HOOD -> {
                    val dishwashersOnly = current.appliances.filter { it.isDishwasherEquipment }
                    val nextAppliances = if (current.useApplianceSchedule && dishwashersOnly.isEmpty()) {
                        listOf(dw172EquipmentCatalogue().first { it.isDishwasherEquipment })
                    } else {
                        dishwashersOnly
                    }
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    current.copy(
                        hoodType = HoodType.CONDENSATE_HOOD,
                        appliances = nextAppliances,
                        duty = CookingDuty.LIGHT,
                        fuelType = FuelType.ELECTRIC,
                        treatmentOption = HoodTreatmentOption.NO_OPTION,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.VENTILATED_CEILING -> {
                    val ceilingH = current.ventilatedCeilingHeightM.coerceIn(2.10, 4.00)
                    val derivedClearance = (ceilingH - 0.90).coerceIn(1.10, 3.10)
                    current.copy(
                        hoodType = HoodType.VENTILATED_CEILING,
                        ventilatedCeilingHeightM = ceilingH,
                        clearanceHeightM = derivedClearance
                    )
                }
                else -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    current.copy(hoodType = hoodType, clearanceHeightM = adjustedClearance)
                }
            }
        }
    }

    fun setAutoSizeHoodFromEquipment(autoSize: Boolean) {
        updateInput { current ->
            if (autoSize) {
                current.copy(autoSizeHoodFromEquipment = true)
            } else {
                val eff = _uiState.value.bundle.effectiveInput
                current.copy(
                    autoSizeHoodFromEquipment = false,
                    hoodLengthM = eff.hoodLengthM,
                    hoodDepthM = eff.hoodDepthM,
                    overhangM = eff.overhangM
                )
            }
        }
    }

    fun applyRecommendedHood() {
        val rec = _uiState.value.bundle.hoodRecommendation
        val snapshot = _uiState.value.input
        if (rec.suggestedHoodType == HoodType.CONDENSATE_HOOD && KitchenHoodCalculator.hasCookingEquipment(snapshot)) {
            setStatusMessage("Remove cooking equipment before switching to Condensate Hood.")
            return
        }
        updateInput { current ->
            val nextTreatment = if (rec.suggestedHoodType == HoodType.CONDENSATE_HOOD) {
                HoodTreatmentOption.NO_OPTION
            } else {
                current.treatmentOption
            }
            val nextClearance = if (rec.suggestedHoodType == HoodType.VENTILATED_CEILING) {
                (current.ventilatedCeilingHeightM.coerceIn(2.10, 4.00) - 0.90).coerceIn(1.10, 3.10)
            } else if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                1.15
            } else {
                current.clearanceHeightM
            }
            current.copy(
                hoodType = rec.suggestedHoodType,
                autoSizeHoodFromEquipment = true,
                overhangM = (rec.recommendedOverhangMm / 1000.0),
                treatmentOption = nextTreatment,
                clearanceHeightM = nextClearance
            )
        }
        setStatusMessage("Applied suggested ${rec.suggestedHoodType.label} & DW172 ${rec.recommendedOverhangMm} mm overhang")
    }

    fun selectDuty(duty: CookingDuty) {
        updateInput { current ->
            val solidFuel = current.fuelType == FuelType.SOLID_FUEL || duty == CookingDuty.EXTRA_HEAVY
            val nextTreatment = when {
                current.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
                solidFuel -> HoodTreatmentOption.WATER_MIST
                current.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> current.treatmentOption
            }
            current.copy(duty = duty, treatmentOption = nextTreatment)
        }
    }

    fun selectFuelType(fuelType: FuelType) {
        updateInput { current ->
            val solidFuel = fuelType == FuelType.SOLID_FUEL ||
                (current.useApplianceSchedule && current.appliances.any { it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY })
            val nextTreatment = when {
                current.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
                solidFuel -> HoodTreatmentOption.WATER_MIST
                current.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> current.treatmentOption
            }
            current.copy(fuelType = fuelType, treatmentOption = nextTreatment)
        }
    }

    fun selectTreatmentOption(option: HoodTreatmentOption) {
        val current = _uiState.value.input
        if (current.hoodType == HoodType.CONDENSATE_HOOD && option != HoodTreatmentOption.NO_OPTION) {
            setStatusMessage("Treatment options are only applicable to Cooking Hoods and Ventilated Ceilings.")
            return
        }
        val solidFuelActive = KitchenHoodCalculator.isSolidFuelActive(current)
        if (solidFuelActive && option != HoodTreatmentOption.WATER_MIST) {
            setStatusMessage("Solid Fuel (Charcoal / Wood) operation exclusively requires Water Mist.")
            return
        }
        if (!solidFuelActive && option.requiresSolidFuelOnly) {
            setStatusMessage("Water Mist is exclusively for Charcoal / Wood / Solid Fuel operation.")
            return
        }
        updateInput { it.copy(treatmentOption = option) }
    }

    fun setSupplyThroughHood(enabled: Boolean) {
        updateInput { it.copy(supplyThroughHood = enabled) }
    }

    fun selectKitchenLayout(layout: KitchenLayoutType) {
        updateInput {
            it.copy(
                kitchenLayout = layout,
                makeUpAirRatio = layout.defaultMakeUpAirRatio,
                supplyDeliveryMethod = if (layout == KitchenLayoutType.OPEN_KITCHEN) {
                    SupplyAirDeliveryMethod.CEILING_LAMINAR
                } else {
                    it.supplyDeliveryMethod
                }
            )
        }
    }

    fun selectSupplyDeliveryMethod(method: SupplyAirDeliveryMethod) {
        updateInput { it.copy(supplyDeliveryMethod = method) }
    }

    fun toggleUnitSystem() {
        updateInput { current ->
            val next = if (current.unitSystem == DimensionUnitSystem.METRIC) {
                DimensionUnitSystem.IMPERIAL
            } else {
                DimensionUnitSystem.METRIC
            }
            current.copy(unitSystem = next)
        }
    }

    fun updateHoodPositionNumber(positionNumber: String) {
        updateInput { it.copy(hoodPositionNumber = positionNumber) }
    }

    fun updateHoodLengthM(lengthM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodLengthM = lengthM.coerceIn(0.6, 20.0)) }
    }

    fun updateHoodDepthM(depthM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodDepthM = depthM.coerceIn(0.5, 5.0)) }
    }

    fun updateVentilatedCeilingHeightM(heightM: Double) {
        val clampedCeiling = heightM.coerceIn(2.10, 4.00)
        val derivedClearance = (clampedCeiling - 0.90).coerceIn(1.10, 3.10)
        updateInput {
            it.copy(
                ventilatedCeilingHeightM = clampedCeiling,
                clearanceHeightM = if (it.hoodType == HoodType.VENTILATED_CEILING) derivedClearance else it.clearanceHeightM
            )
        }
    }

    fun updateClearanceHeightM(heightM: Double) {
        updateInput { current ->
            if (current.hoodType == HoodType.VENTILATED_CEILING) {
                val derivedCeiling = (heightM + 0.90).coerceIn(2.10, 4.00)
                current.copy(
                    ventilatedCeilingHeightM = derivedCeiling,
                    clearanceHeightM = (derivedCeiling - 0.90).coerceIn(1.10, 3.10)
                )
            } else {
                current.copy(clearanceHeightM = heightM.coerceIn(0.4, 2.5))
            }
        }
    }

    fun updateOverhangM(overhangM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, overhangM = overhangM.coerceIn(0.0, 0.6)) }
    }

    fun setUseApplianceSchedule(useSchedule: Boolean) {
        updateInput { current ->
            deriveEquipmentAggregates(current.copy(useApplianceSchedule = useSchedule))
        }
    }

    fun updateManualTotalKw(kw: Double) {
        updateInput { it.copy(manualTotalKw = kw.coerceIn(1.0, 1000.0)) }
    }

    fun updateSimultaneityFactor(factor: Double) {
        updateInput { it.copy(simultaneityFactor = factor.coerceIn(0.3, 1.0)) }
    }

    fun addAppliance(preset: KitchenAppliance) {
        val snapshot = _uiState.value.input
        if (snapshot.hoodType == HoodType.CONDENSATE_HOOD && !preset.isDishwasherEquipment) {
            setStatusMessage("Cooking equipment cannot be added when Condensate Hood is selected. Switch hood type first.")
            return
        }
        updateInput { current ->
            val newItem = preset.copy(id = java.util.UUID.randomUUID().toString())
            val nextList = current.appliances + newItem
            deriveEquipmentAggregates(current.copy(useApplianceSchedule = true, appliances = nextList))
        }
    }

    fun updateApplianceDetails(
        id: String,
        lengthMm: Double? = null,
        depthMm: Double? = null,
        powerKw: Double? = null,
        fuelType: FuelType? = null
    ) {
        updateInput { current ->
            val updated = current.appliances.map { item ->
                if (item.id == id) {
                    item.copy(
                        lengthMm = lengthMm?.coerceIn(200.0, 5000.0) ?: item.lengthMm,
                        depthMm = depthMm?.coerceIn(200.0, 3000.0) ?: item.depthMm,
                        powerKw = powerKw?.coerceIn(0.5, 250.0) ?: item.powerKw,
                        fuelType = fuelType ?: item.fuelType
                    )
                } else {
                    item
                }
            }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    fun updateApplianceQuantity(id: String, delta: Int) {
        updateInput { current ->
            val updated = current.appliances.mapNotNull { item ->
                if (item.id == id) {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty.coerceAtMost(20))
                } else {
                    item
                }
            }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    fun removeAppliance(id: String) {
        updateInput { current ->
            val updated = current.appliances.filterNot { it.id == id }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    private fun deriveEquipmentAggregates(input: HoodCalculationInput): HoodCalculationInput {
        val solidFuelNoList = input.fuelType == FuelType.SOLID_FUEL || input.duty == CookingDuty.EXTRA_HEAVY
        if (input.appliances.isEmpty()) {
            val cleanedTreatment = when {
                input.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
                solidFuelNoList -> HoodTreatmentOption.WATER_MIST
                input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> input.treatmentOption
            }
            return input.copy(treatmentOption = cleanedTreatment)
        }
        val highestDuty = input.appliances.maxByOrNull { it.duty.ordinal }?.duty ?: input.duty
        val dominantFuel = when {
            input.appliances.any { it.fuelType == FuelType.SOLID_FUEL } -> FuelType.SOLID_FUEL
            input.appliances.any { it.fuelType == FuelType.GAS } -> FuelType.GAS
            else -> FuelType.ELECTRIC
        }
        val hasSolid = dominantFuel == FuelType.SOLID_FUEL || highestDuty == CookingDuty.EXTRA_HEAVY
        val nextTreatment = when {
            input.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
            hasSolid -> HoodTreatmentOption.WATER_MIST
            input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
            else -> input.treatmentOption
        }
        return input.copy(duty = highestDuty, fuelType = dominantFuel, treatmentOption = nextTreatment)
    }

    fun selectDuctShape(shape: DuctShape) {
        updateInput { it.copy(ductShape = shape) }
    }

    fun updateDuctWidthMm(widthMm: Double) {
        updateInput { it.copy(ductWidthMm = widthMm.coerceIn(100.0, 3000.0)) }
    }

    fun updateDuctHeightMm(heightMm: Double) {
        updateInput { it.copy(ductHeightMm = heightMm.coerceIn(100.0, 3000.0)) }
    }

    fun updateDuctDiameterMm(diameterMm: Double) {
        updateInput { it.copy(ductDiameterMm = diameterMm.coerceIn(100.0, 2500.0)) }
    }

    fun updateMakeUpAirRatio(ratio: Double) {
        updateInput { it.copy(makeUpAirRatio = ratio.coerceIn(0.5, 1.0)) }
    }

    fun setDcvEnabled(enabled: Boolean) {
        updateInput { it.copy(dcvEnabled = enabled) }
    }

    fun selectDcvTechnology(tech: DcvTechnology) {
        updateInput { it.copy(dcvTechnology = tech) }
    }

    fun updateDcvIdleTurndown(ratio: Double) {
        updateInput { it.copy(dcvIdleTurndownRatio = ratio.coerceIn(0.40, 0.80)) }
    }

    fun updateDcvPeakShare(share: Double) {
        updateInput { it.copy(dcvPeakOperatingShare = share.coerceIn(0.15, 0.90)) }
    }

    fun updatePcuConnectedHoods(count: Int) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(numberOfHoodsConnected = count.coerceIn(1, 12)))
        }
    }

    fun setPcuAutoTotalFlow(auto: Boolean) {
        updateInput { current ->
            val currentPerHood = _uiState.value.bundle.primaryResult.flowM3PerHour * current.pcuInput.numberOfHoodsConnected
            current.copy(
                pcuInput = current.pcuInput.copy(
                    autoTotalFlowFromHoods = auto,
                    manualTotalFlowM3h = if (!auto) currentPerHood else current.pcuInput.manualTotalFlowM3h
                )
            )
        }
    }

    fun updatePcuManualTotalFlowM3h(flowM3h: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(manualTotalFlowM3h = flowM3h.coerceIn(500.0, 200000.0)))
        }
    }

    fun setPcuAutoExternalStatic(auto: Boolean) {
        updateInput { current ->
            val computedEsp = (_uiState.value.bundle.hoodPressureDropPa + current.pcuInput.ductworkAndDischargeLossPa)
                .coerceIn(100.0, 3000.0)
            current.copy(
                pcuInput = current.pcuInput.copy(
                    autoCalculateExternalStaticPressure = auto,
                    manualExternalStaticPressurePa = if (!auto) computedEsp else current.pcuInput.manualExternalStaticPressurePa
                )
            )
        }
    }

    fun updatePcuDuctworkLossPa(lossPa: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(ductworkAndDischargeLossPa = lossPa.coerceIn(50.0, 2000.0)))
        }
    }

    fun updatePcuManualExternalStaticPa(espPa: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(manualExternalStaticPressurePa = espPa.coerceIn(100.0, 3000.0)))
        }
    }

    fun selectPcuPreFilter(type: PreFilterType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(preFilter = type)) }
    }

    fun setPcuBagFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(bagFilterEnabled = enabled)) }
    }

    fun setPcuUvcFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(uvcFilterEnabled = enabled)) }
    }

    fun setPcuEsp(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(espEnabled = enabled)) }
    }

    fun setPcuHepaFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(hepaFilterEnabled = enabled)) }
    }

    fun selectPcuCarbonFilter(type: CarbonFilterType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(carbonFilter = type)) }
    }

    fun setPcuFanEnabled(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(fanEnabled = enabled)) }
    }

    fun selectPcuFanType(type: PcuFanType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(fanType = type)) }
    }

    fun setPcuVfdEnabled(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(vfdEnabled = enabled)) }
    }

    fun updateProjectMetadata(
        projectName: String? = null,
        hoodPositionNumber: String? = null,
        hoodTag: String? = null,
        engineerName: String? = null,
        clientName: String? = null,
        projectNotes: String? = null
    ) {
        updateInput { current ->
            current.copy(
                projectName = projectName ?: current.projectName,
                hoodPositionNumber = hoodPositionNumber ?: current.hoodPositionNumber,
                hoodTag = hoodTag ?: current.hoodTag,
                engineerName = engineerName ?: current.engineerName,
                clientName = clientName ?: current.clientName,
                projectNotes = projectNotes ?: current.projectNotes
            )
        }
    }

    fun resetDefaults() {
        val defaultInput = HoodCalculationInput()
        _uiState.update {
            it.copy(
                input = defaultInput,
                bundle = KitchenHoodCalculator.calculateAll(defaultInput),
                statusMessage = "Inputs reset to standard engineering defaults"
            )
        }
    }

    fun setExportingPdf(exporting: Boolean) {
        _uiState.update { it.copy(isExportingPdf = exporting) }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private fun updateInput(transform: (HoodCalculationInput) -> HoodCalculationInput) {
        _uiState.update { current ->
            val nextInput = transform(current.input)
            current.copy(
                input = nextInput,
                bundle = KitchenHoodCalculator.calculateAll(nextInput)
            )
        }
    }
}
