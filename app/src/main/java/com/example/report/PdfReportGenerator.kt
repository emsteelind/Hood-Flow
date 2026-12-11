package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.FullCalculationBundle
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun createShareablePdfFile(context: Context, bundle: FullCalculationBundle): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "POS01" }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(reportsDir, "HoodFlow_${safePos}_$timestamp.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(bundle, out)
        }
        return file
    }

    fun writePdfToUri(context: Context, uri: Uri, bundle: FullCalculationBundle) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writePdfToStream(bundle, out)
        } ?: error("Unable to open output stream for selected PDF destination.")
    }

    fun buildShareIntent(context: Context, pdfFile: File, bundle: FullCalculationBundle): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val primary = bundle.primaryResult
        val supply = bundle.supplyAirResult
        val dcv = bundle.dcvResult
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val summaryText = buildString {
            appendLine("Kitchen Hood Extraction Report — ${bundle.input.projectName}")
            appendLine("$CREATOR_BETA_LABEL | Position: ${bundle.input.hoodPositionNumber} | Tag: ${bundle.input.hoodTag}")
            appendLine("Engineer: ${bundle.input.engineerName.ifBlank { "—" }} | Client: ${bundle.input.clientName.ifBlank { "—" }}")
            appendLine("Standard: ${primary.standard.fullTitle} (${primary.standard.editionLabel})")
            appendLine("Hood Type: ${bundle.effectiveInput.hoodType.label} | Treatment: ${bundle.effectiveInput.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)")
            appendLine("Extraction Flow: ${fmt0(primary.flowM3PerHour)} m³/h | ${fmt0(primary.flowCfm)} CFM | ${fmt0(primary.flowLitersPerSec)} L/s")
            appendLine("Velocities: Face ${fmt2(primary.faceVelocityMs)} m/s | Capture ${fmt2(primary.captureVelocityMs)} m/s | Duct ${fmt2(primary.ductVelocityMs)} m/s")
            appendLine("Exhaust Spigots: ${spigots.exhaustSpigotCount}× Ø${spigots.exhaustCircularDiameterMm} mm / ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm (Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s, Max Main ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)")
            appendLine("Supply Spigots: ${spigots.supplySpigotCount}× Ø${spigots.supplyCircularDiameterMm} mm / ${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm} mm (Opt ${fmt1(spigots.optimumSupplySpigotVelocityMs)} m/s, Max Main ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s)")
            appendLine("Supply Air (${supply.kitchenLayout.shortLabel}): ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM)")
            if (supply.supplyThroughHood) {
                appendLine("Hood-Integrated Supply: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s)")
            }
            if (dcv.enabled) {
                appendLine("DCV: ${dcv.technology.shortLabel} | Idle ${fmt0(dcv.idleFlowM3h)} m³/h (${dcv.turndownPercent}%) | ~${dcv.estimatedFanEnergySavingsPercent}% fan savings")
            }
            appendLine("PCU (${pcu.numberOfHoodsConnected} Hoods): ${fmt0(pcu.totalExtractionFlowM3h)} m³/h | ESP ${pcu.externalStaticPressurePa} Pa | TSP ${pcu.totalStaticPressurePa} Pa | Size ${pcu.cabinetLengthMm}×${pcu.cabinetWidthMm}×${pcu.cabinetHeightMm} mm")
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HoodFlow Report: ${bundle.input.projectName} (${bundle.input.hoodPositionNumber})")
            putExtra(Intent.EXTRA_TEXT, "$summaryText\n${GENERAL_REPORT_NOTES.joinToString(" ")}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun printPdfReport(context: Context, pdfFile: File, bundle: FullCalculationBundle) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "HoodFlow_${bundle.input.hoodPositionNumber.ifBlank { "Report" }}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun suggestedFileName(bundle: FullCalculationBundle): String {
        val safeProject = bundle.input.projectName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(20).ifBlank { "Kitchen" }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").take(12).ifBlank { "POS01" }
        return "HoodFlow_${safeProject}_${safePos}.pdf"
    }

    fun writePdfToStream(bundle: FullCalculationBundle, outputStream: OutputStream) {
        val document = PdfDocument()
        val input = bundle.input
        val effective = bundle.effectiveInput
        val primary = bundle.primaryResult
        val supply = bundle.supplyAirResult
        val dcv = bundle.dcvResult
        val rec = bundle.hoodRecommendation
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F2942") }
        val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0284C7") }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subSectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bigMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 15.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val statusColor = when (primary.ductVelocityStatus) {
            DuctVelocityStatus.OPTIMAL -> Color.parseColor("#059669")
            DuctVelocityStatus.LOW_GREASE_TRANSPORT, DuctVelocityStatus.HIGH_VELOCITY -> Color.parseColor("#D97706")
            DuctVelocityStatus.FAIL_NFPA_MIN -> Color.parseColor("#DC2626")
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, borderPaint)
            c.drawText(
                "HoodFlow Engineering Report (Beta) • $CREATOR_BETA_LABEL • Verify static pressure & local AHJ",
                MARGIN_X,
                PAGE_HEIGHT - 22f,
                labelPaint
            )
            c.drawText("Page $pNum", PAGE_WIDTH - MARGIN_X - 34f, PAGE_HEIGHT - 22f, labelPaint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 48f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 36f
            }
        }

        fun drawWrappedLines(text: String, paint: Paint, indentX: Float = MARGIN_X + 6f, lineHeight: Float = 12f) {
            val wrapped = wrapText(text, paint, CONTENT_WIDTH - (indentX - MARGIN_X) - 4f)
            ensureSpace(wrapped.size * lineHeight + 4f)
            wrapped.forEach { line ->
                canvas.drawText(line, indentX, y, paint)
                y += lineHeight
            }
        }

        // Top Header Band
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, navyPaint)
        canvas.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 88f, cyanPaint)
        canvas.drawText("KITCHEN HOOD EXTRACTION, SUPPLY & DCV REPORT", MARGIN_X, 27f, titlePaint)
        canvas.drawText(
            "Method: ${primary.standard.fullTitle} (${primary.standard.editionLabel})  |  $CREATOR_BETA_LABEL",
            MARGIN_X,
            44f,
            headerSubPaint
        )
        canvas.drawText(
            "Project: ${input.projectName.ifBlank { "Untitled" }}  |  Position: ${input.hoodPositionNumber.ifBlank { "POS-01" }}  |  Tag: ${input.hoodTag.ifBlank { "KH-01" }}",
            MARGIN_X,
            59f,
            headerSubPaint
        )
        canvas.drawText(
            "Engineer: ${input.engineerName.ifBlank { "—" }}  |  Client: ${input.clientName.ifBlank { "—" }}  |  $dateStr",
            MARGIN_X,
            74f,
            headerSubPaint
        )
        y = 104f

        // Primary Output Hero Metrics Box
        val heroRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 106f)
        canvas.drawRoundRect(heroRect, 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(heroRect, 6f, 6f, borderPaint)

        val colW = CONTENT_WIDTH / 3f
        canvas.drawText("EXTRACTION FLOW (m³/h)", MARGIN_X + 12f, y + 20f, labelPaint)
        canvas.drawText("${fmt0(primary.flowM3PerHour)} m³/h", MARGIN_X + 12f, y + 40f, bigMetricPaint)
        canvas.drawText("${fmt0(primary.flowLitersPerSec)} L/s  (${fmt2(primary.flowM3PerSec)} m³/s)", MARGIN_X + 12f, y + 56f, bodyPaint)

        val c2X = MARGIN_X + colW + 10f
        canvas.drawText("EXTRACTION FLOW (CFM)", c2X, y + 20f, labelPaint)
        canvas.drawText("${fmt0(primary.flowCfm)} CFM", c2X, y + 40f, bigMetricPaint)
        canvas.drawText("Supply (${fmt0(input.makeUpAirRatio * 100)}%): ${fmt0(supply.mechanicalSupplyCfm)} CFM", c2X, y + 56f, bodyPaint)

        val c3X = MARGIN_X + colW * 2f + 10f
        canvas.drawText("DESIGN VELOCITIES (m/s)", c3X, y + 20f, labelPaint)
        canvas.drawText("${fmt2(primary.ductVelocityMs)} m/s Duct", c3X, y + 40f, bigMetricPaint)
        canvas.drawText("Face: ${fmt2(primary.faceVelocityMs)} m/s | Cap: ${fmt2(primary.captureVelocityMs)} m/s", c3X, y + 56f, bodyPaint)

        canvas.drawLine(MARGIN_X + 10f, y + 68f, PAGE_WIDTH - MARGIN_X - 10f, y + 68f, borderPaint)
        canvas.drawText("Governing Basis: ${primary.governingBasis}", MARGIN_X + 12f, y + 84f, valuePaint)
        canvas.drawText(
            "Duct Status (${fmt0(primary.ductVelocityFpm)} fpm): ${primary.ductVelocityStatus.label}",
            MARGIN_X + 12f,
            y + 98f,
            statusPaint
        )
        y += 120f

        // Section 1: Input Parameters Table
        ensureSpace(165f)
        canvas.drawText("1. HOOD GEOMETRY, POSITION & COOKING DUTY", MARGIN_X, y, sectionPaint)
        y += 8f
        val ductSpec = when (input.ductShape) {
            DuctShape.RECTANGULAR -> "${fmt0(input.ductWidthMm)} × ${fmt0(input.ductHeightMm)} mm Rect (${fmt3(primary.ductAreaM2)} m²)"
            DuctShape.CIRCULAR -> "Ø ${fmt0(input.ductDiameterMm)} mm Round (${fmt3(primary.ductAreaM2)} m²)"
        }
        val paramRows = listOf(
            "Hood Position & Tag" to "${input.hoodPositionNumber.ifBlank { "POS-01" }}  |  Tag: ${input.hoodTag.ifBlank { "KH-01" }}",
            "Selected Canopy Type" to input.hoodType.label,
            "Treatment & Hood ΔP" to if (effective.hoodType == HoodType.CONDENSATE_HOOD) {
                "Type II Condensate Hood (${bundle.hoodPressureDropPa} Pa)"
            } else {
                "${effective.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)"
            },
            "Suggested Hood Type" to "${rec.suggestedHoodType.label} (${rec.recommendedOverhangMm} mm DW172 overhang)",
            "Equipment Footprint" to "${fmt0(rec.totalEquipmentLengthMm)} mm × ${fmt0(rec.maxEquipmentDepthMm)} mm",
            "Hood Dimensions (L × W)" to "${fmt2(effective.hoodLengthM)} m × ${fmt2(effective.hoodDepthM)} m (${fmt2(primary.canopyFaceAreaM2)} m²)${if (input.autoSizeHoodFromEquipment) " [Auto]" else ""}",
            "Clearance H / Overhang" to if (effective.hoodType == HoodType.VENTILATED_CEILING) {
                "Ceiling ${fmt2(effective.ventilatedCeilingHeightM)} m (H=${fmt2(effective.clearanceHeightM)} m)  |  ${fmt0(effective.overhangM * 1000)} mm"
            } else {
                "${fmt2(effective.clearanceHeightM)} m clearance  |  ${fmt0(effective.overhangM * 1000)} mm overhang"
            },
            "Open Perimeter / Curtain" to "${fmt2(primary.openPerimeterM)} m  |  Area: ${fmt2(primary.openCurtainAreaM2)} m²",
            "Cooking Duty & Fuel" to "${input.duty.label} • ${input.fuelType.label}",
            "Connected Thermal Load" to "${fmt1(input.effectiveConnectedKw)} kW (φ = ${fmt2(input.simultaneityFactor)}, Q_c = ${fmt1(primary.sensibleConvectiveKw)} kW)",
            "Exhaust Duct Sizing" to ductSpec
        )
        val tableTop = y
        val rowH = 15.5f
        val tableBottom = tableTop + paramRows.size * rowH + 6f
        canvas.drawRect(MARGIN_X, tableTop, PAGE_WIDTH - MARGIN_X, tableBottom, whitePaint)
        canvas.drawRect(MARGIN_X, tableTop, PAGE_WIDTH - MARGIN_X, tableBottom, borderPaint)
        paramRows.forEachIndexed { idx, (k, v) ->
            val ry = tableTop + 12.5f + idx * rowH
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X + 1f, ry - 10.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4f, cardBgPaint)
            }
            canvas.drawText(k, MARGIN_X + 8f, ry, labelPaint)
            canvas.drawText(v, MARGIN_X + 160f, ry, valuePaint)
        }
        y = tableBottom + 16f

        // Section 2: Supply Air Details (BOH vs Open Kitchen)
        ensureSpace(95f)
        canvas.drawText("2. KITCHEN SUPPLY AIR DETAILS (${supply.kitchenLayout.shortLabel.uppercase(Locale.US)})", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines("• Kitchen Layout: ${supply.kitchenLayout.label} | Target Pressure: ${supply.targetNegativePressurePa}", valuePaint)
        drawWrappedLines("• Mechanical Supply (${fmt0(input.makeUpAirRatio * 100)}%): ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM / ${fmt0(supply.mechanicalSupplyLs)} L/s)", bodyPaint)
        drawWrappedLines("• Transfer / Infiltration Balance: ${fmt0(supply.transferAirM3h)} m³/h (${fmt0(supply.transferAirCfm)} CFM) | Supply Temp: ${supply.designTempC}", bodyPaint)
        drawWrappedLines("• Delivery Method: ${supply.deliveryMethod.label} (Max Diffuser Terminal Vel: ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s, Supply Duct Area ~${fmt3(supply.recommendedSupplyDuctAreaM2)} m²)", bodyPaint)
        if (supply.supplyThroughHood) {
            drawWrappedLines("• Supply Air Provided Through Hood: YES — Optimum Hood-Integrated Supply: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM / ${fmt0(supply.hoodIntegratedSupplyLs)} L/s @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s, ${supply.hoodIntegratedSupplySharePct}% share); Room Diffuser Balance: ${fmt0(supply.roomDiffuserRemainingSupplyM3h)} m³/h (${fmt0(supply.roomDiffuserRemainingSupplyCfm)} CFM).", valuePaint)
        } else {
            drawWrappedLines("• Supply Air Provided Through Hood: NO (100% of mechanical supply via room diffusers).", bodyPaint)
        }
        supply.supplyNotes.forEach { note ->
            drawWrappedLines("  - $note", bodyPaint)
        }
        y += 8f

        // Section 2B: Spigot Sizing & Main Duct Velocity Cross-Check
        ensureSpace(95f)
        canvas.drawText("2B. SPIGOT SIZES (CIRCULAR / RECTANGULAR), VELOCITIES & HOOD CROSS-CHECK", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines(
            "• Exhaust Spigots (${spigots.exhaustSpigotCount}× @ ${fmt0(spigots.exhaustFlowPerSpigotM3h)} m³/h ea): Circular Ø${spigots.exhaustCircularDiameterMm} mm (${fmt2(spigots.exhaustCircularVelocityMs)} m/s)  |  Rectangular ${spigots.exhaustRectWidthMm} × ${spigots.exhaustRectHeightMm} mm (${fmt2(spigots.exhaustRectVelocityMs)} m/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Exhaust Velocity Limits: Optimum Spigot = ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s  |  Max Suggested Main Exhaust Duct = ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s  |  Hood Dimension Fit: ${if (spigots.exhaustHoodDimensionFitOk) "PASS" else "CHECK PLENUM"}",
            bodyPaint
        )
        drawWrappedLines("  - ${spigots.exhaustCrossCheckNote}", bodyPaint)
        drawWrappedLines(
            "• Supply Spigots (${spigots.supplySpigotCount}× — ${spigots.supplySpigotSourceLabel}): Circular Ø${spigots.supplyCircularDiameterMm} mm (${fmt2(spigots.supplyCircularVelocityMs)} m/s)  |  Rectangular ${spigots.supplyRectWidthMm} × ${spigots.supplyRectHeightMm} mm (${fmt2(spigots.supplyRectVelocityMs)} m/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Supply Velocity Limits: Optimum Spigot = ${fmt1(spigots.optimumSupplySpigotVelocityMs)} m/s  |  Max Suggested Main Supply Duct = ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s  |  Hood Dimension Fit: ${if (spigots.supplyHoodDimensionFitOk) "PASS" else "CHECK PLENUM"}",
            bodyPaint
        )
        drawWrappedLines("  - ${spigots.supplyCrossCheckNote}", bodyPaint)
        y += 8f

        // Section 2C: Kitchen Extraction Pollution Control Unit (PCU) Selector & Sizer
        ensureSpace(115f)
        canvas.drawText("2C. KITCHEN EXTRACTION POLLUTION CONTROL UNIT (PCU) SELECTOR & SIZER", MARGIN_X, y, sectionPaint)
        y += 14f
        val pcuIn = input.pcuInput
        drawWrappedLines(
            "• Connected Hoods: ${pcu.numberOfHoodsConnected}  |  Total Extraction Flow: ${fmt0(pcu.totalExtractionFlowM3h)} m³/h (${fmt0(pcu.totalExtractionFlowCfm)} CFM / ${fmt0(pcu.totalExtractionFlowLs)} L/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Static Pressures: Hood ΔP = ${pcu.hoodPressureDropPa} Pa + External Duct/Discharge = ${pcu.ductworkAndDischargeLossPa} Pa → Fan External Static Pressure (ESP) = ${pcu.externalStaticPressurePa} Pa | PCU Internal ΔP = ${pcu.pcuInternalStaticPressurePa} Pa → Fan Total Static Pressure (TSP) = ${pcu.totalStaticPressurePa} Pa",
            valuePaint
        )
        drawWrappedLines(
            "• Selected Modules: Pre-Filter=${pcuIn.preFilter.label} | Bag Filter=${if (pcuIn.bagFilterEnabled) "YES (180 Pa)" else "NO"} | UVC=${if (pcuIn.uvcFilterEnabled) "YES (45 Pa)" else "NO"} | ESP=${if (pcuIn.espEnabled) "YES (130 Pa)" else "NO"} | HEPA=${if (pcuIn.hepaFilterEnabled) "YES (260 Pa)" else "NO"} | Carbon=${pcuIn.carbonFilter.label}",
            bodyPaint
        )
        drawWrappedLines(
            "• Fan & Drive: ${if (pcuIn.fanEnabled) "${pcuIn.fanType.label} — Shaft ${fmt1(pcu.estimatedShaftPowerKw)} kW, Motor ${fmt1(pcu.recommendedMotorKw)} kW" else "Fan Omitted"} | VFD: ${if (pcuIn.fanEnabled && pcuIn.vfdEnabled) "YES (${fmt1(pcu.recommendedVfdKw)} kW)" else "NO"}",
            bodyPaint
        )
        drawWrappedLines(
            "• PCU Cabinet & Grid: ${pcu.cabinetLengthMm} × ${pcu.cabinetWidthMm} × ${pcu.cabinetHeightMm} mm (L×W×H) | ${pcu.gridColumns}W×${pcu.gridRows}H (${pcu.filterCellCount} × 610×610 mm cells @ ${fmt2(pcu.pcuFaceVelocityMs)} m/s) | Discharge Spigot: Ø${pcu.spigotDiameterMm} mm",
            bodyPaint
        )
        pcu.stageBreakdown.forEach { st ->
            drawWrappedLines("  - ${st.stageName} [${st.sectionLengthMm} mm]: ${st.pressureDropPa} Pa", monoPaint)
        }
        pcu.pcuComplianceNotes.forEach { note ->
            drawWrappedLines("  • $note", bodyPaint)
        }
        y += 8f

        // Section 3: DCV Demand Control Ventilation Provision
        ensureSpace(75f)
        canvas.drawText("3. DCV (DEMAND CONTROL VENTILATION) PROVISION", MARGIN_X, y, sectionPaint)
        y += 14f
        if (dcv.enabled) {
            drawWrappedLines("• Status: ENABLED | Technology: ${dcv.technology.label}", valuePaint)
            drawWrappedLines("• Design Peak Flow: ${fmt0(dcv.designFlowM3h)} m³/h (${fmt0(dcv.designFlowCfm)} CFM) | Idle Turndown (${dcv.turndownPercent}%): ${fmt0(dcv.idleFlowM3h)} m³/h (${fmt0(dcv.idleFlowCfm)} CFM)", bodyPaint)
            drawWrappedLines("• Idle Velocities: Duct ${fmt2(dcv.idleDuctVelocityMs)} m/s (${if (dcv.idleMeetsNfpaMinDuct) "NFPA 96 Compliant ≥ 2.54 m/s" else "BELOW 2.54 m/s MIN"}) | Face ${fmt2(dcv.idleFaceVelocityMs)} m/s | Est. Fan Energy Savings: ~${dcv.estimatedFanEnergySavingsPercent}%", bodyPaint)
            dcv.controlRequirements.forEach { req ->
                drawWrappedLines("  - $req", bodyPaint)
            }
        } else {
            drawWrappedLines("• Status: DISABLED (Constant Volume 100% continuous fan operation).", bodyPaint)
        }
        y += 8f

        // Section 4: DW172 Appliance Schedule & Hood Suggestion Rationale
        ensureSpace(60f)
        canvas.drawText("4. DW172 APPLIANCE SCHEDULE & RECOMMENDED HOOD TYPE", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines("• Recommended Canopy: ${rec.canopyClassTitle}", valuePaint)
        drawWrappedLines("• Filtration & Overhang: ${rec.filtrationSpec} (${rec.recommendedOverhangMm} mm min overhang)", bodyPaint)
        drawWrappedLines("• Selection Rationale: ${rec.rationale}", bodyPaint)
        if (input.useApplianceSchedule && input.appliances.isNotEmpty()) {
            input.appliances.forEach { app ->
                drawWrappedLines(
                    "  • ${app.quantity}× ${app.name} [${app.fuelType.shortLabel}, ${fmt0(app.lengthMm)}×${fmt0(app.depthMm)} mm] — ${fmt1(app.powerKw)} kW ea (${fmt1(app.powerKw * app.quantity)} kW)",
                    bodyPaint
                )
            }
        }
        y += 8f

        // Section 5: Active Standard Formula Trace
        ensureSpace(65f)
        canvas.drawText("5. CALCULATION TRACE — ${primary.standard.shortName}", MARGIN_X, y, sectionPaint)
        y += 14f
        primary.formulaBreakdown.forEach { step ->
            drawWrappedLines(step, monoPaint)
        }
        if (input.projectNotes.isNotBlank()) {
            drawWrappedLines("Project Note: ${input.projectNotes}", bodyPaint)
        }
        y += 8f

        // Section 6: All-5-Standards Matrix
        ensureSpace(125f)
        canvas.drawText("6. ALL-STANDARDS COMPARISON MATRIX", MARGIN_X, y, sectionPaint)
        y += 10f
        val matrixTop = y
        val mRowH = 17f
        val matrixBottom = matrixTop + (bundle.allStandardResults.size + 1) * mRowH + 4f
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixBottom, whitePaint)
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixBottom, borderPaint)
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixTop + mRowH, navyPaint)

        val colX = listOf(MARGIN_X + 8f, MARGIN_X + 120f, MARGIN_X + 200f, MARGIN_X + 270f, MARGIN_X + 345f, MARGIN_X + 425f)
        val headerTextPaint = Paint(labelPaint).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Standard", colX[0], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Flow (m³/h)", colX[1], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Flow (CFM)", colX[2], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Face (m/s)", colX[3], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Duct (m/s)", colX[4], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Supply (m³/h)", colX[5], matrixTop + 12f, headerTextPaint)

        bundle.allStandardResults.forEachIndexed { idx, res ->
            val ry = matrixTop + mRowH + 12.5f + idx * mRowH
            if (res.standard == primary.standard) {
                val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
                canvas.drawRect(MARGIN_X + 1f, ry - 11.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, hlPaint)
            } else if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X + 1f, ry - 11.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, cardBgPaint)
            }
            val rowPaint = if (res.standard == primary.standard) valuePaint else bodyPaint
            val tag = if (res.standard == primary.standard) "${res.standard.shortName} ★" else res.standard.shortName
            canvas.drawText(tag, colX[0], ry, rowPaint)
            canvas.drawText(fmt0(res.flowM3PerHour), colX[1], ry, rowPaint)
            canvas.drawText(fmt0(res.flowCfm), colX[2], ry, rowPaint)
            canvas.drawText(fmt2(res.faceVelocityMs), colX[3], ry, rowPaint)
            canvas.drawText(fmt2(res.ductVelocityMs), colX[4], ry, rowPaint)
            canvas.drawText(fmt0(res.makeUpAirM3PerHour), colX[5], ry, rowPaint)
        }
        y = matrixBottom + 16f

        // Section 7: Detailed Scope of Works by Contractor
        ensureSpace(70f)
        canvas.drawText("7. MULTI-TRADE SCOPE OF WORKS & DCV RESPONSIBILITIES", MARGIN_X, y, sectionPaint)
        y += 14f
        bundle.contractorScopes.forEach { scope ->
            ensureSpace(44f)
            canvas.drawText("${scope.tradeTitle} [${scope.tradeCode}]", MARGIN_X + 4f, y, subSectionPaint)
            y += 12f
            drawWrappedLines(scope.summary, valuePaint, MARGIN_X + 6f)
            scope.responsibilities.forEachIndexed { i, item ->
                drawWrappedLines("${i + 1}. $item", bodyPaint, MARGIN_X + 10f)
            }
            y += 6f
        }

        // Section 8: General Regulatory Notes for All Contractors
        ensureSpace(75f)
        canvas.drawText("8. GENERAL REGULATORY NOTES (DW172, ASHRAE, ASTM, NFPA 96, UL, NSF, IMC)", MARGIN_X, y, sectionPaint)
        y += 13f
        bundle.generalRegulatoryNotes.forEachIndexed { idx, note ->
            drawWrappedLines("${idx + 1}. $note", bodyPaint, MARGIN_X + 6f)
            y += 2f
        }
        y += 6f

        // Section 9: Multi-Trade Contractor Do's & Don'ts
        ensureSpace(75f)
        val doPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#047857")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dontPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#B91C1C")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("9. CONTRACTOR DO'S & DON'TS BY TRADE (DW172 / ASHRAE / ASTM / NFPA / UL / NSF / IMC)", MARGIN_X, y, sectionPaint)
        y += 14f
        bundle.contractorDosAndDonts.forEach { guide ->
            ensureSpace(54f)
            canvas.drawText("${guide.tradeTitle} [${guide.tradeCode}] — ${guide.governingStandards}", MARGIN_X + 4f, y, subSectionPaint)
            y += 12f
            guide.dos.forEach { item ->
                drawWrappedLines("✓ $item", doPaint, MARGIN_X + 10f)
            }
            guide.donts.forEach { item ->
                drawWrappedLines("✗ $item", dontPaint, MARGIN_X + 10f)
            }
            y += 6f
        }

        // Section 10: General Disclaimer, Creator Safety & Mandatory Report Notes
        y += 4f
        ensureSpace(95f)
        canvas.drawText("10. GENERAL DISCLAIMER, CREATOR SAFETY & MANDATORY NOTES", MARGIN_X, y, sectionPaint)
        y += 13f
        drawWrappedLines(CREATOR_SAFETY_DISCLAIMER, valuePaint, MARGIN_X + 4f)
        y += 4f
        GENERAL_REPORT_NOTES.forEach { note ->
            drawWrappedLines("• $note", bodyPaint, MARGIN_X + 6f)
            y += 2f
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        document.writeTo(outputStream)
        document.close()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = StringBuilder(test)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
}
