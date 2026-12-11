package com.example.domain

import java.util.UUID

const val APP_CREATOR_NAME = "Sham Haris"
const val CREATOR_BETA_LABEL = "Creator of Beta App: $APP_CREATOR_NAME"

const val CREATOR_SAFETY_DISCLAIMER =
    "Creator Safety & Liability Notice ($CREATOR_BETA_LABEL): The creator of this Beta application (HoodFlow) makes no representations or warranties of any kind, express or implied, regarding the completeness, accuracy, reliability, or suitability of any calculation, hood sizing, supply air recommendation, DCV estimate, or contractor scope of works. All commercial kitchen ventilation designs, fire suppression interlocks, duct velocities, and structural supports must be independently verified, stamped by a qualified licensed Mechanical/MEP Engineer, and approved by the local Authority Having Jurisdiction (AHJ) / Civil Defence / Fire Marshal prior to procurement, fabrication, or installation."

val GENERAL_REPORT_NOTES: List<String> = listOf(
    "Please use the print functionality of the web browser to print this page.",
    "This calculator is intended solely for general information and educational purposes, and is provided to help decrease the learning curve for those inexperienced in the Commercial Kitchen Ventilation field and to give more experienced users additional reference tools.",
    "The calculator provided is not intended in any way as engineering advice or service, or as a solicitation for any engineering product or service. Any results from use of this calculator may not be applicable or accurate with regard to the individual circumstances, cannot be relied upon for anything, including, without limitation, engineering designs or decisions, and should not be the basis for any action or inaction on your part."
)

enum class CalculationStandard(
    val shortName: String,
    val fullTitle: String,
    val editionLabel: String,
    val region: String,
    val summary: String,
    val formulaSummary: String
) {
    DW172(
        shortName = "DW172",
        fullTitle = "BESA DW/172 Kitchen Ventilation",
        editionLabel = "2018 Latest Edition",
        region = "UK & International",
        summary = "Combines appliance thermal convection plume demand with canopy face velocity minimums and mechanical make-up air balance.",
        formulaSummary = "Q = max(180 · Q_c^(1/3) · (H + 1.7·d_h)^(5/3) · f_hood, V_face · L · W · 3600)"
    ),
    ASTM(
        shortName = "ASTM",
        fullTitle = "ASTM F1704 / F2474 & ASHRAE",
        editionLabel = "Latest Edition",
        region = "North America / Global",
        summary = "Uses capture & containment linear exhaust rates (CFM/ft) scaled by duty class, hood geometry, and mounting height correction above 1.22 m (4 ft).",
        formulaSummary = "Q = L_ft · R_linear(duty, hood) · f_height · 1.69901 [m³/h]"
    ),
    VDI_2052(
        shortName = "VDI 2052",
        fullTitle = "German VDI 2052 / DIN EN 16282",
        editionLabel = "VDI 2052:2017",
        region = "Germany & EU",
        summary = "Thermal plume balance equation using sensible convective appliance load, hydraulic diameter, simultaneity factor, fuel combustion factor, and hood positioning factor.",
        formulaSummary = "V̇ = 180 · (P · f_conv · φ)^(1/3) · (H + 1.7·d_h)^(5/3) · a_hood · f_fuel"
    ),
    SS_53(
        shortName = "SS 53 / 553",
        fullTitle = "Singapore SS 53 / SS 553 ACMV",
        editionLabel = "Latest Edition (ex-CP 13)",
        region = "Singapore & ASEAN",
        summary = "Determines canopy extraction from mandatory face velocity across plan area (0.25–0.50 m/s) with island multipliers and SCDF perimeter capture checks.",
        formulaSummary = "Q = max(V_face · L · W, V_cap · P_open · H) · f_island · 3600"
    ),
    NFPA_96(
        shortName = "NFPA 96",
        fullTitle = "NFPA 96 Commercial Cooking Exhaust",
        editionLabel = "Latest Edition",
        region = "USA / International Fire Code",
        summary = "Enforces open-curtain capture velocity and UL-listed linear duty rates alongside mandatory ≥ 2.54 m/s (500 fpm) minimum exhaust duct velocity.",
        formulaSummary = "Q = max(V_curtain · P_open · H · 3600, Q_linear) | V_duct ≥ 2.54 m/s"
    )
}

enum class HoodType(
    val label: String,
    val shortLabel: String,
    val openSidesDescription: String,
    val vdiPositionFactor: Double,
    val dw172Factor: Double,
    val ss53Factor: Double
) {
    WALL_CANOPY("Wall-Mounted Canopy", "Wall", "3 open sides (front + left + right overhang)", 1.00, 1.00, 1.00),
    ISLAND_SINGLE("Single Island Canopy", "Island", "4 open sides (front + rear + left + right overhang)", 1.30, 1.25, 1.25),
    DOUBLE_ISLAND("Double Island Canopy", "Dbl Island", "4 open sides (back-to-back overhang)", 1.25, 1.20, 1.25),
    BACKSHELF("Backshelf / Pass-Over", "Backshelf", "Compact low-clearance capture (side overhang)", 0.90, 0.90, 0.90),
    CONDENSATE_HOOD("Condensate Hood (Dishwasher / Type II)", "Condensate", "Type II vapour canopy with sloped perimeter gutter & drain", 1.00, 1.00, 1.00),
    VENTILATED_CEILING("Ventilated Ceiling (Plenum System)", "Vent. Ceiling", "Full-zone ceiling extract & supply cassettes (high clearance)", 1.35, 1.30, 1.30)
}

enum class CookingDuty(
    val label: String,
    val shortLabel: String,
    val examples: String,
    val dw172MinFaceVelocityMs: Double,
    val ss53FaceVelocityMs: Double,
    val vdiMinFaceVelocityMs: Double,
    val nfpaCurtainVelocityMs: Double,
    val defaultConvectiveShare: Double
) {
    LIGHT(
        label = "Light Duty",
        shortLabel = "Light",
        examples = "Combi ovens, steamers, kettles, bain-maries, dishwashers",
        dw172MinFaceVelocityMs = 0.25,
        ss53FaceVelocityMs = 0.25,
        vdiMinFaceVelocityMs = 0.22,
        nfpaCurtainVelocityMs = 0.254,
        defaultConvectiveShare = 0.25
    ),
    MEDIUM(
        label = "Medium Duty",
        shortLabel = "Medium",
        examples = "Gas/electric ranges, fryers, griddles, bratt pans",
        dw172MinFaceVelocityMs = 0.35,
        ss53FaceVelocityMs = 0.35,
        vdiMinFaceVelocityMs = 0.30,
        nfpaCurtainVelocityMs = 0.254,
        defaultConvectiveShare = 0.38
    ),
    HEAVY(
        label = "Heavy Duty",
        shortLabel = "Heavy",
        examples = "Charbroilers, high-output wok ranges, salamanders",
        dw172MinFaceVelocityMs = 0.45,
        ss53FaceVelocityMs = 0.45,
        vdiMinFaceVelocityMs = 0.35,
        nfpaCurtainVelocityMs = 0.381,
        defaultConvectiveShare = 0.48
    ),
    EXTRA_HEAVY(
        label = "Extra Heavy / Solid Fuel",
        shortLabel = "Solid Fuel",
        examples = "Charcoal/wood grills, Josper ovens, tandoor, open flame",
        dw172MinFaceVelocityMs = 0.55,
        ss53FaceVelocityMs = 0.50,
        vdiMinFaceVelocityMs = 0.42,
        nfpaCurtainVelocityMs = 0.508,
        defaultConvectiveShare = 0.58
    )
}

enum class FuelType(
    val label: String,
    val shortLabel: String,
    val vdiFuelFactor: Double,
    val dw172ConvectiveBoost: Double
) {
    ELECTRIC("Electricity", "Electric", 1.00, 1.00),
    GAS("Gas (Natural / LPG)", "Gas", 1.10, 1.12),
    SOLID_FUEL("Solid Fuel (Wood / Charcoal)", "Solid Fuel", 1.25, 1.25)
}

enum class KitchenLayoutType(
    val label: String,
    val shortLabel: String,
    val defaultMakeUpAirRatio: Double,
    val targetNegativePressurePa: String,
    val maxDiffuserVelocityMs: Double,
    val supplyDesignTempC: String,
    val engineeringGuidance: String
) {
    BACK_OF_HOUSE(
        label = "Back of House (BOH) Kitchen",
        shortLabel = "Back of House",
        defaultMakeUpAirRatio = 0.85,
        targetNegativePressurePa = "-10 to -20 Pa vs adjacent zones",
        maxDiffuserVelocityMs = 0.35,
        supplyDesignTempC = "20–24 °C (Tempered / Filtered MUA)",
        engineeringGuidance = "Enclosed BOH kitchen: supply 80–85% mechanical MUA via low-velocity ceiling diffusers or displacement plenums, allowing 15–20% transfer air from corridors/wash-up zones via undercut/transfer grilles."
    ),
    OPEN_KITCHEN(
        label = "Open / Front-of-House Kitchen",
        shortLabel = "Open Kitchen",
        defaultMakeUpAirRatio = 0.90,
        targetNegativePressurePa = "-5 to -10 Pa vs dining area",
        maxDiffuserVelocityMs = 0.25,
        supplyDesignTempC = "21–23 °C (Fully Conditioned & Dehumidified)",
        engineeringGuidance = "Open show kitchen: supply 88–95% fully conditioned MUA at ultra-low terminal velocity (≤ 0.25 m/s) ≥ 1.5 m clear of canopy lip, keeping only 5–12% inward dining transfer to prevent odour/smoke migration."
    )
}

enum class SupplyAirDeliveryMethod(
    val label: String,
    val shortLabel: String,
    val technicalNote: String
) {
    CEILING_LAMINAR(
        "Perforated Ceiling Laminar Diffusers",
        "Ceiling Laminar",
        "Distributed low-velocity perforated ceiling panels positioned ≥ 1.5 m from hood capture edge."
    ),
    DISPLACEMENT_PLENUM(
        "Low-Velocity Wall / Displacement Plenums",
        "Displacement",
        "Floor-to-mid-height displacement supply plenums minimizing thermal plume cross-draft disruption."
    ),
    HOOD_FRONT_PERFORATED(
        "Integrated Hood Front / Perimeter Make-Up Plenum",
        "Hood Integrated",
        "Supply plenum integrated at canopy face/perimeter (limit to ≤ 20% of total MUA to avoid short-circuiting)."
    ),
    SPLIT_CONDITIONED_TRANSFER(
        "Split Conditioned Supply + Adjacent Zone Transfer",
        "Split + Transfer",
        "Balanced mechanical supply paired with acoustic transfer grilles from conditioned dining/BOH spaces."
    )
}

enum class DuctShape(val label: String) {
    RECTANGULAR("Rectangular"),
    CIRCULAR("Circular")
}

enum class DimensionUnitSystem(val label: String, val lengthUnit: String) {
    METRIC("Metric (m / mm)", "m"),
    IMPERIAL("Imperial (ft / in)", "ft")
}

enum class DuctVelocityStatus(val label: String, val detail: String) {
    FAIL_NFPA_MIN(
        "Below NFPA 96 Minimum",
        "Under 2.54 m/s (500 fpm). Reduce duct size to prevent grease accumulation and meet NFPA 96 §8.2.2."
    ),
    LOW_GREASE_TRANSPORT(
        "Low Grease Transport",
        "Meets 2.54 m/s NFPA minimum, but below 6.0 m/s recommended self-scouring grease velocity."
    ),
    OPTIMAL(
        "Optimal Design Range",
        "Ideal 6.0–10.5 m/s grease transport velocity with balanced static pressure and acoustic performance."
    ),
    HIGH_VELOCITY(
        "High Velocity / Noise Alert",
        "Exceeds 10.5 m/s. Consider enlarging exhaust duct to reduce fan static pressure and noise."
    )
}

enum class Dw172EquipmentCategory(val label: String) {
    STEAM_VAPOUR("Steam / Vapour & Warewashing (DW172 Light)"),
    OVENS_WARMING("Ovens & Holding (DW172 Light)"),
    RANGES_FRYERS("Ranges, Fryers & Griddles (DW172 Medium)"),
    CHARGRILLS_WOKS("Chargrills & Wok Ranges (DW172 Heavy)"),
    SOLID_FUEL("Solid Fuel / Tandoor (DW172 Extra Heavy)")
}

enum class DcvTechnology(
    val label: String,
    val shortLabel: String,
    val sensorSummary: String
) {
    THERMAL_OPTICAL(
        "IR Thermal + Optical Plume Sensors (M.A.R.V.E.L. / Melink)",
        "Thermal + Optical",
        "Canopy-mounted infrared surface sensors + optical smoke/steam sensors modulate VFD fan speed & balancing dampers per cooking zone."
    ),
    DUCT_TEMPERATURE(
        "Duct & Canopy RTD Temperature Sensors",
        "Duct RTD Temp",
        "PT100/RTD temperature sensors inside exhaust plenum/duct collar ramp fan speed linearly based on ΔT above kitchen ambient."
    ),
    EQUIPMENT_INTERLOCK(
        "Appliance Power / Gas Solenoid Interlock + VFD",
        "Equipment Interlock",
        "Current transformers (CTs) and gas pressure switches detect active appliances and stage VFD extract & MUA between idle and peak."
    )
}

enum class HoodTreatmentOption(
    val label: String,
    val shortLabel: String,
    val description: String,
    val pressureDropPa: Int,
    val requiresSolidFuelOnly: Boolean = false
) {
    NO_OPTION(
        label = "NO OPTION",
        shortLabel = "NO OPTION",
        description = "Standard UL 1046 stainless steel baffle filtration only (no UV-C, water wash, or water mist).",
        pressureDropPa = 120
    ),
    UVC(
        label = "UVC",
        shortLabel = "UVC",
        description = "UV-C ultraviolet grease-vapour photolysis & odour control cassettes inside exhaust plenum.",
        pressureDropPa = 200
    ),
    WATER_MIST(
        label = "Water Mist",
        shortLabel = "Water Mist",
        description = "Continuous fine water-mist spark arrestor & flue cooling — mandatory exclusive option for Charcoal / Wood / Solid Fuel operation.",
        pressureDropPa = 400,
        requiresSolidFuelOnly = true
    ),
    WATER_WASH(
        label = "Water Wash",
        shortLabel = "Water Wash",
        description = "Automated hot-water & detergent wash-down manifold cycles inside canopy / ceiling plenum.",
        pressureDropPa = 400
    ),
    UVC_MISTY_COMBINED(
        label = "UVC Misty Combined",
        shortLabel = "UVC Misty Combined",
        description = "Combined UV-C grease photolysis paired with fine mist vapour/grease conditioning.",
        pressureDropPa = 480
    ),
    UVC_WATER_WASH(
        label = "UVC Water Wash",
        shortLabel = "UVC Water Wash",
        description = "UV-C grease oxidation combined with automated plenum water-wash cleaning.",
        pressureDropPa = 480
    ),
    WATER_WASH_MISTY(
        label = "Water Wash Misty",
        shortLabel = "Water Wash Misty",
        description = "Automated plenum water-wash combined with continuous mist grease/heat scrubbing.",
        pressureDropPa = 480
    ),
    UVC_WATER_WASH_MISTY(
        label = "UVC Water Wash Misty",
        shortLabel = "UVC Water Wash Misty",
        description = "Complete tri-stage UV-C photolysis + automated water-wash + mist scrubbing plenum system.",
        pressureDropPa = 480
    )
}

enum class PreFilterType(
    val label: String,
    val shortLabel: String,
    val pressureDropPa: Int,
    val note: String
) {
    NONE("No Pre-Filter", "None", 0, "No pre-filtration stage upstream of fine filters."),
    WASHABLE(
        "Washable Metallic Mesh (G4)",
        "Washable",
        65,
        "Cleanable multi-layer aluminum/SS mesh baffle pre-filter (EN 779 G4 / MERV 7)."
    ),
    DISPOSABLE(
        "Disposable Pleated Panel (G4)",
        "Disposable",
        110,
        "High-dust-holding disposable pleated cardboard/synthetic G4 panel pre-filter."
    )
}

enum class CarbonFilterType(
    val label: String,
    val shortLabel: String,
    val pressureDropPa: Int,
    val sectionLengthMm: Int,
    val note: String
) {
    NONE("No Carbon Filter", "None", 0, 0, "Activated carbon odour stage omitted."),
    V_BANK_BOX(
        "Carbon Filter — V-Bank Box Filters",
        "V-Bank Box",
        190,
        600,
        "Pleated V-bank granular activated carbon box cells (low ΔP, compact footprint)."
    ),
    CYLINDRICAL(
        "Carbon Filter — Cylindrical Cartridges",
        "Cylindrical",
        250,
        900,
        "Refillable heavy-duty cylindrical activated carbon canisters (high dwell time & odour capacity)."
    )
}

enum class PcuFanType(
    val label: String,
    val shortLabel: String,
    val totalEfficiency: Double,
    val sectionLengthMm: Int,
    val note: String
) {
    BACKWARD_CURVED_PLUG(
        "Backward-Curved Direct Plug Fan",
        "BC Plug Fan",
        0.72,
        1000,
        "Direct-drive backward-curved impeller inside acoustic plenum (high static capability, clean serviceability)."
    ),
    DIDW_CENTRIFUGAL(
        "DIDW Forward/Backward Centrifugal Fan",
        "DIDW Centrifugal",
        0.70,
        1150,
        "Double-inlet double-width belt/direct centrifugal scroll blower with isolation spring base."
    ),
    EC_PLUG_ARRAY(
        "EC High-Efficiency Plug Fan Array",
        "EC Plug Array",
        0.76,
        950,
        "Electronically commutated multi-fan wall array with built-in modulation & N+1 redundancy."
    ),
    HIGH_TEMP_BIFURCATED(
        "High-Temp Kitchen Exhaust Fan (400°C / 2h)",
        "High-Temp Exhaust",
        0.66,
        1100,
        "Motor-out-of-airstream F400 smoke/grease-rated high-temperature extraction blower."
    )
}

data class PcuInput(
    val numberOfHoodsConnected: Int = 1,
    val autoTotalFlowFromHoods: Boolean = true,
    val manualTotalFlowM3h: Double = 4500.0,
    val autoCalculateExternalStaticPressure: Boolean = true,
    val ductworkAndDischargeLossPa: Double = 250.0,
    val manualExternalStaticPressurePa: Double = 450.0,
    val preFilter: PreFilterType = PreFilterType.WASHABLE,
    val bagFilterEnabled: Boolean = true,
    val uvcFilterEnabled: Boolean = false,
    val espEnabled: Boolean = true,
    val hepaFilterEnabled: Boolean = false,
    val carbonFilter: CarbonFilterType = CarbonFilterType.V_BANK_BOX,
    val fanEnabled: Boolean = true,
    val fanType: PcuFanType = PcuFanType.BACKWARD_CURVED_PLUG,
    val vfdEnabled: Boolean = true
)

data class PcuStageDrop(
    val stageName: String,
    val specDetail: String,
    val pressureDropPa: Int,
    val sectionLengthMm: Int
)

data class PcuSizingResult(
    val numberOfHoodsConnected: Int,
    val perHoodFlowM3h: Double,
    val totalExtractionFlowM3h: Double,
    val totalExtractionFlowCfm: Double,
    val totalExtractionFlowLs: Double,
    val hoodPressureDropPa: Int,
    val ductworkAndDischargeLossPa: Int,
    val externalStaticPressurePa: Int,
    val pcuInternalStaticPressurePa: Int,
    val totalStaticPressurePa: Int,
    val stageBreakdown: List<PcuStageDrop>,
    val filterCellCount: Int,
    val gridColumns: Int,
    val gridRows: Int,
    val pcuFaceVelocityMs: Double,
    val cabinetLengthMm: Int,
    val cabinetWidthMm: Int,
    val cabinetHeightMm: Int,
    val estimatedShaftPowerKw: Double,
    val recommendedMotorKw: Double,
    val recommendedVfdKw: Double,
    val spigotDiameterMm: Int,
    val pcuComplianceNotes: List<String>
)

data class SpigotSizingResult(
    val exhaustSpigotCount: Int,
    val exhaustFlowPerSpigotM3h: Double,
    val exhaustCircularDiameterMm: Int,
    val exhaustCircularVelocityMs: Double,
    val exhaustRectWidthMm: Int,
    val exhaustRectHeightMm: Int,
    val exhaustRectVelocityMs: Double,
    val optimumExhaustSpigotVelocityMs: Double,
    val maxMainExhaustDuctVelocityMs: Double,
    val mainExhaustDuctExceedsMax: Boolean,
    val exhaustHoodDimensionFitOk: Boolean,
    val exhaustCrossCheckNote: String,
    val supplySpigotCount: Int,
    val supplyDesignFlowForSpigotM3h: Double,
    val supplySpigotSourceLabel: String,
    val supplyCircularDiameterMm: Int,
    val supplyCircularVelocityMs: Double,
    val supplyRectWidthMm: Int,
    val supplyRectHeightMm: Int,
    val supplyRectVelocityMs: Double,
    val optimumSupplySpigotVelocityMs: Double,
    val maxMainSupplyDuctVelocityMs: Double,
    val supplyHoodDimensionFitOk: Boolean,
    val supplyCrossCheckNote: String
)

data class KitchenAppliance(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val powerKw: Double,
    val lengthMm: Double = 900.0,
    val depthMm: Double = 800.0,
    val quantity: Int = 1,
    val duty: CookingDuty = CookingDuty.MEDIUM,
    val category: Dw172EquipmentCategory = Dw172EquipmentCategory.RANGES_FRYERS,
    val fuelType: FuelType = FuelType.GAS,
    val dw172ExtractRateM3sPerKw: Double = 0.025,
    val isSteamOrVapourOnly: Boolean = false,
    val isDishwasher: Boolean = false
) {
    val isDishwasherEquipment: Boolean
        get() = isDishwasher || name.contains("Dishwasher", ignoreCase = true)
}

data class HoodRecommendation(
    val suggestedHoodType: HoodType,
    val canopyClassTitle: String,
    val filtrationSpec: String,
    val recommendedOverhangMm: Int,
    val totalEquipmentLengthMm: Double,
    val maxEquipmentDepthMm: Double,
    val autoCalculatedHoodLengthM: Double,
    val autoCalculatedHoodDepthM: Double,
    val rationale: String,
    val matchesCurrentSelection: Boolean,
    val warningIfMismatch: String?
)

data class SupplyAirResult(
    val kitchenLayout: KitchenLayoutType,
    val deliveryMethod: SupplyAirDeliveryMethod,
    val mechanicalSupplyM3h: Double,
    val mechanicalSupplyCfm: Double,
    val mechanicalSupplyLs: Double,
    val transferAirM3h: Double,
    val transferAirCfm: Double,
    val recommendedSupplyDuctAreaM2: Double,
    val supplyDuctVelocityMs: Double,
    val maxTerminalDiffuserVelocityMs: Double,
    val targetNegativePressurePa: String,
    val designTempC: String,
    val supplyNotes: List<String>,
    val supplyThroughHood: Boolean = false,
    val hoodIntegratedSupplyM3h: Double = 0.0,
    val hoodIntegratedSupplyCfm: Double = 0.0,
    val hoodIntegratedSupplyLs: Double = 0.0,
    val hoodIntegratedSlotVelocityMs: Double = 0.0,
    val hoodIntegratedSupplySharePct: Int = 0,
    val roomDiffuserRemainingSupplyM3h: Double = 0.0,
    val roomDiffuserRemainingSupplyCfm: Double = 0.0,
    val hoodSupplySizingNote: String = ""
)

data class DcvCalculationResult(
    val enabled: Boolean,
    val technology: DcvTechnology,
    val designFlowM3h: Double,
    val designFlowCfm: Double,
    val idleFlowM3h: Double,
    val idleFlowCfm: Double,
    val idleFaceVelocityMs: Double,
    val idleDuctVelocityMs: Double,
    val idleMeetsNfpaMinDuct: Boolean,
    val turndownPercent: Int,
    val estimatedFanEnergySavingsPercent: Int,
    val controlRequirements: List<String>
)

data class ContractorScopeItem(
    val tradeTitle: String,
    val tradeCode: String,
    val summary: String,
    val responsibilities: List<String>
)

data class ContractorDosAndDonts(
    val tradeTitle: String,
    val tradeCode: String,
    val governingStandards: String,
    val dos: List<String>,
    val donts: List<String>
)

data class HoodCalculationInput(
    val projectName: String = "Main Commercial Kitchen",
    val hoodPositionNumber: String = "POS-01",
    val hoodTag: String = "KH-01",
    val engineerName: String = "",
    val clientName: String = "",
    val projectNotes: String = "",
    val selectedStandard: CalculationStandard = CalculationStandard.DW172,
    val hoodType: HoodType = HoodType.WALL_CANOPY,
    val duty: CookingDuty = CookingDuty.MEDIUM,
    val fuelType: FuelType = FuelType.GAS,
    val kitchenLayout: KitchenLayoutType = KitchenLayoutType.BACK_OF_HOUSE,
    val supplyDeliveryMethod: SupplyAirDeliveryMethod = SupplyAirDeliveryMethod.CEILING_LAMINAR,
    val supplyThroughHood: Boolean = false,
    val treatmentOption: HoodTreatmentOption = HoodTreatmentOption.NO_OPTION,
    val autoSizeHoodFromEquipment: Boolean = true,
    val hoodLengthM: Double = 2.7,
    val hoodDepthM: Double = 1.05,
    val ventilatedCeilingHeightM: Double = 2.75,
    val clearanceHeightM: Double = 1.15,
    val overhangM: Double = 0.15,
    val useApplianceSchedule: Boolean = true,
    val appliances: List<KitchenAppliance> = defaultAppliances(),
    val manualTotalKw: Double = 60.0,
    val simultaneityFactor: Double = 0.75,
    val ductShape: DuctShape = DuctShape.RECTANGULAR,
    val ductWidthMm: Double = 600.0,
    val ductHeightMm: Double = 400.0,
    val ductDiameterMm: Double = 500.0,
    val makeUpAirRatio: Double = 0.85,
    val dcvEnabled: Boolean = true,
    val dcvTechnology: DcvTechnology = DcvTechnology.THERMAL_OPTICAL,
    val dcvIdleTurndownRatio: Double = 0.50,
    val dcvPeakOperatingShare: Double = 0.35,
    val pcuInput: PcuInput = PcuInput(),
    val unitSystem: DimensionUnitSystem = DimensionUnitSystem.METRIC
) {
    val effectiveConnectedKw: Double
        get() = if (useApplianceSchedule) {
            appliances.sumOf { it.powerKw * it.quantity }.coerceAtLeast(1.0)
        } else {
            manualTotalKw.coerceAtLeast(1.0)
        }
}

fun defaultAppliances(): List<KitchenAppliance> = listOf(
    KitchenAppliance(
        name = "6-Burner Gas Open Top Range",
        powerKw = 32.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    ),
    KitchenAppliance(
        name = "Deep Fat Fryer (Twin Tank)",
        powerKw = 18.0,
        lengthMm = 700.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.028
    ),
    KitchenAppliance(
        name = "Commercial Griddle / Plancha",
        powerKw = 14.0,
        lengthMm = 800.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    )
)

fun dw172EquipmentCatalogue(): List<KitchenAppliance> = listOf(
    // DW172 Light — Steam / Vapour
    KitchenAppliance(
        name = "Combi Steamer Oven (10-Grid)",
        powerKw = 12.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.STEAM_VAPOUR,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.020,
        isSteamOrVapourOnly = true
    ),
    KitchenAppliance(
        name = "Atmospheric / Pressure Steamer",
        powerKw = 10.0,
        lengthMm = 750.0,
        depthMm = 800.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.STEAM_VAPOUR,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.022,
        isSteamOrVapourOnly = true
    ),
    KitchenAppliance(
        name = "Jacketed Boiling Kettle / Pan",
        powerKw = 15.0,
        lengthMm = 900.0,
        depthMm = 900.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.STEAM_VAPOUR,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.020,
        isSteamOrVapourOnly = true
    ),
    KitchenAppliance(
        name = "Commercial Pass-Through Dishwasher",
        powerKw = 18.0,
        lengthMm = 750.0,
        depthMm = 750.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.STEAM_VAPOUR,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.022,
        isSteamOrVapourOnly = true,
        isDishwasher = true
    ),
    KitchenAppliance(
        name = "Conveyor / Flight-Type Dishwasher",
        powerKw = 28.0,
        lengthMm = 2400.0,
        depthMm = 900.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.STEAM_VAPOUR,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.022,
        isSteamOrVapourOnly = true,
        isDishwasher = true
    ),
    // DW172 Light — Ovens & Warming
    KitchenAppliance(
        name = "Convection / Bake-Off Oven",
        powerKw = 11.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.OVENS_WARMING,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.018
    ),
    KitchenAppliance(
        name = "Bain-Marie / Hot Holding Unit",
        powerKw = 4.5,
        lengthMm = 1200.0,
        depthMm = 750.0,
        duty = CookingDuty.LIGHT,
        category = Dw172EquipmentCategory.OVENS_WARMING,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.015,
        isSteamOrVapourOnly = true
    ),
    // DW172 Medium — Ranges, Fryers & Griddles
    KitchenAppliance(
        name = "4-Burner Gas Open Top Range",
        powerKw = 24.0,
        lengthMm = 700.0,
        depthMm = 850.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    ),
    KitchenAppliance(
        name = "6-Burner Gas Open Top Range",
        powerKw = 32.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    ),
    KitchenAppliance(
        name = "Solid Top Gas Range (Bullseye)",
        powerKw = 22.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.024
    ),
    KitchenAppliance(
        name = "Deep Fat Fryer (Twin Tank)",
        powerKw = 18.0,
        lengthMm = 700.0,
        depthMm = 850.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.028
    ),
    KitchenAppliance(
        name = "Tilting Bratt Pan (80L)",
        powerKw = 16.0,
        lengthMm = 900.0,
        depthMm = 900.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    ),
    KitchenAppliance(
        name = "Commercial Griddle / Plancha",
        powerKw = 14.0,
        lengthMm = 800.0,
        depthMm = 850.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025
    ),
    KitchenAppliance(
        name = "Pasta Boiler (Twin Basket)",
        powerKw = 12.0,
        lengthMm = 600.0,
        depthMm = 800.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.024,
        isSteamOrVapourOnly = true
    ),
    KitchenAppliance(
        name = "Salamander / Rise-and-Fall Grill",
        powerKw = 7.5,
        lengthMm = 700.0,
        depthMm = 550.0,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.ELECTRIC,
        dw172ExtractRateM3sPerKw = 0.026
    ),
    // DW172 Heavy — Chargrills & Wok Ranges
    KitchenAppliance(
        name = "Gas Chargrill / Lava Rock Broiler",
        powerKw = 24.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        duty = CookingDuty.HEAVY,
        category = Dw172EquipmentCategory.CHARGRILLS_WOKS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.036
    ),
    KitchenAppliance(
        name = "High-Output Wok Range (Single)",
        powerKw = 35.0,
        lengthMm = 900.0,
        depthMm = 950.0,
        duty = CookingDuty.HEAVY,
        category = Dw172EquipmentCategory.CHARGRILLS_WOKS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.035
    ),
    KitchenAppliance(
        name = "High-Output Wok Range (Twin)",
        powerKw = 68.0,
        lengthMm = 1500.0,
        depthMm = 950.0,
        duty = CookingDuty.HEAVY,
        category = Dw172EquipmentCategory.CHARGRILLS_WOKS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.035
    ),
    KitchenAppliance(
        name = "Commercial Rotisserie / Spit Roaster",
        powerKw = 20.0,
        lengthMm = 1000.0,
        depthMm = 850.0,
        duty = CookingDuty.HEAVY,
        category = Dw172EquipmentCategory.CHARGRILLS_WOKS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.032
    ),
    // DW172 Extra Heavy — Solid Fuel & Tandoor
    KitchenAppliance(
        name = "Charcoal / Josper Grill Oven",
        powerKw = 38.0,
        lengthMm = 950.0,
        depthMm = 900.0,
        duty = CookingDuty.EXTRA_HEAVY,
        category = Dw172EquipmentCategory.SOLID_FUEL,
        fuelType = FuelType.SOLID_FUEL,
        dw172ExtractRateM3sPerKw = 0.045
    ),
    KitchenAppliance(
        name = "Wood-Fired Open Hearth Grill",
        powerKw = 45.0,
        lengthMm = 1200.0,
        depthMm = 1000.0,
        duty = CookingDuty.EXTRA_HEAVY,
        category = Dw172EquipmentCategory.SOLID_FUEL,
        fuelType = FuelType.SOLID_FUEL,
        dw172ExtractRateM3sPerKw = 0.048
    ),
    KitchenAppliance(
        name = "Commercial Clay / Gas Tandoor Oven",
        powerKw = 26.0,
        lengthMm = 850.0,
        depthMm = 850.0,
        duty = CookingDuty.EXTRA_HEAVY,
        category = Dw172EquipmentCategory.SOLID_FUEL,
        fuelType = FuelType.SOLID_FUEL,
        dw172ExtractRateM3sPerKw = 0.042
    )
)

data class StandardCalculationResult(
    val standard: CalculationStandard,
    val flowM3PerHour: Double,
    val flowCfm: Double,
    val flowLitersPerSec: Double,
    val flowM3PerSec: Double,
    val faceVelocityMs: Double,
    val captureVelocityMs: Double,
    val ductVelocityMs: Double,
    val ductVelocityFpm: Double,
    val ductVelocityStatus: DuctVelocityStatus,
    val makeUpAirM3PerHour: Double,
    val makeUpAirCfm: Double,
    val canopyFaceAreaM2: Double,
    val openPerimeterM: Double,
    val openCurtainAreaM2: Double,
    val ductAreaM2: Double,
    val sensibleConvectiveKw: Double,
    val hydraulicDiameterM: Double,
    val governingBasis: String,
    val formulaBreakdown: List<String>,
    val complianceNotes: List<String>
)

data class FullCalculationBundle(
    val input: HoodCalculationInput,
    val effectiveInput: HoodCalculationInput,
    val primaryResult: StandardCalculationResult,
    val allStandardResults: List<StandardCalculationResult>,
    val hoodRecommendation: HoodRecommendation,
    val supplyAirResult: SupplyAirResult,
    val dcvResult: DcvCalculationResult,
    val contractorScopes: List<ContractorScopeItem>,
    val generalRegulatoryNotes: List<String> = emptyList(),
    val contractorDosAndDonts: List<ContractorDosAndDonts> = emptyList(),
    val hoodPressureDropPa: Int,
    val spigotSizing: SpigotSizingResult,
    val pcuResult: PcuSizingResult
)
