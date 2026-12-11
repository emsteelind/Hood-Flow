package com.example.domain

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object KitchenHoodCalculator {

    private const val CFM_TO_M3H = 1.6990108
    private const val M3H_TO_LS = 1.0 / 3.6
    private const val MS_TO_FPM = 196.850394
    private const val NFPA_MIN_DUCT_VELOCITY_MS = 2.54

    private val STANDARD_DUCT_DIAMETERS_MM = listOf(
        150, 200, 250, 300, 315, 355, 400, 450, 500, 560, 600, 630, 710, 800, 900, 1000, 1120, 1250
    )

    fun calculateAll(input: HoodCalculationInput): FullCalculationBundle {
        val sanitized = sanitizeInput(input)
        val hoodRecommendation = recommendHoodType(sanitized)

        // When autoSizeHoodFromEquipment is active and equipment is listed, compute hood L & W & overhang per DW172
        val effectiveInput = if (sanitized.autoSizeHoodFromEquipment && sanitized.useApplianceSchedule && sanitized.appliances.isNotEmpty()) {
            sanitized.copy(
                hoodLengthM = hoodRecommendation.autoCalculatedHoodLengthM.coerceIn(0.6, 20.0),
                hoodDepthM = hoodRecommendation.autoCalculatedHoodDepthM.coerceIn(0.5, 5.0),
                overhangM = (hoodRecommendation.recommendedOverhangMm / 1000.0).coerceIn(0.0, 0.6)
            )
        } else {
            sanitized
        }

        val allResults = CalculationStandard.entries.map { standard ->
            calculateForStandard(effectiveInput, standard)
        }
        val primary = allResults.first { it.standard == effectiveInput.selectedStandard }
        val supplyAirResult = computeSupplyAir(effectiveInput, primary)
        val dcvResult = computeDcv(effectiveInput, primary)
        val hoodPressureDropPa = effectiveInput.treatmentOption.pressureDropPa
        val spigotSizing = computeSpigotSizing(effectiveInput, primary, supplyAirResult)
        val pcuResult = computePcuSizing(effectiveInput, primary, hoodPressureDropPa)
        val contractorScopes = buildContractorScopes(effectiveInput, primary, supplyAirResult, dcvResult)
        val generalRegulatoryNotes = buildGeneralRegulatoryNotes(effectiveInput, hoodRecommendation)
        val contractorDosAndDonts = buildContractorDosAndDonts(effectiveInput, primary, supplyAirResult, dcvResult)

        return FullCalculationBundle(
            input = sanitized,
            effectiveInput = effectiveInput,
            primaryResult = primary,
            allStandardResults = allResults,
            hoodRecommendation = hoodRecommendation,
            supplyAirResult = supplyAirResult,
            dcvResult = dcvResult,
            contractorScopes = contractorScopes,
            generalRegulatoryNotes = generalRegulatoryNotes,
            contractorDosAndDonts = contractorDosAndDonts,
            hoodPressureDropPa = hoodPressureDropPa,
            spigotSizing = spigotSizing,
            pcuResult = pcuResult
        )
    }

    fun calculateForStandard(
        rawInput: HoodCalculationInput,
        standard: CalculationStandard = rawInput.selectedStandard
    ): StandardCalculationResult {
        val input = sanitizeInput(rawInput)

        val canopyFaceAreaM2 = input.hoodLengthM * input.hoodDepthM
        val openPerimeterM = when (input.hoodType) {
            HoodType.WALL_CANOPY, HoodType.CONDENSATE_HOOD -> input.hoodLengthM + (2.0 * input.hoodDepthM)
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND, HoodType.VENTILATED_CEILING -> 2.0 * (input.hoodLengthM + input.hoodDepthM)
            HoodType.BACKSHELF -> input.hoodLengthM + input.hoodDepthM
        }
        val openCurtainAreaM2 = openPerimeterM * input.clearanceHeightM

        val ductAreaM2 = when (input.ductShape) {
            DuctShape.RECTANGULAR -> (input.ductWidthMm / 1000.0) * (input.ductHeightMm / 1000.0)
            DuctShape.CIRCULAR -> PI * ((input.ductDiameterMm / 1000.0) / 2.0).pow(2)
        }.coerceAtLeast(0.01)

        val applianceLengthM = max(0.4, input.hoodLengthM - (2.0 * input.overhangM))
        val applianceDepthM = when (input.hoodType) {
            HoodType.WALL_CANOPY, HoodType.BACKSHELF, HoodType.CONDENSATE_HOOD -> max(0.35, input.hoodDepthM - input.overhangM)
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND, HoodType.VENTILATED_CEILING -> max(0.4, input.hoodDepthM - (2.0 * input.overhangM))
        }
        val hydraulicDiameterM = (2.0 * applianceLengthM * applianceDepthM) / (applianceLengthM + applianceDepthM)

        val totalConnectedKw = input.effectiveConnectedKw
        val convectiveShare = input.duty.defaultConvectiveShare
        val sensibleConvectiveKw = (totalConnectedKw * convectiveShare * input.simultaneityFactor).coerceAtLeast(1.0)

        val computation = when (standard) {
            CalculationStandard.DW172 -> computeDw172(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                sensibleConvectiveKw = sensibleConvectiveKw,
                hydraulicDiameterM = hydraulicDiameterM
            )
            CalculationStandard.ASTM -> computeAstm(input = input)
            CalculationStandard.VDI_2052 -> computeVdi2052(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                sensibleConvectiveKw = sensibleConvectiveKw,
                hydraulicDiameterM = hydraulicDiameterM
            )
            CalculationStandard.SS_53 -> computeSs53(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                openCurtainAreaM2 = openCurtainAreaM2
            )
            CalculationStandard.NFPA_96 -> computeNfpa96(
                input = input,
                openCurtainAreaM2 = openCurtainAreaM2
            )
        }

        val flowM3h = computation.flowM3PerHour
        val flowCfm = flowM3h / CFM_TO_M3H
        val flowLs = flowM3h * M3H_TO_LS
        val flowM3s = flowM3h / 3600.0

        val faceVelocityMs = flowM3s / canopyFaceAreaM2
        val captureVelocityMs = flowM3s / openCurtainAreaM2
        val ductVelocityMs = flowM3s / ductAreaM2
        val ductVelocityFpm = ductVelocityMs * MS_TO_FPM

        val ductStatus = evaluateDuctVelocity(ductVelocityMs)

        val makeUpAirM3h = flowM3h * input.makeUpAirRatio
        val makeUpAirCfm = makeUpAirM3h / CFM_TO_M3H

        val notes = buildComplianceNotes(
            input = input,
            faceVelocityMs = faceVelocityMs,
            captureVelocityMs = captureVelocityMs,
            ductVelocityMs = ductVelocityMs,
            ductStatus = ductStatus
        )

        return StandardCalculationResult(
            standard = standard,
            flowM3PerHour = flowM3h,
            flowCfm = flowCfm,
            flowLitersPerSec = flowLs,
            flowM3PerSec = flowM3s,
            faceVelocityMs = faceVelocityMs,
            captureVelocityMs = captureVelocityMs,
            ductVelocityMs = ductVelocityMs,
            ductVelocityFpm = ductVelocityFpm,
            ductVelocityStatus = ductStatus,
            makeUpAirM3PerHour = makeUpAirM3h,
            makeUpAirCfm = makeUpAirCfm,
            canopyFaceAreaM2 = canopyFaceAreaM2,
            openPerimeterM = openPerimeterM,
            openCurtainAreaM2 = openCurtainAreaM2,
            ductAreaM2 = ductAreaM2,
            sensibleConvectiveKw = sensibleConvectiveKw,
            hydraulicDiameterM = hydraulicDiameterM,
            governingBasis = computation.governingBasis,
            formulaBreakdown = computation.breakdown,
            complianceNotes = notes
        )
    }

    /**
     * Computes DW172 overhang suggestions and auto-calculated hood dimensions from the
     * equipment schedule dimensions (L_equip, D_equip) and recommends the optimal canopy type.
     */
    fun recommendHoodType(input: HoodCalculationInput): HoodRecommendation {
        val apps = if (input.useApplianceSchedule && input.appliances.isNotEmpty()) {
            input.appliances
        } else {
            emptyList()
        }

        val hasSolidFuel = input.fuelType == FuelType.SOLID_FUEL ||
            apps.any { it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY }
        val hasHeavyGrease = input.duty == CookingDuty.HEAVY ||
            apps.any { it.duty == CookingDuty.HEAVY }
        val isDishwasherOnly = apps.isNotEmpty() && apps.all { it.isDishwasherEquipment }
        val steamOnly = apps.isNotEmpty() && apps.all { it.isSteamOrVapourOnly }
        val hasSteamEquipment = apps.any { it.isSteamOrVapourOnly }
        val totalKw = input.effectiveConnectedKw

        // Equipment footprint from entered equipment dimensions
        val totalEquipLenMm = if (apps.isNotEmpty()) {
            apps.sumOf { it.lengthMm * it.quantity }.coerceIn(400.0, 18000.0)
        } else {
            (input.hoodLengthM * 1000.0 - 2.0 * input.overhangM * 1000.0).coerceAtLeast(600.0)
        }
        val maxEquipDepthMm = if (apps.isNotEmpty()) {
            apps.maxOf { it.depthMm }.coerceIn(400.0, 3500.0)
        } else {
            (input.hoodDepthM * 1000.0 - input.overhangM * 1000.0).coerceAtLeast(500.0)
        }

        // DW172 (2018) minimum side/front overhang suggestions:
        val recommendedOverhangMm = when {
            hasSolidFuel -> 300
            hasHeavyGrease -> 250
            hasSteamEquipment -> 200
            else -> 150
        }

        // Auto-calculate Hood Length & Depth per DW172 overhang and selected HoodType
        val overhangM = recommendedOverhangMm / 1000.0
        val equipLenM = totalEquipLenMm / 1000.0
        val equipDepthM = maxEquipDepthMm / 1000.0

        val autoHoodLengthM = when (input.hoodType) {
            HoodType.DOUBLE_ISLAND -> (equipLenM / 2.0).coerceAtLeast(1.0) + 2.0 * overhangM
            HoodType.VENTILATED_CEILING -> equipLenM + 2.0 * max(0.30, overhangM)
            else -> equipLenM + 2.0 * overhangM
        }
        val autoHoodDepthM = when (input.hoodType) {
            HoodType.WALL_CANOPY, HoodType.CONDENSATE_HOOD -> equipDepthM + overhangM
            HoodType.ISLAND_SINGLE -> equipDepthM + 2.0 * overhangM
            HoodType.DOUBLE_ISLAND -> (equipDepthM * 2.0) + 2.0 * overhangM
            HoodType.BACKSHELF -> (equipDepthM * 0.85).coerceAtLeast(0.55)
            HoodType.VENTILATED_CEILING -> equipDepthM + 2.0 * max(0.30, overhangM)
        }

        val wideCookingBlock = equipDepthM >= 1.5 || totalKw >= 85.0
        // Condensate hood is ONLY suggested when dishwashers/warewashers only (never when cooking equipment is added)
        val suggestedType = when {
            isDishwasherOnly -> HoodType.CONDENSATE_HOOD
            input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && !hasSolidFuel && input.clearanceHeightM >= 1.40 ->
                HoodType.VENTILATED_CEILING
            wideCookingBlock -> HoodType.DOUBLE_ISLAND
            input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && !hasSolidFuel && equipDepthM >= 1.15 ->
                HoodType.ISLAND_SINGLE
            hasSolidFuel || hasHeavyGrease -> HoodType.WALL_CANOPY
            apps.isNotEmpty() && !steamOnly && totalKw <= 32.0 && equipDepthM <= 0.85 && input.clearanceHeightM <= 0.95 ->
                HoodType.BACKSHELF
            else -> HoodType.WALL_CANOPY
        }

        val treatmentSuffix = if (input.hoodType != HoodType.CONDENSATE_HOOD && input.treatmentOption != HoodTreatmentOption.NO_OPTION) {
            " + ${input.treatmentOption.label}"
        } else {
            ""
        }

        val canopyClassTitle = when {
            hasSolidFuel -> "Type I Extra-Heavy Solid Fuel Canopy (Water Mist + Spark-Arrestor Baffles)"
            input.hoodType == HoodType.VENTILATED_CEILING -> "Ventilated Ceiling Plenum System$treatmentSuffix (DW172 / VDI 2052)"
            isDishwasherOnly || input.hoodType == HoodType.CONDENSATE_HOOD -> "Type II Dishwasher Condensate Canopy (Sloped Perimeter Gutter & Drain)"
            hasHeavyGrease -> "Type I Heavy-Duty Deep-Plenum Grease Canopy$treatmentSuffix"
            input.duty == CookingDuty.LIGHT -> "Type I Light-Duty Canopy$treatmentSuffix"
            else -> "Type I Standard Commercial Grease Canopy$treatmentSuffix"
        }

        val treatmentSpec = when (input.treatmentOption) {
            HoodTreatmentOption.NO_OPTION -> ""
            HoodTreatmentOption.UVC -> " + UL-listed UV-C photolysis cassettes (ozone/grease oxidation with filter interlock)"
            HoodTreatmentOption.WATER_MIST -> " + Continuous Water Mist spark-arrestor & flue-cooling curtain (mandatory for Solid Fuel)"
            HoodTreatmentOption.WATER_WASH -> " + Automated hot-water/detergent wash-down plenum manifold & drain"
            HoodTreatmentOption.UVC_MISTY_COMBINED -> " + Combined UV-C photolysis lamps + fine mist vapour conditioning"
            HoodTreatmentOption.UVC_WATER_WASH -> " + UV-C grease oxidation paired with automated plenum water-wash"
            HoodTreatmentOption.WATER_WASH_MISTY -> " + Automated water-wash cycle combined with continuous mist scrubbing"
            HoodTreatmentOption.UVC_WATER_WASH_MISTY -> " + Tri-stage UV-C photolysis + automated water-wash + mist scrubbing"
        }

        val filtrationSpec = when {
            hasSolidFuel -> "Heavy-duty UL 1046 spark-arrestor baffles$treatmentSpec; dedicated welded black-iron exhaust riser."
            input.hoodType == HoodType.VENTILATED_CEILING -> "Modular stainless extract/supply cassettes with UL 1046 cyclone/baffle cartridges$treatmentSpec."
            isDishwasherOnly || input.hoodType == HoodType.CONDENSATE_HOOD -> "Baffle-free stainless plenum with sloped perimeter condensate gutter & 15–25 mm indirect drain pipe (IMC §507.3)."
            hasHeavyGrease -> "High-efficiency UL 1046 stainless steel baffle filters (≥ 500 mm deep plenum)$treatmentSpec."
            else -> "45° angled UL 1046 stainless flame-shield baffle filters with grease tray$treatmentSpec."
        }

        val rationale = when {
            hasSolidFuel -> "Solid fuel / charcoal / wood equipment generates sparks and intense heat—DW172 requires ≥ 300 mm overhang and exclusive Water Mist protection."
            isDishwasherOnly -> "Dishwashers emit non-grease steam surges on door opening—DW172 & IMC §507.3 require a Type II Condensate Hood with ≥ 200 mm overhang & drain (no cooking equipment permitted)."
            input.hoodType == HoodType.VENTILATED_CEILING -> "Ventilated Ceiling installed at ${fmt2(input.ventilatedCeilingHeightM)} m (H = ${fmt2(input.clearanceHeightM)} m plume rise) eliminates canopy bulk with ≥ 300 mm capture margin."
            hasHeavyGrease -> "Chargrills / wok burners create high-velocity thermal plumes—DW172 recommends ≥ 250 mm overhang and a deep-plenum Type I canopy."
            hasSteamEquipment -> "Cooking line includes steam/combi equipment—DW172 recommends 200 mm overhang under a Type I canopy to capture door-opening steam surges."
            else -> "Standard light/medium cooking line (${fmt1(totalKw)} kW) is served by a Wall or Island Type I canopy with 150 mm DW172 side/front overhang."
        }

        val matchesCurrent = input.hoodType == suggestedType ||
            (suggestedType == HoodType.WALL_CANOPY && input.hoodType == HoodType.ISLAND_SINGLE && !hasSolidFuel) ||
            (input.hoodType == HoodType.VENTILATED_CEILING && !hasSolidFuel && !isDishwasherOnly)

        val actualOverhangMm = (input.overhangM * 1000.0).roundToInt()
        val warning = when {
            (hasSolidFuel || hasHeavyGrease) && input.hoodType == HoodType.BACKSHELF ->
                "Backshelf hood is NOT suitable for Chargrills, Woks, or Solid Fuel equipment; switch to a full Wall or Island Canopy."
            input.hoodType == HoodType.CONDENSATE_HOOD && !isDishwasherOnly && apps.isNotEmpty() ->
                "Type II Condensate Hood cannot be used with cooking equipment. Use dishwashers only or switch to a Type I hood."
            hasSolidFuel && input.hoodType == HoodType.VENTILATED_CEILING ->
                "Solid fuel appliances (charcoal/wood/tandoor) require a dedicated UL 710 / NFPA 96 Type I canopy with Water Mist rather than an open ventilated ceiling."
            !input.autoSizeHoodFromEquipment && actualOverhangMm < recommendedOverhangMm ->
                "Manual overhang ($actualOverhangMm mm) is below the $recommendedOverhangMm mm DW172 recommendation for these appliances."
            else -> null
        }

        return HoodRecommendation(
            suggestedHoodType = suggestedType,
            canopyClassTitle = canopyClassTitle,
            filtrationSpec = filtrationSpec,
            recommendedOverhangMm = recommendedOverhangMm,
            totalEquipmentLengthMm = totalEquipLenMm,
            maxEquipmentDepthMm = maxEquipDepthMm,
            autoCalculatedHoodLengthM = autoHoodLengthM,
            autoCalculatedHoodDepthM = autoHoodDepthM,
            rationale = rationale,
            matchesCurrentSelection = matchesCurrent,
            warningIfMismatch = warning
        )
    }

    private fun computeSupplyAir(
        input: HoodCalculationInput,
        primary: StandardCalculationResult
    ): SupplyAirResult {
        val mechSupplyM3h = primary.flowM3PerHour * input.makeUpAirRatio
        val mechSupplyCfm = mechSupplyM3h / CFM_TO_M3H
        val mechSupplyLs = mechSupplyM3h * M3H_TO_LS
        val transferM3h = (primary.flowM3PerHour - mechSupplyM3h).coerceAtLeast(0.0)
        val transferCfm = transferM3h / CFM_TO_M3H

        val targetSupplyDuctVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 4.5 else 5.5
        val supplyDuctAreaM2 = (mechSupplyM3h / 3600.0) / targetSupplyDuctVelMs

        // Optimum Supply Air Provided Through Hood (based on hood dimensions L × W)
        val hoodPlenumAreaM2 = when (input.hoodType) {
            HoodType.VENTILATED_CEILING -> (input.hoodLengthM * input.hoodDepthM * 0.30).coerceAtLeast(0.20)
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND -> (2.0 * input.hoodLengthM * 0.30).coerceAtLeast(0.20)
            else -> (input.hoodLengthM * 0.35).coerceAtLeast(0.15)
        }
        val targetSlotVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 0.22 else 0.25
        val depthScale = (input.hoodDepthM / 1.05).coerceIn(0.85, 1.35)
        val rawOptimumHoodM3h = hoodPlenumAreaM2 * targetSlotVelMs * 3600.0 * depthScale

        val hoodIntegratedSupplyM3h = if (input.supplyThroughHood) {
            rawOptimumHoodM3h.coerceIn(
                (mechSupplyM3h * 0.15).coerceAtLeast(100.0),
                minOf(mechSupplyM3h, primary.flowM3PerHour * 0.55)
            )
        } else {
            0.0
        }
        val hoodIntegratedSupplyCfm = hoodIntegratedSupplyM3h / CFM_TO_M3H
        val hoodIntegratedSupplyLs = hoodIntegratedSupplyM3h * M3H_TO_LS
        val hoodIntegratedSlotVelMs = if (input.supplyThroughHood) {
            (hoodIntegratedSupplyM3h / 3600.0) / hoodPlenumAreaM2
        } else {
            0.0
        }
        val hoodSupplySharePct = if (input.supplyThroughHood && primary.flowM3PerHour > 0.0) {
            ((hoodIntegratedSupplyM3h / primary.flowM3PerHour) * 100.0).roundToInt()
        } else {
            0
        }
        val roomRemainingM3h = (mechSupplyM3h - hoodIntegratedSupplyM3h).coerceAtLeast(0.0)
        val roomRemainingCfm = roomRemainingM3h / CFM_TO_M3H

        val hoodSupplySizingNote = if (input.supplyThroughHood) {
            "Optimum Hood-Integrated Supply: ${fmt0(hoodIntegratedSupplyM3h)} m³/h (${fmt0(hoodIntegratedSupplyCfm)} CFM / ${fmt0(hoodIntegratedSupplyLs)} L/s) sized for ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m ${input.hoodType.shortLabel} across ${fmt2(hoodPlenumAreaM2)} m² perforated laminar plenum at ${fmt2(hoodIntegratedSlotVelMs)} m/s (${hoodSupplySharePct}% of extract); deliver remaining ${fmt0(roomRemainingM3h)} m³/h (${fmt0(roomRemainingCfm)} CFM) via room ceiling diffusers."
        } else {
            "100% of mechanical supply (${fmt0(mechSupplyM3h)} m³/h / ${fmt0(mechSupplyCfm)} CFM) delivered externally via ${input.supplyDeliveryMethod.shortLabel}."
        }

        val notes = mutableListOf<String>()
        notes.add(input.kitchenLayout.engineeringGuidance)
        notes.add(input.supplyDeliveryMethod.technicalNote)
        if (input.supplyThroughHood) {
            notes.add(hoodSupplySizingNote)
        }
        if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && input.makeUpAirRatio < 0.85) {
            notes.add("ALERT: Open Kitchen make-up air (${fmt0(input.makeUpAirRatio * 100)}%) is below 85%; excessive dining transfer may cause HVAC imbalance or noise at pass-through.")
        }
        if (!input.supplyThroughHood && input.supplyDeliveryMethod == SupplyAirDeliveryMethod.HOOD_FRONT_PERFORATED) {
            notes.add("DW172 / ASHRAE Warning: Limit hood-integrated front supply to ≤ 20% of total MUA (${fmt0(mechSupplyM3h * 0.20)} m³/h) or enable 'Supply Through Hood' above for dimension-optimized laminar sizing.")
        }
        notes.add("Recommended supply riser area at ${fmt1(targetSupplyDuctVelMs)} m/s: ${fmt3(supplyDuctAreaM2)} m² (diffuser discharge ≤ ${fmt2(input.kitchenLayout.maxDiffuserVelocityMs)} m/s).")

        return SupplyAirResult(
            kitchenLayout = input.kitchenLayout,
            deliveryMethod = input.supplyDeliveryMethod,
            mechanicalSupplyM3h = mechSupplyM3h,
            mechanicalSupplyCfm = mechSupplyCfm,
            mechanicalSupplyLs = mechSupplyLs,
            transferAirM3h = transferM3h,
            transferAirCfm = transferCfm,
            recommendedSupplyDuctAreaM2 = supplyDuctAreaM2,
            supplyDuctVelocityMs = targetSupplyDuctVelMs,
            maxTerminalDiffuserVelocityMs = input.kitchenLayout.maxDiffuserVelocityMs,
            targetNegativePressurePa = input.kitchenLayout.targetNegativePressurePa,
            designTempC = input.kitchenLayout.supplyDesignTempC,
            supplyNotes = notes,
            supplyThroughHood = input.supplyThroughHood,
            hoodIntegratedSupplyM3h = hoodIntegratedSupplyM3h,
            hoodIntegratedSupplyCfm = hoodIntegratedSupplyCfm,
            hoodIntegratedSupplyLs = hoodIntegratedSupplyLs,
            hoodIntegratedSlotVelocityMs = hoodIntegratedSlotVelMs,
            hoodIntegratedSupplySharePct = hoodSupplySharePct,
            roomDiffuserRemainingSupplyM3h = roomRemainingM3h,
            roomDiffuserRemainingSupplyCfm = roomRemainingCfm,
            hoodSupplySizingNote = hoodSupplySizingNote
        )
    }

    private fun computeDcv(
        input: HoodCalculationInput,
        primary: StandardCalculationResult
    ): DcvCalculationResult {
        val turndown = input.dcvIdleTurndownRatio.coerceIn(0.40, 0.80)
        val idleFlowM3h = primary.flowM3PerHour * turndown
        val idleFlowCfm = idleFlowM3h / CFM_TO_M3H
        val idleFaceVel = primary.faceVelocityMs * turndown
        val idleDuctVel = primary.ductVelocityMs * turndown
        val idleMeetsNfpa = idleDuctVel >= NFPA_MIN_DUCT_VELOCITY_MS

        val peakShare = input.dcvPeakOperatingShare.coerceIn(0.15, 0.90)
        val avgPowerFactor = peakShare * 1.0 + (1.0 - peakShare) * turndown.pow(3)
        val savingsPct = if (input.dcvEnabled) {
            ((1.0 - avgPowerFactor) * 100.0).roundToInt().coerceIn(5, 75)
        } else {
            0
        }

        val reqs = mutableListOf<String>()
        reqs.add(input.dcvTechnology.sensorSummary)
        reqs.add("VFD minimum frequency clamp must preserve ≥ ${fmt2(NFPA_MIN_DUCT_VELOCITY_MS)} m/s (500 fpm) in exhaust duct during idle mode (Current idle duct velocity: ${fmt2(idleDuctVel)} m/s).")
        if (!idleMeetsNfpa) {
            reqs.add("WARNING: At ${fmt0(turndown * 100)}% turndown, idle duct velocity (${fmt2(idleDuctVel)} m/s) drops below NFPA 96 minimum 2.54 m/s! Raise VFD minimum speed floor or reduce duct size.")
        }
        reqs.add("MUA AHU / supply fan VFD must track exhaust VFD synchronously (maintaining ${fmt0(input.makeUpAirRatio * 100)}% supply balance across entire modulation range).")
        reqs.add("Fire Suppression Override: ANSUL/wet-chemical trip or duct high-temp alarm (> 120°C) must bypass DCV, force exhaust to 100%, shut off MUA & appliances.")

        return DcvCalculationResult(
            enabled = input.dcvEnabled,
            technology = input.dcvTechnology,
            designFlowM3h = primary.flowM3PerHour,
            designFlowCfm = primary.flowCfm,
            idleFlowM3h = idleFlowM3h,
            idleFlowCfm = idleFlowCfm,
            idleFaceVelocityMs = idleFaceVel,
            idleDuctVelocityMs = idleDuctVel,
            idleMeetsNfpaMinDuct = idleMeetsNfpa,
            turndownPercent = (turndown * 100).roundToInt(),
            estimatedFanEnergySavingsPercent = savingsPct,
            controlRequirements = reqs
        )
    }

    private fun buildContractorScopes(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult,
        dcv: DcvCalculationResult
    ): List<ContractorScopeItem> {
        val ductSpec = when (input.ductShape) {
            DuctShape.RECTANGULAR -> "${fmt0(input.ductWidthMm)} × ${fmt0(input.ductHeightMm)} mm Rectangular"
            DuctShape.CIRCULAR -> "Ø ${fmt0(input.ductDiameterMm)} mm Circular"
        }
        val dcvStatusText = if (dcv.enabled) {
            "DCV Active (${dcv.technology.shortLabel}, ${dcv.turndownPercent}% idle floor)"
        } else {
            "Constant Volume (No DCV modulation)"
        }

        return listOf(
            ContractorScopeItem(
                tradeTitle = "General Contractor (GC)",
                tradeCode = "GC",
                summary = "Structural framing, fire-rated shafts, builders' work penetrations & architectural coordination for ${input.hoodPositionNumber}.",
                responsibilities = listOf(
                    "Provide structural roof/slab steel supports rated for canopy dead load (${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m), fan plinths, and seismic/vibration isolators.",
                    "Construct fire-rated exhaust duct shafts (2-hour fire rating per NFPA 96 / local Civil Defence) and seal all structural slab penetrations with approved firestop.",
                    "Install minimum 600 × 600 mm fire-rated ceiling access panels at every grease duct cleanout door, fire damper, and DCV sensor junction box.",
                    if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) {
                        "Deliver acoustic ceiling baffles, sealed pass-through soffits, and architectural screening so Open Kitchen noise stays ≤ NC 40–45."
                    } else {
                        "Provide door undercuts / acoustic transfer grilles sized for ${fmt0(supply.transferAirM3h)} m³/h (${fmt0(supply.transferAirCfm)} CFM) BOH negative pressure balance."
                    },
                    "Coordinate multi-trade BIM/shop-drawing sign-off with Mechanical & Kitchen Equipment Contractors prior to ceiling closure."
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Mechanical Contractor (MEP / HVAC)",
                tradeCode = "MC",
                summary = "Exhaust & Make-Up Air ductwork, fans, VFDs, balancing, and commissioning ($dcvStatusText).",
                responsibilities = listOf(
                    "Fabricate & install liquid-tight continuous-welded grease exhaust duct ($ductSpec, min 1.6 mm carbon steel or 1.2 mm SS 304) sloped ≥ 2% back toward hood/grease trap with gasketed bolted cleanouts per DW172 & NFPA 96.",
                    "Supply & install UL 762 / DW172 centrifugal up-blast exhaust fan rated for ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowCfm)} CFM) at calculated system static pressure, complete with grease drain & VFD-compatible motor.",
                    "Supply & install Make-Up Air (MUA) AHU delivering ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM) at ${supply.designTempC} via ${supply.deliveryMethod.shortLabel} (diffuser terminal velocity ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s).",
                    if (dcv.enabled) {
                        "Furnish VFD drives for both Extract & MUA fans, duct RTD/static-pressure sensors, motorized balancing dampers, and program BMS interlock for ${dcv.turndownPercent}%–100% modulation."
                    } else {
                        "Provide motorized tight-shutoff dampers and manual volume balancing dampers at canopy collar and main supply branch."
                    },
                    "Perform NEBB/BSRIA Testing, Adjusting & Balancing (TAB) verifying ${fmt2(primary.faceVelocityMs)} m/s face velocity, ${fmt2(primary.ductVelocityMs)} m/s duct velocity, ${supply.targetNegativePressurePa}, and DCV turndown sequence."
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Kitchen Equipment Contractor (KEC)",
                tradeCode = "KEC",
                summary = "Canopy / Ventilated Ceiling / Condensate Hood supply, UL 1046 & NSF 2 compliance, and fire suppression coordination.",
                responsibilities = listOf(
                    "Supply & install ${input.hoodType.label} (${input.hoodPositionNumber} / ${input.hoodTag}, ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m, SS 304 Grade 1.2 mm hairline finish) at ${if (input.hoodType == HoodType.VENTILATED_CEILING) "${fmt2(input.ventilatedCeilingHeightM)}m ceiling height (H=${fmt2(input.clearanceHeightM)}m)" else "${fmt2(input.clearanceHeightM)}m clearance"} per NSF/ANSI 2 & UL 710.",
                    "Ensure minimum ${fmt0(input.overhangM * 1000)} mm capture overhang beyond all ${fmt1(input.effectiveConnectedKw)} kW appliances on open sides per ${primary.standard.shortName} & DW172.",
                    when (input.hoodType) {
                        HoodType.CONDENSATE_HOOD -> "Equip Type II Dishwasher Condensate Hood with 4-sided internal sloped condensate drip gutter, 15–25 mm drain tailpiece for indirect floor waste, and vapour-tight LED luminaire (IMC §507.3)."
                        HoodType.VENTILATED_CEILING -> "Provide factory-sealed modular stainless steel extract & laminar supply cassettes (${input.treatmentOption.label}), perimeter condensate/grease channels, and ceiling suspension grid per DW172 & VDI 2052."
                        else -> "Equip Type I canopy (${input.treatmentOption.label}) with UL 1046 / DW172 45° stainless steel baffle grease filters, removable grease cups, vapour-proof LED luminaires, and factory-welded exhaust spigot(s)."
                    },
                    if (supply.supplyThroughHood) {
                        "Incorporate factory-insulated perforated laminar hood make-up air plenum sized for ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM) at ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s face velocity with supply spigot."
                    } else {
                        "Coordinate hood capture edge clearance (≥ 1.5 m clear of room ceiling supply diffusers)."
                    },
                    if (dcv.enabled) {
                        "Provide factory pre-wired chase with ${dcv.technology.shortLabel} sensor brackets/housings, appliance heat-zone zoning, and terminal junction box for Mechanical/Controls hookup."
                    } else {
                        "Provide standard exhaust collar transition and factory canopy lighting switch."
                    },
                    if (input.hoodType == HoodType.CONDENSATE_HOOD) {
                        "Coordinate Type II steam/condensate exemption verification with AHJ (zero grease-laden vapours under dishwasher hood; no UL 300 suppression required unless grease cooking units are added)."
                    } else {
                        "Supply & commission UL 300 wet-chemical hood fire suppression system (nozzles over each appliance/plenum, manual pull station along egress path, and gas solenoid + electrical shunt-trip microswitches)."
                    }
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Controls, BMS & Fire Alarm Integration",
                tradeCode = "BMS / FAS",
                summary = "DCV logic controller, gas/electric safety interlock, and fire suppression fail-safe override.",
                responsibilities = listOf(
                    "Wire gas solenoid valve and electric cooking line shunt-trip breaker through exhaust fan airflow differential pressure switch (proving airflow before cooking fuel energizes per IMC §507.2 / NFPA 96).",
                    if (dcv.enabled) {
                        "Integrate DCV controller (BACnet/Modbus) to modulate Extract & MUA VFDs proportionally from ${fmt0(dcv.idleFlowM3h)} m³/h idle to ${fmt0(dcv.designFlowM3h)} m³/h peak while locking minimum duct velocity ≥ 2.54 m/s."
                    } else {
                        "Provide On/Off status & fault monitoring points for Extract and MUA fans to building BMS."
                    },
                    "Configure Fire Alarm / Suppression Trip Matrix: upon UL 300 hood suppression activation, immediately trip gas/electric cooking utilities, force Type I exhaust fan to 100% bypass speed, and shut down MUA fan."
                )
            )
        )
    }

    private fun buildGeneralRegulatoryNotes(
        input: HoodCalculationInput,
        rec: HoodRecommendation
    ): List<String> = listOf(
        "Governing Codes & Standards Hierarchy: Design, fabrication, installation, and commissioning shall comply with BESA DW172 (2018), ASHRAE Handbook HVAC Applications (Ch. 34) & ASHRAE Std 154, ASTM F1704 / F2474, NFPA 96, International Mechanical Code (IMC Ch. 5 §506–§509), UL 710 / 710B / 1046 / 300 / 762, NSF/ANSI 2, VDI 2052 / DIN EN 16282, Singapore SS 53 / SS 553 / SCDF, and local AHJ / Civil Defence rules—where codes conflict, the strictest requirement governs.",
        "Type I vs Type II Segregation (IMC §507 & NFPA 96): All grease-producing appliances must sit under UL 710 Type I canopies with welded steel ducts; Type II Dishwasher Condensate Hoods are strictly restricted to non-grease steam/heat/vapour loads and must never share ductwork with Type I grease risers.",
        "Ventilated Ceiling Compliance (DW172 & VDI 2052): Where a Ventilated Ceiling (${HoodType.VENTILATED_CEILING.shortLabel}) is installed, ceiling void airtightness, modular cassette sealing, perimeter soffit containment, and service access must be tested prior to commissioning.",
        "Make-Up Air & Pressure Balance (ASHRAE & DW172): Mechanical supply (${fmt0(input.makeUpAirRatio * 100)}% of extract) must enter at low terminal velocity (≤ ${fmt2(input.kitchenLayout.maxDiffuserVelocityMs)} m/s) clear of hood capture zones so thermal plumes are not blown out; maintain negative pressure (${input.kitchenLayout.targetNegativePressurePa}).",
        "Safety Interlock & Overhang Verification: Minimum ${rec.recommendedOverhangMm} mm DW172 overhang on all open canopy sides is mandatory, and cooking fuel/power must automatically shut off upon extract fan failure or UL 300 suppression activation."
    )

    private fun buildContractorDosAndDonts(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult,
        dcv: DcvCalculationResult
    ): List<ContractorDosAndDonts> = listOf(
        ContractorDosAndDonts(
            tradeTitle = "General Contractor (GC)",
            tradeCode = "GC",
            governingStandards = "NFPA 96 §4/§7 • IMC §506.3 • DW172 • Local Civil Defence / AHJ",
            dos = listOf(
                "DO maintain minimum 450 mm (18 in) clearance from Type I grease ducts to combustible materials, or enclose in a 2-hour fire-rated shaft / UL 1978 & UL 2221 zero-clearance wrap.",
                "DO provide 600 × 600 mm (min) fire-rated access hatches at every duct cleanout door, elbow, fire damper, and DCV junction box.",
                "DO seal all wall/slab penetrations around grease & condensate shafts using listed through-penetration firestop systems (ASTM E814 / UL 1479).",
                "DO install slip-resistant coved flooring and properly sloped floor gullies beneath dishwasher condensate zones and grease trap rooms."
            ),
            donts = listOf(
                "DON'T enclose any Type I grease duct inside drywall/gypsum ceilings before Mechanical & Civil Defence pressure/weld/light-test sign-off.",
                "DON'T install combustible framing, wooden blocking, or non-rated acoustic tiles inside a kitchen canopy or ventilated ceiling plenum void.",
                "DON'T omit transfer air undercuts/acoustic grilles required to balance ${fmt0(supply.transferAirM3h)} m³/h inward negative pressure."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Mechanical / HVAC Contractor (MC)",
            tradeCode = "MC",
            governingStandards = "DW172 • ASHRAE Std 154 • ASTM F1704 • NFPA 96 §7–§8 • IMC §506 • UL 762",
            dos = listOf(
                "DO fabricate Type I exhaust ducts from ≥ 1.37 mm (16 ga) carbon steel or ≥ 1.09 mm (18 ga) stainless steel with continuous liquid-tight external welds, tested by water or light test.",
                "DO slope horizontal Type I grease ducts ≥ 2% (and ≥ 8% for runs > 23 m per IMC §506.3.7) back toward the hood or listed grease reservoir, and slope Type II dishwasher condensate ducts toward drainable traps.",
                "DO provide gasketed grease-tight bolted cleanout access doors at every change of direction and at ≤ 3.6 m (12 ft) intervals (DW172 / NFPA 96 §7.4).",
                "DO terminate up-blast UL 762 roof exhaust fans ≥ 1,000 mm (40 in) above roof surface and ≥ 3.0 m (10 ft) from property lines, air intakes, and operable windows (IMC §506.3.13 / NFPA 96 §7.8).",
                "DO perform full NEBB/BSRIA TAB & ASTM F1704 smoke capture/containment test verifying ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowCfm)} CFM), ${fmt2(primary.ductVelocityMs)} m/s, and DCV turndown."
            ),
            donts = listOf(
                "DON'T use sheet-metal screws, pop rivets, lock-seams, or silicone sealant in Type I grease duct joints, collars, or fan transitions.",
                "DON'T install fire or smoke dampers inside Type I kitchen grease exhaust ducts (prohibited by NFPA 96 §7.3 & IMC §506.3.9 except listed grease-rated dampers).",
                "DON'T connect Type II dishwasher condensate exhaust ducts into Type I grease exhaust manifolds or toilet/general exhaust systems.",
                "DON'T blow high-velocity make-up air directly at the canopy rim or across cooking burners; keep diffuser terminal velocity ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Kitchen Equipment & Hood Specialist (KEC)",
            tradeCode = "KEC",
            governingStandards = "UL 710 • UL 1046 • UL 300 • NSF/ANSI 2 • DW172 • ASTM F2474",
            dos = listOf(
                "DO supply UL 710 & NSF/ANSI 2 listed stainless steel canopies (SS 304 ≥ 1.2 mm / 18 ga) with liquid-tight welded internal seams and sanitary coved joints.",
                "DO install UL 1046 listed stainless baffle grease filters at 45°–60° inclination with full-length grease drip channels and removable cups.",
                "DO provide minimum ${fmt0(input.overhangM * 1000)} mm DW172 overhang beyond all cooking/dishwashing edges and position heavy chargrills/fryers away from canopy ends.",
                "DO equip Type II dishwasher condensate hoods with continuous sloped perimeter gutters, 15–25 mm drain outlets, and condensation-resistant gaskets (IMC §507.3).",
                "DO furnish & commission a UL 300 wet-chemical fire suppression system with appliance-specific nozzles, accessible manual pull station, and hood plenum protection."
            ),
            donts = listOf(
                "DON'T install mesh, aluminum, or fiberglass filters in any Type I grease hood (strictly prohibited by NFPA 96 §6.2.2 & IMC §507.11).",
                "DON'T modify, swap, or relocate cooking appliances under a commissioned hood without verifying UL 300 nozzle aim and DW172 overhang.",
                "DON'T place solid-fuel or high-grease charbroilers beneath a Type II Condensate Hood or Backshelf Hood.",
                "DON'T leave unsealed gaps between adjacent ventilated ceiling cassettes or between wall canopies and tiled backsplash walls."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Controls, BMS & Fire Alarm (BMS / FAS)",
            tradeCode = "BMS / FAS",
            governingStandards = "NFPA 96 §10 • UL 300 • IMC §507.2 • ASHRAE Std 154 • DW172",
            dos = listOf(
                "DO interlock cooking fuel gas solenoids and electric appliance shunt-trip contactors so energy cuts off automatically whenever extract airflow fails.",
                "DO clamp DCV extract fan VFD minimum frequency so duct velocity never drops below 2.54 m/s / 500 fpm (NFPA 96 §8.2.2) — current setting: ${if (dcv.enabled) "${fmt2(dcv.idleDuctVelocityMs)} m/s" else "Constant 100%"}.",
                "DO program Fire Suppression Trip Sequence: UL 300 activation immediately shuts off gas & electric cooking loads, forces Type I extract fan to 100% speed, and shuts down MUA fan."
            ),
            donts = listOf(
                "DON'T allow DCV sensors or BMS schedules to turn OFF or drop extract below minimum safety velocity while any appliance under the hood remains hot or energized.",
                "DON'T wire hood suppression microswitches solely through software; hardwire fail-safe interlocks directly to gas valve and shunt-trip breakers.",
                "DON'T omit differential pressure / airflow proving switches in favour of motor contactor aux contacts (belt failure must trip cooking fuel)."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Plumbing, Gas & Electrical Subcontractors (MEP-Other)",
            tradeCode = "MEP-OTHER",
            governingStandards = "IMC / IPC • NFPA 54 / IFGC • NFPA 70 (NEC) • NSF/ANSI 2",
            dos = listOf(
                "DO pipe dishwasher condensate hood drains, grease trap drains, and floor troughs via indirect air-gap connections to grease-intercepted sanitary waste (IPC §802).",
                "DO provide an accessible, clearly labelled manual gas shutoff valve and interlock solenoid upstream of the cooking line manifold per NFPA 54 / IFGC.",
                "DO use vapour-tight, heat-resistant IP65 LED hood luminaires and stainless rigid/flexible conduit fittings rated for high-ambient grease zones (NEC Art. 410)."
            ),
            donts = listOf(
                "DON'T hard-pipe dishwasher condensate hood drains directly into sanitary soil lines without an approved air gap (risk of sewer gas backup into food zone).",
                "DON'T route exposed PVC drainage, non-metallic conduit, or unprotected electrical junction boxes inside Type I exhaust plenums or across hot flue paths.",
                "DON'T install flexible appliance gas hoses without restraining tethers and quick-disconnect shutoffs complying with ANSI Z21.69 / NFPA 96."
            )
        )
    )

    private data class MethodComputation(
        val flowM3PerHour: Double,
        val governingBasis: String,
        val breakdown: List<String>
    )

    private fun computeDw172(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        sensibleConvectiveKw: Double,
        hydraulicDiameterM: Double
    ): MethodComputation {
        val plumeTerm = (input.clearanceHeightM + 1.7 * hydraulicDiameterM).pow(5.0 / 3.0)
        val thermalFlowM3h = 180.0 *
            sensibleConvectiveKw.pow(1.0 / 3.0) *
            plumeTerm *
            input.hoodType.dw172Factor *
            input.fuelType.dw172ConvectiveBoost

        val faceFlowM3h = input.duty.dw172MinFaceVelocityMs *
            input.hoodType.dw172Factor *
            canopyFaceAreaM2 *
            3600.0

        val governingFlow = max(thermalFlowM3h, faceFlowM3h)
        val governingBasis = if (thermalFlowM3h >= faceFlowM3h) {
            "Thermal Convection Plume Governs"
        } else {
            "Minimum Canopy Face Velocity Governs"
        }

        val breakdown = listOf(
            "Convective Load Q_c = ${fmt2(sensibleConvectiveKw)} kW (φ = ${fmt2(input.simultaneityFactor)})",
            "Hydraulic Diameter d_h = ${fmt2(hydraulicDiameterM)} m | Clearance H = ${fmt2(input.clearanceHeightM)} m",
            "Thermal Plume Extract = ${fmt0(thermalFlowM3h)} m³/h (180 · Q_c^(1/3) · (H + 1.7·d_h)^(5/3) · ${fmt2(input.hoodType.dw172Factor)} · ${fmt2(input.fuelType.dw172ConvectiveBoost)})",
            "Face Velocity Floor (${fmt2(input.duty.dw172MinFaceVelocityMs)} m/s × ${fmt2(input.hoodType.dw172Factor)}) = ${fmt0(faceFlowM3h)} m³/h",
            "Design Extract = max(${fmt0(thermalFlowM3h)}, ${fmt0(faceFlowM3h)}) = ${fmt0(governingFlow)} m³/h"
        )
        return MethodComputation(governingFlow, governingBasis, breakdown)
    }

    private fun computeAstm(input: HoodCalculationInput): MethodComputation {
        val lengthFt = input.hoodLengthM * 3.28084
        val baseCfmPerFt = astmLinearCfmPerFt(input.hoodType, input.duty)
        val heightCorrection = if (input.clearanceHeightM > 1.22) {
            1.0 + 0.20 * ((input.clearanceHeightM - 1.22) / 0.30)
        } else {
            1.0
        }
        val fuelCorrection = if (input.fuelType == FuelType.SOLID_FUEL && input.duty != CookingDuty.EXTRA_HEAVY) {
            1.15
        } else {
            1.0
        }

        val totalCfm = lengthFt * baseCfmPerFt * heightCorrection * fuelCorrection
        val totalM3h = totalCfm * CFM_TO_M3H

        val basis = if (heightCorrection > 1.0) {
            "ASTM Linear Duty + Elevated Height Correction"
        } else {
            "ASTM F1704 / ASHRAE Linear Capture Rate"
        }

        val breakdown = listOf(
            "Hood Length L = ${fmt2(input.hoodLengthM)} m (${fmt2(lengthFt)} ft)",
            "Base Linear Rate (${input.hoodType.shortLabel}, ${input.duty.shortLabel}) = ${fmt0(baseCfmPerFt)} CFM/ft",
            "Height Factor (H = ${fmt2(input.clearanceHeightM)} m vs 1.22 m ref) = ${fmt2(heightCorrection)}×",
            "Exhaust Rate = ${fmt2(lengthFt)} × ${fmt0(baseCfmPerFt)} × ${fmt2(heightCorrection)} × ${fmt2(fuelCorrection)} = ${fmt0(totalCfm)} CFM (${fmt0(totalM3h)} m³/h)"
        )
        return MethodComputation(totalM3h, basis, breakdown)
    }

    private fun computeVdi2052(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        sensibleConvectiveKw: Double,
        hydraulicDiameterM: Double
    ): MethodComputation {
        val plumeTerm = (input.clearanceHeightM + 1.7 * hydraulicDiameterM).pow(5.0 / 3.0)
        val vdiThermalM3h = 180.0 *
            sensibleConvectiveKw.pow(1.0 / 3.0) *
            plumeTerm *
            input.hoodType.vdiPositionFactor *
            input.fuelType.vdiFuelFactor

        val minFaceM3h = input.duty.vdiMinFaceVelocityMs *
            input.hoodType.vdiPositionFactor *
            canopyFaceAreaM2 *
            3600.0

        val designM3h = max(vdiThermalM3h, minFaceM3h)
        val basis = if (vdiThermalM3h >= minFaceM3h) {
            "VDI 2052 Thermal Plume Balance Governs"
        } else {
            "VDI Minimum Canopy Face Velocity Governs"
        }

        val breakdown = listOf(
            "Sensible Heat Q_s = ${fmt2(input.effectiveConnectedKw)} kW × ${fmt2(input.duty.defaultConvectiveShare)} × φ(${fmt2(input.simultaneityFactor)}) = ${fmt2(sensibleConvectiveKw)} kW",
            "Hydraulic Diameter d_h = ${fmt2(hydraulicDiameterM)} m | Plume Distance z = ${fmt2(input.clearanceHeightM)} m",
            "Hood Position Factor a = ${fmt2(input.hoodType.vdiPositionFactor)} | Fuel Factor = ${fmt2(input.fuelType.vdiFuelFactor)}",
            "VDI Plume Flow = 180 · Q_s^(1/3) · (z + 1.7·d_h)^(5/3) · a · f = ${fmt0(vdiThermalM3h)} m³/h",
            "Min Face Velocity Check (${fmt2(input.duty.vdiMinFaceVelocityMs)} m/s) = ${fmt0(minFaceM3h)} m³/h → Design = ${fmt0(designM3h)} m³/h"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun computeSs53(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        openCurtainAreaM2: Double
    ): MethodComputation {
        val faceFlowM3h = input.duty.ss53FaceVelocityMs *
            canopyFaceAreaM2 *
            input.hoodType.ss53Factor *
            3600.0

        val minCurtainVelocity = 0.25
        val perimeterCheckM3h = minCurtainVelocity * openCurtainAreaM2 * 3600.0

        val designM3h = max(faceFlowM3h, perimeterCheckM3h)
        val basis = if (faceFlowM3h >= perimeterCheckM3h) {
            "SS 53 / SS 553 Canopy Face Velocity Governs"
        } else {
            "SS 53 / SCDF Min Perimeter Capture (0.25 m/s) Governs"
        }

        val breakdown = listOf(
            "Canopy Face Area A = ${fmt2(input.hoodLengthM)} × ${fmt2(input.hoodDepthM)} = ${fmt2(canopyFaceAreaM2)} m²",
            "Target Face Velocity (${input.duty.shortLabel}) = ${fmt2(input.duty.ss53FaceVelocityMs)} m/s | Hood Factor = ${fmt2(input.hoodType.ss53Factor)}×",
            "Face Area Flow = ${fmt2(input.duty.ss53FaceVelocityMs)} × ${fmt2(canopyFaceAreaM2)} × ${fmt2(input.hoodType.ss53Factor)} × 3600 = ${fmt0(faceFlowM3h)} m³/h",
            "Open Curtain Check (0.25 m/s × ${fmt2(openCurtainAreaM2)} m² × 3600) = ${fmt0(perimeterCheckM3h)} m³/h",
            "Design Extract = ${fmt0(designM3h)} m³/h"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun computeNfpa96(
        input: HoodCalculationInput,
        openCurtainAreaM2: Double
    ): MethodComputation {
        val curtainCaptureM3h = input.duty.nfpaCurtainVelocityMs * openCurtainAreaM2 * 3600.0
        val lengthFt = input.hoodLengthM * 3.28084
        val linearCfm = lengthFt * astmLinearCfmPerFt(input.hoodType, input.duty)
        val linearM3h = linearCfm * CFM_TO_M3H

        val designM3h = max(curtainCaptureM3h, linearM3h)
        val basis = if (curtainCaptureM3h >= linearM3h) {
            "Open-Curtain Capture Velocity Governs"
        } else {
            "UL/IMC Listed Linear Hood Rate Governs"
        }

        val breakdown = listOf(
            "Open Curtain Area A_open = P_open × ${fmt2(input.clearanceHeightM)} m = ${fmt2(openCurtainAreaM2)} m²",
            "Curtain Capture Flow (${fmt2(input.duty.nfpaCurtainVelocityMs)} m/s) = ${fmt0(curtainCaptureM3h)} m³/h",
            "UL/IMC Linear Rate (${fmt2(lengthFt)} ft × ${fmt0(astmLinearCfmPerFt(input.hoodType, input.duty))} CFM/ft) = ${fmt0(linearM3h)} m³/h",
            "Design Extract = max(${fmt0(curtainCaptureM3h)}, ${fmt0(linearM3h)}) = ${fmt0(designM3h)} m³/h",
            "NFPA 96 §8.2.2 Duct Min Velocity = 2.54 m/s (500 fpm) | Grease Self-Scouring ≥ 7.62 m/s (1500 fpm)"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun astmLinearCfmPerFt(hoodType: HoodType, duty: CookingDuty): Double = when (hoodType) {
        HoodType.WALL_CANOPY -> when (duty) {
            CookingDuty.LIGHT -> 200.0
            CookingDuty.MEDIUM -> 300.0
            CookingDuty.HEAVY -> 400.0
            CookingDuty.EXTRA_HEAVY -> 550.0
        }
        HoodType.ISLAND_SINGLE -> when (duty) {
            CookingDuty.LIGHT -> 300.0
            CookingDuty.MEDIUM -> 400.0
            CookingDuty.HEAVY -> 550.0
            CookingDuty.EXTRA_HEAVY -> 700.0
        }
        HoodType.DOUBLE_ISLAND -> when (duty) {
            CookingDuty.LIGHT -> 350.0
            CookingDuty.MEDIUM -> 450.0
            CookingDuty.HEAVY -> 600.0
            CookingDuty.EXTRA_HEAVY -> 750.0
        }
        HoodType.BACKSHELF -> when (duty) {
            CookingDuty.LIGHT -> 150.0
            CookingDuty.MEDIUM -> 250.0
            CookingDuty.HEAVY -> 350.0
            CookingDuty.EXTRA_HEAVY -> 450.0
        }
        HoodType.CONDENSATE_HOOD -> when (duty) {
            CookingDuty.LIGHT -> 150.0
            CookingDuty.MEDIUM -> 225.0
            CookingDuty.HEAVY -> 325.0
            CookingDuty.EXTRA_HEAVY -> 450.0
        }
        HoodType.VENTILATED_CEILING -> when (duty) {
            CookingDuty.LIGHT -> 275.0
            CookingDuty.MEDIUM -> 400.0
            CookingDuty.HEAVY -> 550.0
            CookingDuty.EXTRA_HEAVY -> 725.0
        }
    }

    private fun evaluateDuctVelocity(ductVelocityMs: Double): DuctVelocityStatus {
        return when {
            ductVelocityMs < NFPA_MIN_DUCT_VELOCITY_MS -> DuctVelocityStatus.FAIL_NFPA_MIN
            ductVelocityMs < 6.0 -> DuctVelocityStatus.LOW_GREASE_TRANSPORT
            ductVelocityMs <= 10.5 -> DuctVelocityStatus.OPTIMAL
            else -> DuctVelocityStatus.HIGH_VELOCITY
        }
    }

    private fun buildComplianceNotes(
        input: HoodCalculationInput,
        faceVelocityMs: Double,
        captureVelocityMs: Double,
        ductVelocityMs: Double,
        ductStatus: DuctVelocityStatus
    ): List<String> {
        val notes = mutableListOf<String>()
        if (input.overhangM < 0.15 && input.hoodType != HoodType.BACKSHELF) {
            notes.add("Canopy overhang (${fmt2(input.overhangM)} m) is below typical 0.15 m (150 mm) minimum for thermal plume capture.")
        }
        if (input.hoodType == HoodType.VENTILATED_CEILING) {
            notes.add("Ventilated Ceiling active (${fmt2(input.clearanceHeightM)} m clearance): verify modular cassette airtightness, UV-C/baffle cartridge access, and laminar MUA separation per DW172 & VDI 2052.")
        } else if (input.hoodType == HoodType.CONDENSATE_HOOD) {
            notes.add("Type II Dishwasher Condensate Hood (IMC §507.3): provide sloped perimeter gutter + 15–25 mm indirect floor drain and watertight non-grease ductwork.")
        } else if (input.clearanceHeightM > 1.25 && input.hoodType != HoodType.BACKSHELF) {
            notes.add("Mounting clearance (${fmt2(input.clearanceHeightM)} m) exceeds 1.25 m; lowering canopy rim reduces required airflow.")
        }
        if (captureVelocityMs < 0.22) {
            notes.add("Open-perimeter capture velocity (${fmt2(captureVelocityMs)} m/s) is low; verify cross-drafts near hood.")
        } else {
            notes.add("Perimeter capture velocity of ${fmt2(captureVelocityMs)} m/s and face velocity of ${fmt2(faceVelocityMs)} m/s achieved.")
        }
        when (ductStatus) {
            DuctVelocityStatus.FAIL_NFPA_MIN -> if (input.hoodType == HoodType.CONDENSATE_HOOD) {
                notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) is low; for Type II condensate ducts target 3.5–7.5 m/s with ≥ 2% drainage slope.")
            } else {
                notes.add("CRITICAL: Duct velocity (${fmt2(ductVelocityMs)} m/s) is below NFPA 96 §8.2.2 minimum of 2.54 m/s (500 fpm).")
            }
            DuctVelocityStatus.LOW_GREASE_TRANSPORT -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) exceeds 2.54 m/s min, but 6.0–10.5 m/s is recommended for grease transport.")
            DuctVelocityStatus.OPTIMAL -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) is within optimal transport range (6.0–10.5 m/s).")
            DuctVelocityStatus.HIGH_VELOCITY -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) exceeds 10.5 m/s; consider larger duct cross-section to curb noise.")
        }
        notes.add("${input.kitchenLayout.label}: supply ${fmt0(input.makeUpAirRatio * 100)}% mechanical make-up air (${input.kitchenLayout.targetNegativePressurePa}).")
        return notes
    }

    private fun computeSpigotSizing(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult
    ): SpigotSizingResult {
        val hoodLenMm = input.hoodLengthM * 1000.0
        val hoodDepMm = input.hoodDepthM * 1000.0

        // Cross-check max collar depth available on canopy crown / plenum
        val maxExhPlenumDepthMm = when (input.hoodType) {
            HoodType.BACKSHELF -> 300.0
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND -> (hoodDepMm * 0.45).coerceIn(250.0, 650.0)
            HoodType.VENTILATED_CEILING -> (hoodDepMm * 0.48).coerceIn(250.0, 600.0)
            else -> (hoodDepMm * 0.45).coerceIn(250.0, 550.0)
        }

        val optimumExhVelMs = if (input.hoodType == HoodType.CONDENSATE_HOOD) 5.5 else 7.0
        val maxMainExhVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 8.5 else 10.5

        var exhCount = ceil(input.hoodLengthM / 3.0).toInt().coerceIn(1, 6)
        // If single spigot required area exceeds max plenum depth fit, split into additional spigots
        while (exhCount < 4) {
            val flowPerSpigotM3s = primary.flowM3PerSec / exhCount
            val reqDiameterMm = kotlin.math.sqrt((4.0 * (flowPerSpigotM3s / optimumExhVelMs)) / PI) * 1000.0
            if (reqDiameterMm <= maxExhPlenumDepthMm * 1.05) break
            exhCount++
        }

        val exhFlowPerSpigotM3h = primary.flowM3PerHour / exhCount
        val exhFlowPerSpigotM3s = primary.flowM3PerSec / exhCount
        val (exhCircMm, exhCircVelMs) = pickCircularSpigot(
            flowM3s = exhFlowPerSpigotM3s,
            targetVelMs = optimumExhVelMs,
            maxAllowedDiameterMm = maxExhPlenumDepthMm
        )
        val maxExhSlotLenMm = ((hoodLenMm / exhCount) - 200.0).coerceAtLeast(300.0)
        val (exhRectW, exhRectH, exhRectVelMs) = pickRectangularSpigot(
            flowM3s = exhFlowPerSpigotM3s,
            targetVelMs = optimumExhVelMs,
            maxHeightMm = maxExhPlenumDepthMm,
            maxWidthMm = maxExhSlotLenMm
        )

        val exhFitOk = (exhCircMm <= maxExhPlenumDepthMm + 50.0) &&
            (exhRectH <= maxExhPlenumDepthMm + 50.0) &&
            (exhRectW * exhCount <= hoodLenMm - 100.0)
        val mainExceedsMax = primary.ductVelocityMs > maxMainExhVelMs
        val exhNote = buildString {
            append("Cross-checked against ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m hood (max plenum collar depth ~${fmt0(maxExhPlenumDepthMm)} mm): ")
            append("$exhCount × exhaust spigot(s) @ ${fmt0(exhFlowPerSpigotM3h)} m³/h each. ")
            append("Optimum spigot velocity: ${fmt1(optimumExhVelMs)} m/s; Max main exhaust duct: ${fmt1(maxMainExhVelMs)} m/s")
            if (mainExceedsMax) {
                append(" (ALERT: current main duct ${fmt2(primary.ductVelocityMs)} m/s exceeds max suggestion!).")
            } else {
                append(" (current main duct ${fmt2(primary.ductVelocityMs)} m/s OK).")
            }
        }

        // Supply Spigot Sizing (Hood-Integrated Supply or Room Mechanical Supply)
        val supplySourceLabel = if (supply.supplyThroughHood) {
            "Hood-Integrated Laminar Supply"
        } else {
            "Mechanical Make-Up Air Supply"
        }
        val supplyTargetM3h = if (supply.supplyThroughHood) {
            supply.hoodIntegratedSupplyM3h.coerceAtLeast(100.0)
        } else {
            supply.mechanicalSupplyM3h.coerceAtLeast(100.0)
        }
        val supplyTargetM3s = supplyTargetM3h / 3600.0
        val optimumSupVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 4.5 else 5.0
        val maxMainSupVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 6.5 else 7.5
        val maxSupPlenumDepthMm = if (supply.supplyThroughHood) {
            (hoodDepMm * 0.28).coerceIn(150.0, 350.0)
        } else {
            (hoodDepMm * 0.45).coerceIn(200.0, 550.0)
        }

        var supCount = if (supply.supplyThroughHood) {
            ceil(input.hoodLengthM / 2.5).toInt().coerceIn(1, 6)
        } else {
            ceil(input.hoodLengthM / 3.5).toInt().coerceIn(1, 6)
        }
        while (supCount < 4) {
            val flowPerSpigotM3s = supplyTargetM3s / supCount
            val reqDiaMm = kotlin.math.sqrt((4.0 * (flowPerSpigotM3s / optimumSupVelMs)) / PI) * 1000.0
            if (reqDiaMm <= maxSupPlenumDepthMm * 1.08) break
            supCount++
        }

        val supFlowPerSpigotM3h = supplyTargetM3h / supCount
        val supFlowPerSpigotM3s = supplyTargetM3s / supCount
        val (supCircMm, supCircVelMs) = pickCircularSpigot(
            flowM3s = supFlowPerSpigotM3s,
            targetVelMs = optimumSupVelMs,
            maxAllowedDiameterMm = maxSupPlenumDepthMm
        )
        val maxSupSlotLenMm = ((hoodLenMm / supCount) - 180.0).coerceAtLeast(250.0)
        val (supRectW, supRectH, supRectVelMs) = pickRectangularSpigot(
            flowM3s = supFlowPerSpigotM3s,
            targetVelMs = optimumSupVelMs,
            maxHeightMm = maxSupPlenumDepthMm,
            maxWidthMm = maxSupSlotLenMm
        )
        val supFitOk = (supCircMm <= maxSupPlenumDepthMm + 50.0) && (supRectH <= maxSupPlenumDepthMm + 50.0)
        val supNote = "$supplySourceLabel (${fmt0(supplyTargetM3h)} m³/h across $supCount spigot(s) @ ${fmt0(supFlowPerSpigotM3h)} m³/h ea): optimum spigot velocity ${fmt1(optimumSupVelMs)} m/s; max main supply duct ${fmt1(maxMainSupVelMs)} m/s."

        return SpigotSizingResult(
            exhaustSpigotCount = exhCount,
            exhaustFlowPerSpigotM3h = exhFlowPerSpigotM3h,
            exhaustCircularDiameterMm = exhCircMm,
            exhaustCircularVelocityMs = exhCircVelMs,
            exhaustRectWidthMm = exhRectW,
            exhaustRectHeightMm = exhRectH,
            exhaustRectVelocityMs = exhRectVelMs,
            optimumExhaustSpigotVelocityMs = optimumExhVelMs,
            maxMainExhaustDuctVelocityMs = maxMainExhVelMs,
            mainExhaustDuctExceedsMax = mainExceedsMax,
            exhaustHoodDimensionFitOk = exhFitOk,
            exhaustCrossCheckNote = exhNote,
            supplySpigotCount = supCount,
            supplyDesignFlowForSpigotM3h = supplyTargetM3h,
            supplySpigotSourceLabel = supplySourceLabel,
            supplyCircularDiameterMm = supCircMm,
            supplyCircularVelocityMs = supCircVelMs,
            supplyRectWidthMm = supRectW,
            supplyRectHeightMm = supRectH,
            supplyRectVelocityMs = supRectVelMs,
            optimumSupplySpigotVelocityMs = optimumSupVelMs,
            maxMainSupplyDuctVelocityMs = maxMainSupVelMs,
            supplyHoodDimensionFitOk = supFitOk,
            supplyCrossCheckNote = supNote
        )
    }

    private fun pickCircularSpigot(
        flowM3s: Double,
        targetVelMs: Double,
        maxAllowedDiameterMm: Double
    ): Pair<Int, Double> {
        val candidates = STANDARD_DUCT_DIAMETERS_MM.filter { it <= maxAllowedDiameterMm * 1.15 }
            .ifEmpty { STANDARD_DUCT_DIAMETERS_MM }
        val chosen = candidates.minByOrNull { dia ->
            val area = PI * ((dia / 1000.0) / 2.0).pow(2)
            val vel = flowM3s / area
            kotlin.math.abs(vel - targetVelMs) + if (vel > targetVelMs * 1.35) 5.0 else 0.0
        } ?: 400
        val area = PI * ((chosen / 1000.0) / 2.0).pow(2)
        return chosen to (flowM3s / area)
    }

    private fun pickRectangularSpigot(
        flowM3s: Double,
        targetVelMs: Double,
        maxHeightMm: Double,
        maxWidthMm: Double
    ): Triple<Int, Int, Double> {
        val reqAreaM2 = flowM3s / targetVelMs
        val heightSteps = (150..maxHeightMm.roundToInt().coerceAtLeast(200) step 50).toList()
            .ifEmpty { listOf(200) }
        val maxW = maxWidthMm.roundToInt().coerceAtLeast(250)

        var bestW = 400
        var bestH = 250
        var bestScore = Double.MAX_VALUE

        for (h in heightSteps) {
            val rawW = ((reqAreaM2 / (h / 1000.0)) * 1000.0)
            val roundedW = ((ceil(rawW / 50.0) * 50.0).toInt()).coerceIn(h, maxOf(h, maxW))
            val aspect = roundedW.toDouble() / h.toDouble()
            if (aspect <= 3.0) {
                val vel = flowM3s / ((roundedW / 1000.0) * (h / 1000.0))
                val score = kotlin.math.abs(vel - targetVelMs) + (aspect - 1.5).coerceAtLeast(0.0) * 0.4
                if (score < bestScore) {
                    bestScore = score
                    bestW = roundedW
                    bestH = h
                }
            }
        }
        val actualVel = flowM3s / ((bestW / 1000.0) * (bestH / 1000.0))
        return Triple(bestW, bestH, actualVel)
    }

    private fun computePcuSizing(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        hoodPressureDropPa: Int
    ): PcuSizingResult {
        val pcu = input.pcuInput
        val hoodsConnected = pcu.numberOfHoodsConnected.coerceIn(1, 12)
        val totalFlowM3h = if (pcu.autoTotalFlowFromHoods) {
            primary.flowM3PerHour * hoodsConnected
        } else {
            pcu.manualTotalFlowM3h.coerceIn(500.0, 200000.0)
        }
        val totalFlowCfm = totalFlowM3h / CFM_TO_M3H
        val totalFlowLs = totalFlowM3h * M3H_TO_LS
        val totalFlowM3s = totalFlowM3h / 3600.0

        val stages = mutableListOf<PcuStageDrop>()
        if (pcu.preFilter != PreFilterType.NONE) {
            stages.add(
                PcuStageDrop(
                    stageName = "Pre-Filter (${pcu.preFilter.shortLabel})",
                    specDetail = pcu.preFilter.label,
                    pressureDropPa = pcu.preFilter.pressureDropPa,
                    sectionLengthMm = 300
                )
            )
        }
        if (pcu.bagFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "Bag Filter (F7/F8)",
                    specDetail = "EN 779 F7/F8 multi-pocket synthetic bag filter (500 mm pocket)",
                    pressureDropPa = 180,
                    sectionLengthMm = 600
                )
            )
        }
        if (pcu.uvcFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "UV-C Filter Module",
                    specDetail = "High-output 254 nm / 185 nm UV-C grease photolysis & odour lamp bank",
                    pressureDropPa = 45,
                    sectionLengthMm = 400
                )
            )
        }
        if (pcu.espEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "ESP (Electrostatic Precipitator)",
                    specDetail = "Dual-stage high-voltage ionizer & aluminum collector cells (≥ 95% smoke/mist)",
                    pressureDropPa = 130,
                    sectionLengthMm = 650
                )
            )
        }
        if (pcu.hepaFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "HEPA Filter (H13/H14)",
                    specDetail = "Deep-pleat H13/H14 fine particulate terminal stage (≥ 99.95% @ 0.3 µm)",
                    pressureDropPa = 260,
                    sectionLengthMm = 450
                )
            )
        }
        if (pcu.carbonFilter != CarbonFilterType.NONE) {
            stages.add(
                PcuStageDrop(
                    stageName = "Carbon Filter (${pcu.carbonFilter.shortLabel})",
                    specDetail = pcu.carbonFilter.label,
                    pressureDropPa = pcu.carbonFilter.pressureDropPa,
                    sectionLengthMm = pcu.carbonFilter.sectionLengthMm
                )
            )
        }
        stages.add(
            PcuStageDrop(
                stageName = "Casing & Inlet/Outlet Transitions",
                specDetail = "Double-skin 50 mm rockwool acoustic insulated plenum & transition collars",
                pressureDropPa = 60,
                sectionLengthMm = 300
            )
        )

        val internalDropPa = stages.sumOf { it.pressureDropPa }
        val ductLossPa = pcu.ductworkAndDischargeLossPa.roundToInt().coerceIn(50, 2000)
        val externalStaticPa = if (pcu.autoCalculateExternalStaticPressure) {
            hoodPressureDropPa + ductLossPa
        } else {
            pcu.manualExternalStaticPressurePa.roundToInt().coerceIn(100, 3000)
        }
        val totalStaticPa = externalStaticPa + internalDropPa

        // Module grid based on 610x610 mm standard module at ≤ 2.45 m/s (~3,250 m3/h max per cell)
        val cellCount = ceil(totalFlowM3h / 3200.0).toInt().coerceIn(1, 24)
        val rows = when {
            cellCount <= 2 -> 1
            cellCount <= 6 -> 2
            cellCount <= 12 -> 3
            else -> 4
        }
        val cols = ceil(cellCount.toDouble() / rows.toDouble()).toInt().coerceAtLeast(1)
        val totalModules = cols * rows
        val faceAreaM2 = (cols * 0.61) * (rows * 0.61)
        val faceVelocityMs = totalFlowM3s / faceAreaM2

        val cabinetWidthMm = cols * 610 + 160
        val cabinetHeightMm = rows * 610 + 180
        val fanSectionLenMm = if (pcu.fanEnabled) pcu.fanType.sectionLengthMm else 0
        val cabinetLengthMm = stages.sumOf { it.sectionLengthMm } + fanSectionLenMm

        val fanEff = if (pcu.fanEnabled) pcu.fanType.totalEfficiency else 0.70
        val shaftKw = (totalFlowM3s * totalStaticPa) / (1000.0 * fanEff)
        val stdMotorsKw = listOf(0.55, 0.75, 1.1, 1.5, 2.2, 3.0, 4.0, 5.5, 7.5, 11.0, 15.0, 18.5, 22.0, 30.0, 37.0, 45.0, 55.0, 75.0)
        val motorKw = stdMotorsKw.firstOrNull { it >= shaftKw * 1.15 } ?: 75.0
        val vfdKw = if (pcu.vfdEnabled && pcu.fanEnabled) motorKw else 0.0

        val (pcuSpigotDia, _) = pickCircularSpigot(
            flowM3s = totalFlowM3s,
            targetVelMs = 8.0,
            maxAllowedDiameterMm = min(cabinetWidthMm, cabinetHeightMm) * 0.85
        )

        val notes = mutableListOf<String>()
        notes.add("Hood Static Loss (${input.treatmentOption.label}): $hoodPressureDropPa Pa + External Duct/Louver Loss: $ductLossPa Pa → Fan External Static Pressure (ESP): $externalStaticPa Pa.")
        notes.add("PCU Internal Filter & Module Loss: $internalDropPa Pa → Extraction Fan Total Static Pressure (TSP): $totalStaticPa Pa.")
        if (isSolidFuelActive(input) && !pcu.espEnabled) {
            notes.add("ALERT: Solid fuel / charcoal cooking strongly recommends an ESP + Water Mist upstream arrestor for smoke/particulate abatement.")
        }
        if (pcu.carbonFilter == CarbonFilterType.CYLINDRICAL) {
            notes.add("Cylindrical Carbon Canisters selected: allows 0.15–0.20 s gas contact time & bulk carbon pellet refilling; cabinet length increases by +300 mm over V-Bank.")
        } else if (pcu.carbonFilter == CarbonFilterType.V_BANK_BOX) {
            notes.add("V-Bank Box Carbon Filters selected: lower pressure drop (190 Pa) & compact 600 mm module length; ensure ≥ 85% upstream grease removal (ESP + Bag).")
        }
        if (pcu.vfdEnabled && pcu.fanEnabled) {
            notes.add("VFD (${fmt1(vfdKw)} kW) included: enables DCV airflow modulation, soft-start, and dirty-filter static pressure compensation up to ${totalStaticPa} Pa.")
        } else if (pcu.fanEnabled && !pcu.vfdEnabled) {
            notes.add("WARNING: VFD omitted — dirty-filter balancing relies on manual damper adjustment and cannot integrate with DCV turndown.")
        }
        if (!pcu.autoCalculateExternalStaticPressure && externalStaticPa < hoodPressureDropPa) {
            notes.add("WARNING: Entered External Static Pressure ($externalStaticPa Pa) is below the selected Hood Pressure Drop ($hoodPressureDropPa Pa).")
        }

        return PcuSizingResult(
            numberOfHoodsConnected = hoodsConnected,
            perHoodFlowM3h = primary.flowM3PerHour,
            totalExtractionFlowM3h = totalFlowM3h,
            totalExtractionFlowCfm = totalFlowCfm,
            totalExtractionFlowLs = totalFlowLs,
            hoodPressureDropPa = hoodPressureDropPa,
            ductworkAndDischargeLossPa = ductLossPa,
            externalStaticPressurePa = externalStaticPa,
            pcuInternalStaticPressurePa = internalDropPa,
            totalStaticPressurePa = totalStaticPa,
            stageBreakdown = stages,
            filterCellCount = totalModules,
            gridColumns = cols,
            gridRows = rows,
            pcuFaceVelocityMs = faceVelocityMs,
            cabinetLengthMm = cabinetLengthMm,
            cabinetWidthMm = cabinetWidthMm,
            cabinetHeightMm = cabinetHeightMm,
            estimatedShaftPowerKw = shaftKw,
            recommendedMotorKw = motorKw,
            recommendedVfdKw = vfdKw,
            spigotDiameterMm = pcuSpigotDia,
            pcuComplianceNotes = notes
        )
    }

    fun isSolidFuelActive(input: HoodCalculationInput): Boolean =
        input.fuelType == FuelType.SOLID_FUEL ||
            (input.useApplianceSchedule && input.appliances.any {
                it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY
            })

    fun hasCookingEquipment(input: HoodCalculationInput): Boolean =
        input.useApplianceSchedule && input.appliances.any { !it.isDishwasherEquipment }

    fun allowedTreatmentOptions(input: HoodCalculationInput): List<HoodTreatmentOption> = when {
        input.hoodType == HoodType.CONDENSATE_HOOD -> listOf(HoodTreatmentOption.NO_OPTION)
        isSolidFuelActive(input) -> listOf(HoodTreatmentOption.WATER_MIST)
        else -> HoodTreatmentOption.entries.filterNot { it.requiresSolidFuelOnly }
    }

    private fun sanitizeInput(input: HoodCalculationInput): HoodCalculationInput {
        val ceilingH = input.ventilatedCeilingHeightM.coerceIn(2.10, 4.00)
        val effectiveClearance = if (input.hoodType == HoodType.VENTILATED_CEILING) {
            (ceilingH - 0.90).coerceIn(1.10, 3.10)
        } else {
            input.clearanceHeightM.coerceIn(0.4, 3.10)
        }

        val solidFuel = input.fuelType == FuelType.SOLID_FUEL ||
            (input.useApplianceSchedule && input.appliances.any {
                it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY
            })

        val enforcedTreatment = when {
            input.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
            solidFuel -> HoodTreatmentOption.WATER_MIST
            input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
            else -> input.treatmentOption
        }

        val cleanAppliances = if (input.hoodType == HoodType.CONDENSATE_HOOD) {
            input.appliances.filter { it.isDishwasherEquipment }
        } else {
            input.appliances
        }

        val cleanPcu = input.pcuInput.copy(
            numberOfHoodsConnected = input.pcuInput.numberOfHoodsConnected.coerceIn(1, 12),
            manualTotalFlowM3h = input.pcuInput.manualTotalFlowM3h.coerceIn(500.0, 200000.0),
            ductworkAndDischargeLossPa = input.pcuInput.ductworkAndDischargeLossPa.coerceIn(50.0, 2000.0),
            manualExternalStaticPressurePa = input.pcuInput.manualExternalStaticPressurePa.coerceIn(100.0, 3000.0)
        )

        return input.copy(
            appliances = cleanAppliances,
            treatmentOption = enforcedTreatment,
            ventilatedCeilingHeightM = ceilingH,
            hoodLengthM = input.hoodLengthM.coerceIn(0.6, 20.0),
            hoodDepthM = input.hoodDepthM.coerceIn(0.5, 5.0),
            clearanceHeightM = effectiveClearance,
            overhangM = input.overhangM.coerceIn(0.0, 0.6),
            simultaneityFactor = input.simultaneityFactor.coerceIn(0.3, 1.0),
            ductWidthMm = input.ductWidthMm.coerceIn(100.0, 3000.0),
            ductHeightMm = input.ductHeightMm.coerceIn(100.0, 3000.0),
            ductDiameterMm = input.ductDiameterMm.coerceIn(100.0, 2500.0),
            makeUpAirRatio = input.makeUpAirRatio.coerceIn(0.5, 1.0),
            dcvIdleTurndownRatio = input.dcvIdleTurndownRatio.coerceIn(0.40, 0.80),
            dcvPeakOperatingShare = input.dcvPeakOperatingShare.coerceIn(0.15, 0.90),
            pcuInput = cleanPcu,
            manualTotalKw = input.manualTotalKw.coerceIn(1.0, 1000.0)
        )
    }

    private fun fmt0(v: Double): String = String.format(java.util.Locale.US, "%,.0f", v)
    private fun fmt1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(java.util.Locale.US, "%.3f", v)
}
