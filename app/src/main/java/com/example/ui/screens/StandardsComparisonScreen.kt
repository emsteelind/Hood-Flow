package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CalculationStandard
import com.example.ui.HoodCalculatorUiState
import com.example.ui.components.DuctVelocityStatusPill
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun StandardsComparisonScreen(
    uiState: HoodCalculatorUiState,
    onSelectStandard: (CalculationStandard) -> Unit,
    modifier: Modifier = Modifier
) {
    val results = uiState.bundle.allStandardResults
    val maxFlow = results.maxOfOrNull { it.flowM3PerHour }?.coerceAtLeast(1.0) ?: 1.0
    val activeStandard = uiState.input.selectedStandard
    val engColors = LocalEngineeringColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val effective = uiState.bundle.effectiveInput
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EngineeringSectionCard(
                    title = "5-Standard Cross-Check (${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m)",
                    icon = Icons.Outlined.CompareArrows
                ) {
                    Text(
                        text = "Side-by-side extraction flow rates in m³/h, CFM, and m/s velocities using identical hood geometry, cooking duty (${uiState.input.duty.shortLabel}), and duct sizing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        results.forEach { res ->
                            val ratio = (res.flowM3PerHour / maxFlow).toFloat().coerceIn(0.08f, 1f)
                            val isActive = res.standard == activeStandard
                            val barBrush = if (isActive) {
                                Brush.horizontalGradient(
                                    listOf(engColors.royalGold, MaterialTheme.colorScheme.secondary)
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        engColors.royalStart.copy(alpha = 0.78f),
                                        engColors.royalEnd.copy(alpha = 0.78f)
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isActive) "★ ${res.standard.shortName} (Active)" else res.standard.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${fmt0(res.flowM3PerHour)} m³/h • ${fmt0(res.flowCfm)} CFM • ${fmt2(res.ductVelocityMs)} m/s",
                                        style = MonoMetricStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(barBrush)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(results, key = { it.standard.name }) { res ->
                val isActive = res.standard == activeStandard
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) {
                            engColors.royalGoldSoft.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${res.standard.shortName} — ${res.standard.editionLabel}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${res.standard.fullTitle} (${res.standard.region})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DuctVelocityStatusPill(status = res.ductVelocityStatus)
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactMetricChip(
                                label = "FLOW (m³/h)",
                                value = "${fmt0(res.flowM3PerHour)} m³/h",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = "FLOW (CFM)",
                                value = "${fmt0(res.flowCfm)} CFM",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = "FACE / DUCT",
                                value = "${fmt2(res.faceVelocityMs)} / ${fmt2(res.ductVelocityMs)} m/s",
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Governing: ${res.governingBasis}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = res.standard.formulaSummary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))

                        if (isActive) {
                            OutlinedButton(
                                onClick = { onSelectStandard(res.standard) },
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Active Primary Standard")
                            }
                        } else {
                            Button(
                                onClick = { onSelectStandard(res.standard) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("select_compare_${res.standard.name.lowercase()}")
                            ) {
                                Text("Use ${res.standard.shortName} & View Calculator")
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
private fun CompactMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
