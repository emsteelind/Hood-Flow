package com.example

import com.example.domain.APP_CREATOR_NAME
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.Dw172EquipmentCategory
import com.example.domain.FuelType
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.dw172EquipmentCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenHoodCalculatorTest {

    @Test
    fun `creator of beta app is Sham Haris and contractor scopes cover GC MC KEC and BMS`() {
        assertEquals("Sham Haris", APP_CREATOR_NAME)
        assertEquals("Creator of Beta App: Sham Haris", CREATOR_BETA_LABEL)
        val bundle = KitchenHoodCalculator.calculateAll(HoodCalculationInput())
        val codes = bundle.contractorScopes.map { it.tradeCode }
        assertTrue(codes.containsAll(listOf("GC", "MC", "KEC", "BMS / FAS")))
    }

    @Test
    fun `all five standards compute positive m3h cfm and ms metrics`() {
        val input = HoodCalculationInput()
        val bundle = KitchenHoodCalculator.calculateAll(input)

        assertEquals(5, bundle.allStandardResults.size)
        bundle.allStandardResults.forEach { res ->
            assertTrue("${res.standard} m3/h must be > 0", res.flowM3PerHour > 0.0)
            assertTrue("${res.standard} CFM must be > 0", res.flowCfm > 0.0)
            assertTrue("${res.standard} face velocity m/s must be > 0", res.faceVelocityMs > 0.0)
            assertTrue("${res.standard} duct velocity m/s must be > 0", res.ductVelocityMs > 0.0)
            assertEquals(res.flowM3PerHour / 1.6990108, res.flowCfm, 0.5)
        }
    }

    @Test
    fun `astm linear duty matches 300 cfm per ft for medium wall canopy`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.ASTM,
            hoodType = HoodType.WALL_CANOPY,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS,
            hoodLengthM = 3.048,
            hoodDepthM = 1.2,
            clearanceHeightM = 1.15
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.ASTM)
        assertEquals(3000.0, result.flowCfm, 1.0)
        assertEquals(3000.0 * 1.6990108, result.flowM3PerHour, 2.0)
    }

    @Test
    fun `ss53 face velocity matches target face velocity for wall canopy`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.SS_53,
            hoodType = HoodType.WALL_CANOPY,
            duty = CookingDuty.HEAVY,
            hoodLengthM = 3.0,
            hoodDepthM = 1.2,
            clearanceHeightM = 0.90
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.SS_53)
        assertEquals(5832.0, result.flowM3PerHour, 1.0)
        assertEquals(0.45, result.faceVelocityMs, 0.01)
    }

    @Test
    fun `island canopy requires higher flow than wall canopy under vdi 2052`() {
        val base = HoodCalculationInput(
            selectedStandard = CalculationStandard.VDI_2052,
            hoodType = HoodType.WALL_CANOPY,
            useApplianceSchedule = false,
            manualTotalKw = 80.0
        )
        val wall = KitchenHoodCalculator.calculateForStandard(base, CalculationStandard.VDI_2052)
        val island = KitchenHoodCalculator.calculateForStandard(
            base.copy(hoodType = HoodType.ISLAND_SINGLE),
            CalculationStandard.VDI_2052
        )
        assertTrue(island.flowM3PerHour > wall.flowM3PerHour)
    }

    @Test
    fun `nfpa 96 flags duct velocity below 2_54 ms when duct is oversized`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.NFPA_96,
            hoodLengthM = 2.0,
            hoodDepthM = 1.0,
            clearanceHeightM = 0.9,
            duty = CookingDuty.LIGHT,
            ductShape = DuctShape.RECTANGULAR,
            ductWidthMm = 1200.0,
            ductHeightMm = 1000.0
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.NFPA_96)
        assertTrue(result.ductVelocityMs < 2.54)
        assertEquals(DuctVelocityStatus.FAIL_NFPA_MIN, result.ductVelocityStatus)
    }

    @Test
    fun `dw172 equipment suggestion flags backshelf over solid fuel and recommends 300mm overhang`() {
        val solidFuelUnit = dw172EquipmentCatalogue().first { it.category == Dw172EquipmentCategory.SOLID_FUEL }
        val input = HoodCalculationInput(
            hoodType = HoodType.BACKSHELF,
            fuelType = FuelType.SOLID_FUEL,
            duty = CookingDuty.EXTRA_HEAVY,
            appliances = listOf(solidFuelUnit)
        )
        val rec = KitchenHoodCalculator.recommendHoodType(input)
        assertEquals(300, rec.recommendedOverhangMm)
        assertNotNull(rec.warningIfMismatch)
        assertTrue(rec.canopyClassTitle.contains("Solid Fuel"))
    }

    @Test
    fun `steam only equipment recommends type ii condensate canopy`() {
        val steamUnit = KitchenAppliance(
            name = "Commercial Pass-Through Dishwasher",
            powerKw = 18.0,
            duty = CookingDuty.LIGHT,
            category = Dw172EquipmentCategory.STEAM_VAPOUR,
            fuelType = FuelType.ELECTRIC,
            isSteamOrVapourOnly = true
        )
        val rec = KitchenHoodCalculator.recommendHoodType(
            HoodCalculationInput(appliances = listOf(steamUnit), fuelType = FuelType.ELECTRIC, duty = CookingDuty.LIGHT)
        )
        assertTrue(rec.canopyClassTitle.contains("Condensate"))
    }

    @Test
    fun `open kitchen supply air enforces lower terminal velocity than boh and dcv calculates idle savings`() {
        val boh = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(kitchenLayout = KitchenLayoutType.BACK_OF_HOUSE, makeUpAirRatio = 0.85)
        )
        val open = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(kitchenLayout = KitchenLayoutType.OPEN_KITCHEN, makeUpAirRatio = 0.90)
        )

        assertTrue(open.supplyAirResult.maxTerminalDiffuserVelocityMs < boh.supplyAirResult.maxTerminalDiffuserVelocityMs)
        assertTrue(open.supplyAirResult.mechanicalSupplyM3h > boh.supplyAirResult.mechanicalSupplyM3h)
        assertTrue(open.dcvResult.enabled)
        assertTrue(open.dcvResult.idleFlowM3h < open.dcvResult.designFlowM3h)
        assertTrue(open.dcvResult.estimatedFanEnergySavingsPercent > 20)
        assertFalse(dw172EquipmentCatalogue().isEmpty())
    }

    @Test
    fun `hood dimensions auto calculate from equipment dimensions and dw172 overhang`() {
        val fryer = KitchenAppliance(
            name = "Deep Fat Fryer",
            powerKw = 18.0,
            lengthMm = 700.0,
            depthMm = 850.0,
            quantity = 1,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS
        )
        val range = KitchenAppliance(
            name = "6-Burner Range",
            powerKw = 32.0,
            lengthMm = 900.0,
            depthMm = 850.0,
            quantity = 1,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS
        )

        // Wall canopy: length = (700+900) + 2*150 = 1900 mm (1.9 m); depth = 850 + 150 = 1000 mm (1.0 m)
        val wallBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                autoSizeHoodFromEquipment = true,
                appliances = listOf(fryer, range)
            )
        )
        assertEquals(1.90, wallBundle.effectiveInput.hoodLengthM, 0.01)
        assertEquals(1.00, wallBundle.effectiveInput.hoodDepthM, 0.01)
        assertEquals(150, wallBundle.hoodRecommendation.recommendedOverhangMm)

        // Single Island canopy: depth adds 2*150 mm = 1150 mm (1.15 m)
        val islandBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.ISLAND_SINGLE,
                autoSizeHoodFromEquipment = true,
                appliances = listOf(fryer, range)
            )
        )
        assertEquals(1.90, islandBundle.effectiveInput.hoodLengthM, 0.01)
        assertEquals(1.15, islandBundle.effectiveInput.hoodDepthM, 0.01)
    }

    @Test
    fun `creator safety disclaimer and mandatory general report notes are properly populated`() {
        assertTrue(CREATOR_SAFETY_DISCLAIMER.contains("Sham Haris"))
        assertTrue(CREATOR_SAFETY_DISCLAIMER.contains("Authority Having Jurisdiction"))
        assertEquals(3, GENERAL_REPORT_NOTES.size)
        assertEquals(
            "Please use the print functionality of the web browser to print this page.",
            GENERAL_REPORT_NOTES[0]
        )
        assertTrue(
            GENERAL_REPORT_NOTES[1].contains("intended solely for general information and educational purposes")
        )
        assertTrue(
            GENERAL_REPORT_NOTES[2].contains("not intended in any way as engineering advice or service")
        )
    }

    @Test
    fun `dishwasher suggests condensate hood and ventilated ceiling scales all five standards`() {
        val dishwasher = dw172EquipmentCatalogue().first { it.name.contains("Dishwasher") }
        val dishwasherBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.CONDENSATE_HOOD,
                appliances = listOf(dishwasher),
                fuelType = FuelType.ELECTRIC,
                duty = CookingDuty.LIGHT
            )
        )
        assertEquals(HoodType.CONDENSATE_HOOD, dishwasherBundle.hoodRecommendation.suggestedHoodType)
        assertEquals(200, dishwasherBundle.hoodRecommendation.recommendedOverhangMm)
        assertTrue(dishwasherBundle.hoodRecommendation.canopyClassTitle.contains("Condensate"))
        assertEquals(5, dishwasherBundle.allStandardResults.size)

        val ceilingBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                clearanceHeightM = 1.65
            )
        )
        assertEquals(5, ceilingBundle.allStandardResults.size)
        ceilingBundle.allStandardResults.forEach { res ->
            assertTrue("${res.standard} ceiling flow must be > 0", res.flowM3PerHour > 0.0)
        }
    }

    @Test
    fun `regulatory notes and contractor dos and donts cover all trades and standards`() {
        val bundle = KitchenHoodCalculator.calculateAll(HoodCalculationInput())
        assertTrue(bundle.generalRegulatoryNotes.isNotEmpty())
        val joinedNotes = bundle.generalRegulatoryNotes.joinToString(" ")
        listOf("DW172", "ASHRAE", "ASTM", "NFPA 96", "IMC", "UL", "NSF").forEach { std ->
            assertTrue("Regulatory notes must mention $std", joinedNotes.contains(std))
        }

        val codes = bundle.contractorDosAndDonts.map { it.tradeCode }
        assertTrue(codes.containsAll(listOf("GC", "MC", "KEC", "BMS / FAS", "MEP-OTHER")))
        bundle.contractorDosAndDonts.forEach { guide ->
            assertTrue("${guide.tradeCode} must have DO items", guide.dos.isNotEmpty())
            assertTrue("${guide.tradeCode} must have DON'T items", guide.donts.isNotEmpty())
        }
    }

    @Test
    fun `ventilated ceiling height drives clearance height and extraction airflow`() {
        val lowCeiling = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                ventilatedCeilingHeightM = 2.30
            )
        )
        val highCeiling = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                ventilatedCeilingHeightM = 3.40
            )
        )
        assertEquals(1.40, lowCeiling.effectiveInput.clearanceHeightM, 0.01)
        assertEquals(2.50, highCeiling.effectiveInput.clearanceHeightM, 0.01)
        assertTrue(highCeiling.primaryResult.flowM3PerHour > lowCeiling.primaryResult.flowM3PerHour)
    }

    @Test
    fun `treatment options enforce water mist exclusively for solid fuel and lock condensate hood`() {
        assertEquals(8, HoodTreatmentOption.entries.size)

        val solidFuelInput = HoodCalculationInput(
            hoodType = HoodType.WALL_CANOPY,
            fuelType = FuelType.SOLID_FUEL,
            duty = CookingDuty.EXTRA_HEAVY,
            treatmentOption = HoodTreatmentOption.UVC
        )
        assertEquals(listOf(HoodTreatmentOption.WATER_MIST), KitchenHoodCalculator.allowedTreatmentOptions(solidFuelInput))
        val solidBundle = KitchenHoodCalculator.calculateAll(solidFuelInput)
        assertEquals(HoodTreatmentOption.WATER_MIST, solidBundle.effectiveInput.treatmentOption)

        val gasInput = HoodCalculationInput(
            hoodType = HoodType.WALL_CANOPY,
            fuelType = FuelType.GAS,
            duty = CookingDuty.MEDIUM,
            treatmentOption = HoodTreatmentOption.WATER_MIST
        )
        val gasAllowed = KitchenHoodCalculator.allowedTreatmentOptions(gasInput)
        assertEquals(7, gasAllowed.size)
        assertFalse(gasAllowed.contains(HoodTreatmentOption.WATER_MIST))
        val gasBundle = KitchenHoodCalculator.calculateAll(gasInput)
        assertEquals(HoodTreatmentOption.NO_OPTION, gasBundle.effectiveInput.treatmentOption)

        val condensateInput = HoodCalculationInput(
            hoodType = HoodType.CONDENSATE_HOOD,
            treatmentOption = HoodTreatmentOption.UVC_WATER_WASH_MISTY,
            appliances = listOf(dw172EquipmentCatalogue().first { it.isDishwasherEquipment })
        )
        assertEquals(listOf(HoodTreatmentOption.NO_OPTION), KitchenHoodCalculator.allowedTreatmentOptions(condensateInput))
        assertEquals(HoodTreatmentOption.NO_OPTION, KitchenHoodCalculator.calculateAll(condensateInput).effectiveInput.treatmentOption)
    }

    @Test
    fun `supply through hood calculates optimum flow based on hood dimensions`() {
        val smallHood = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                useApplianceSchedule = false,
                autoSizeHoodFromEquipment = false,
                hoodLengthM = 2.0,
                hoodDepthM = 1.0,
                supplyThroughHood = true
            )
        )
        val largeHood = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                useApplianceSchedule = false,
                autoSizeHoodFromEquipment = false,
                hoodLengthM = 4.5,
                hoodDepthM = 1.3,
                supplyThroughHood = true
            )
        )

        assertTrue(smallHood.supplyAirResult.supplyThroughHood)
        assertTrue(smallHood.supplyAirResult.hoodIntegratedSupplyM3h > 0.0)
        assertTrue(smallHood.supplyAirResult.hoodIntegratedSupplyCfm > 0.0)
        assertTrue(largeHood.supplyAirResult.hoodIntegratedSupplyM3h > smallHood.supplyAirResult.hoodIntegratedSupplyM3h)
        assertEquals(
            largeHood.supplyAirResult.mechanicalSupplyM3h,
            largeHood.supplyAirResult.hoodIntegratedSupplyM3h + largeHood.supplyAirResult.roomDiffuserRemainingSupplyM3h,
            1.0
        )
    }

    @Test
    fun `hood pressure drop automatically maps exact pa values for all eight treatment options`() {
        val expectedPa = mapOf(
            HoodTreatmentOption.NO_OPTION to 120,
            HoodTreatmentOption.UVC to 200,
            HoodTreatmentOption.WATER_MIST to 400,
            HoodTreatmentOption.WATER_WASH to 400,
            HoodTreatmentOption.UVC_MISTY_COMBINED to 480,
            HoodTreatmentOption.UVC_WATER_WASH to 480,
            HoodTreatmentOption.WATER_WASH_MISTY to 480,
            HoodTreatmentOption.UVC_WATER_WASH_MISTY to 480
        )
        expectedPa.forEach { (option, pa) ->
            assertEquals(pa, option.pressureDropPa)
            val input = if (option == HoodTreatmentOption.WATER_MIST) {
                HoodCalculationInput(
                    fuelType = FuelType.SOLID_FUEL,
                    duty = CookingDuty.EXTRA_HEAVY,
                    treatmentOption = option
                )
            } else {
                HoodCalculationInput(
                    fuelType = FuelType.GAS,
                    duty = CookingDuty.MEDIUM,
                    treatmentOption = option
                )
            }
            val bundle = KitchenHoodCalculator.calculateAll(input)
            assertEquals("Hood ΔP mismatch for $option", pa, bundle.hoodPressureDropPa)
            assertEquals("PCU hood ΔP mismatch for $option", pa, bundle.pcuResult.hoodPressureDropPa)
        }
    }

    @Test
    fun `spigot sizer computes circular and rectangular exhaust and supply spigots with velocity limits`() {
        val bundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                kitchenLayout = KitchenLayoutType.OPEN_KITCHEN,
                supplyThroughHood = true
            )
        )
        val spigots = bundle.spigotSizing

        assertTrue(spigots.exhaustSpigotCount >= 1)
        assertTrue(spigots.exhaustCircularDiameterMm >= 150)
        assertTrue(spigots.exhaustCircularVelocityMs > 0.0)
        assertTrue(spigots.exhaustRectWidthMm >= 150)
        assertTrue(spigots.exhaustRectHeightMm >= 150)
        assertTrue(spigots.exhaustRectVelocityMs > 0.0)
        assertEquals(7.0, spigots.optimumExhaustSpigotVelocityMs, 0.01)
        assertEquals(8.5, spigots.maxMainExhaustDuctVelocityMs, 0.01)
        assertTrue(spigots.exhaustHoodDimensionFitOk)

        assertTrue(spigots.supplySpigotCount >= 1)
        assertTrue(spigots.supplyCircularDiameterMm >= 150)
        assertTrue(spigots.supplyCircularVelocityMs > 0.0)
        assertTrue(spigots.supplyRectWidthMm >= 150)
        assertTrue(spigots.supplyRectHeightMm >= 150)
        assertEquals(4.5, spigots.optimumSupplySpigotVelocityMs, 0.01)
        assertEquals(6.5, spigots.maxMainSupplyDuctVelocityMs, 0.01)
    }

    @Test
    fun `pcu selector and sizer computes multi-hood flow esp tsp filtration stages and vfd sizing`() {
        val baseInput = HoodCalculationInput(
            treatmentOption = HoodTreatmentOption.UVC_WATER_WASH, // 480 Pa
            pcuInput = com.example.domain.PcuInput(
                numberOfHoodsConnected = 3,
                autoTotalFlowFromHoods = true,
                autoCalculateExternalStaticPressure = true,
                ductworkAndDischargeLossPa = 220.0,
                preFilter = com.example.domain.PreFilterType.WASHABLE, // 65 Pa
                bagFilterEnabled = true, // 180 Pa
                uvcFilterEnabled = true, // 45 Pa
                espEnabled = true, // 130 Pa
                hepaFilterEnabled = true, // 260 Pa
                carbonFilter = com.example.domain.CarbonFilterType.V_BANK_BOX, // 190 Pa
                fanEnabled = true,
                fanType = com.example.domain.PcuFanType.BACKWARD_CURVED_PLUG,
                vfdEnabled = true
            )
        )
        val bundle = KitchenHoodCalculator.calculateAll(baseInput)
        val pcu = bundle.pcuResult

        assertEquals(3, pcu.numberOfHoodsConnected)
        assertEquals(bundle.primaryResult.flowM3PerHour * 3.0, pcu.totalExtractionFlowM3h, 1.0)
        assertEquals(480, pcu.hoodPressureDropPa)
        assertEquals(480 + 220, pcu.externalStaticPressurePa)
        // Internal = 65 + 180 + 45 + 130 + 260 + 190 + 60 (casing) = 930 Pa
        assertEquals(930, pcu.pcuInternalStaticPressurePa)
        assertEquals(700 + 930, pcu.totalStaticPressurePa)
        assertTrue(pcu.recommendedMotorKw > 0.0)
        assertEquals(pcu.recommendedMotorKw, pcu.recommendedVfdKw, 0.01)

        // Switching to Cylindrical Carbon (+60 Pa, +300 mm) & Disposable Pre-Filter (+45 Pa) increases TSP and length
        val cylindricalBundle = KitchenHoodCalculator.calculateAll(
            baseInput.copy(
                pcuInput = baseInput.pcuInput.copy(
                    preFilter = com.example.domain.PreFilterType.DISPOSABLE,
                    carbonFilter = com.example.domain.CarbonFilterType.CYLINDRICAL
                )
            )
        )
        assertEquals(930 + 45 + 60, cylindricalBundle.pcuResult.pcuInternalStaticPressurePa)
        assertEquals(pcu.cabinetLengthMm + 300, cylindricalBundle.pcuResult.cabinetLengthMm)
    }
}
