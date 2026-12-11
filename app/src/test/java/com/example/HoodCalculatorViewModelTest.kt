package com.example

import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.DcvTechnology
import com.example.domain.DuctShape
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenLayoutType
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.AppTab
import com.example.ui.HoodCalculatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoodCalculatorViewModelTest {

    @Test
    fun `switching standards updates primary result and keeps all five comparisons`() {
        val vm = HoodCalculatorViewModel()
        vm.selectStandard(CalculationStandard.VDI_2052)

        val state = vm.uiState.value
        assertEquals("Creator of Beta App: Sham Haris", CREATOR_BETA_LABEL)
        assertEquals("", state.input.engineerName)
        assertEquals("", state.input.clientName)
        assertEquals(CalculationStandard.VDI_2052, state.input.selectedStandard)
        assertEquals(CalculationStandard.VDI_2052, state.bundle.primaryResult.standard)
        assertEquals(5, state.bundle.allStandardResults.size)
    }

    @Test
    fun `kitchen layout switch and dcv controls update supply air and turndown flows`() {
        val vm = HoodCalculatorViewModel()
        vm.selectKitchenLayout(KitchenLayoutType.OPEN_KITCHEN)
        vm.selectDcvTechnology(DcvTechnology.DUCT_TEMPERATURE)
        vm.updateDcvIdleTurndown(0.55)
        vm.updateHoodPositionNumber("POS-14")

        val state = vm.uiState.value
        assertEquals("POS-14", state.input.hoodPositionNumber)
        assertEquals(0.90, state.input.makeUpAirRatio, 0.001)
        assertEquals(55, state.bundle.dcvResult.turndownPercent)
    }

    @Test
    fun `updating duct shape and dimensions recalculates duct velocity in ms`() {
        val vm = HoodCalculatorViewModel()
        vm.selectStandard(CalculationStandard.NFPA_96)
        vm.selectHoodType(HoodType.ISLAND_SINGLE)
        vm.selectDuty(CookingDuty.HEAVY)
        vm.selectDuctShape(DuctShape.CIRCULAR)
        vm.updateDuctDiameterMm(400.0)

        val res = vm.uiState.value.bundle.primaryResult
        assertTrue(res.ductVelocityMs > 5.0)
        assertTrue(res.flowM3PerHour > 0.0)
        assertTrue(res.flowCfm > 0.0)
    }

    @Test
    fun `tab navigation and reset defaults behave deterministically`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTab(AppTab.SCOPE_DCV)
        vm.updateProjectMetadata(
            projectName = "Marina Kitchen",
            hoodPositionNumber = "POS-09",
            hoodTag = "KH-09",
            engineerName = "A. Rahman",
            clientName = "Grand Marina Hotel"
        )
        assertEquals(AppTab.SCOPE_DCV, vm.uiState.value.selectedTab)
        assertEquals("Marina Kitchen", vm.uiState.value.input.projectName)
        assertEquals("POS-09", vm.uiState.value.input.hoodPositionNumber)
        assertEquals("A. Rahman", vm.uiState.value.input.engineerName)
        assertEquals("Grand Marina Hotel", vm.uiState.value.input.clientName)

        vm.resetDefaults()
        assertEquals("Main Commercial Kitchen", vm.uiState.value.input.projectName)
        assertEquals("POS-01", vm.uiState.value.input.hoodPositionNumber)
        assertEquals("KH-01", vm.uiState.value.input.hoodTag)
        assertEquals("", vm.uiState.value.input.engineerName)
        assertEquals("", vm.uiState.value.input.clientName)
    }

    @Test
    fun `adding equipment with custom dimensions auto recalculates hood length and depth`() {
        val vm = HoodCalculatorViewModel()
        val beforeLen = vm.uiState.value.bundle.effectiveInput.hoodLengthM
        val chargrill = com.example.domain.dw172EquipmentCatalogue().first {
            it.duty == CookingDuty.HEAVY
        }.copy(lengthMm = 1000.0, depthMm = 950.0)
        vm.addAppliance(chargrill)

        val after = vm.uiState.value.bundle
        assertTrue(after.effectiveInput.hoodLengthM > beforeLen)
        assertEquals(250, after.hoodRecommendation.recommendedOverhangMm)
        assertEquals(1.20, after.effectiveInput.hoodDepthM, 0.01)
    }

    @Test
    fun `ventilated ceiling height and condensate hood vs cooking equipment mutual exclusion work`() {
        val vm = HoodCalculatorViewModel()
        // Navigate to About tab and back
        vm.selectTab(AppTab.ABOUT)
        assertEquals(AppTab.ABOUT, vm.uiState.value.selectedTab)

        // Ventilated ceiling installation height updates plume clearance H = ceiling - 0.90
        vm.selectHoodType(HoodType.VENTILATED_CEILING)
        assertEquals(HoodType.VENTILATED_CEILING, vm.uiState.value.input.hoodType)
        vm.updateVentilatedCeilingHeightM(3.30)
        assertEquals(3.30, vm.uiState.value.input.ventilatedCeilingHeightM, 0.01)
        assertEquals(2.40, vm.uiState.value.input.clearanceHeightM, 0.01)

        // Condensate hood CANNOT be selected while cooking equipment is present
        vm.selectHoodType(HoodType.CONDENSATE_HOOD)
        assertNotEquals(HoodType.CONDENSATE_HOOD, vm.uiState.value.input.hoodType)
        assertNotNull(vm.uiState.value.statusMessage)

        // Remove all cooking equipment -> now Condensate Hood CAN be selected
        vm.uiState.value.input.appliances.map { it.id }.forEach { id -> vm.removeAppliance(id) }
        vm.selectHoodType(HoodType.CONDENSATE_HOOD)
        assertEquals(HoodType.CONDENSATE_HOOD, vm.uiState.value.input.hoodType)
        assertEquals(HoodTreatmentOption.NO_OPTION, vm.uiState.value.input.treatmentOption)

        // Cooking equipment CANNOT be added while Condensate Hood is active
        val range = dw172EquipmentCatalogue().first { !it.isDishwasherEquipment }
        val countBefore = vm.uiState.value.input.appliances.size
        vm.addAppliance(range)
        assertEquals(countBefore, vm.uiState.value.input.appliances.size)
        assertFalse(vm.uiState.value.input.appliances.any { it.name == range.name })
    }

    @Test
    fun `treatment options enforce water mist for solid fuel and supply through hood updates sizing`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTreatmentOption(HoodTreatmentOption.UVC_WATER_WASH_MISTY)
        assertEquals(HoodTreatmentOption.UVC_WATER_WASH_MISTY, vm.uiState.value.input.treatmentOption)

        // Cannot pick Water Mist without solid fuel
        vm.selectTreatmentOption(HoodTreatmentOption.WATER_MIST)
        assertEquals(HoodTreatmentOption.UVC_WATER_WASH_MISTY, vm.uiState.value.input.treatmentOption)

        // Adding Solid Fuel appliance locks treatment to WATER_MIST
        val charcoalUnit = dw172EquipmentCatalogue().first { it.fuelType == com.example.domain.FuelType.SOLID_FUEL }
        vm.addAppliance(charcoalUnit)
        assertEquals(HoodTreatmentOption.WATER_MIST, vm.uiState.value.input.treatmentOption)

        // Attempting non-Water Mist on solid fuel is blocked
        vm.selectTreatmentOption(HoodTreatmentOption.UVC)
        assertEquals(HoodTreatmentOption.WATER_MIST, vm.uiState.value.input.treatmentOption)

        // Enable supply air through hood
        vm.setSupplyThroughHood(true)
        assertTrue(vm.uiState.value.bundle.supplyAirResult.supplyThroughHood)
        assertTrue(vm.uiState.value.bundle.supplyAirResult.hoodIntegratedSupplyM3h > 0.0)
    }

    @Test
    fun `pcu viewmodel controls update hood count esp tsp filter stages and vfd`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTreatmentOption(HoodTreatmentOption.UVC) // 200 Pa
        assertEquals(200, vm.uiState.value.bundle.hoodPressureDropPa)

        vm.updatePcuConnectedHoods(2)
        vm.updatePcuDuctworkLossPa(300.0)
        vm.selectPcuPreFilter(com.example.domain.PreFilterType.DISPOSABLE)
        vm.setPcuUvcFilter(true)
        vm.setPcuHepaFilter(true)
        vm.selectPcuCarbonFilter(com.example.domain.CarbonFilterType.CYLINDRICAL)
        vm.selectPcuFanType(com.example.domain.PcuFanType.EC_PLUG_ARRAY)
        vm.setPcuVfdEnabled(false)

        val state = vm.uiState.value
        assertEquals(2, state.bundle.pcuResult.numberOfHoodsConnected)
        assertEquals(500, state.bundle.pcuResult.externalStaticPressurePa)
        assertTrue(state.bundle.pcuResult.totalStaticPressurePa > 1200)
        assertEquals(0.0, state.bundle.pcuResult.recommendedVfdKw, 0.01)
    }
}
