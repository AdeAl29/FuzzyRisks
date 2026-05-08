package com.ade.fuzzyrisk.domain

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class RiskLevel(val label: String) {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi")
}

data class FuzzyResult(
    val riskLevel: RiskLevel,
    val zValue: Double,
    val fuzzification: String,
    val inference: String,
    val defuzzification: String
)

object FuzzyTsukamotoCalculator {
    fun calculate(sales: Int, stock: Int, demand: Int): FuzzyResult {
        val salesSets = memberships(sales.toDouble(), 50.0, 110.0, 180.0)
        val stockSets = memberships(stock.toDouble(), 30.0, 90.0, 160.0)
        val demandSets = memberships(demand.toDouble(), 60.0, 130.0, 220.0)
        val rules = mutableListOf<RuleResult>()

        for ((salesName, salesMu) in salesSets) {
            for ((stockName, stockMu) in stockSets) {
                for ((demandName, demandMu) in demandSets) {
                    val alpha = min(salesMu, min(stockMu, demandMu))
                    if (alpha > 0.0) {
                        val risk = inferRisk(salesName, stockName, demandName)
                        rules += RuleResult(salesName, stockName, demandName, risk, alpha, crispZ(risk, alpha))
                    }
                }
            }
        }

        val sumAlpha = rules.sumOf { it.alpha }
        val sumWeightedZ = rules.sumOf { it.alpha * it.z }
        val z = if (sumAlpha == 0.0) 50.0 else sumWeightedZ / sumAlpha
        val level = when {
            z < 40.0 -> RiskLevel.LOW
            z < 70.0 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }

        return FuzzyResult(
            riskLevel = level,
            zValue = z,
            fuzzification = buildFuzzification(salesSets, stockSets, demandSets),
            inference = buildInference(rules),
            defuzzification = buildDefuzzification(sumWeightedZ, sumAlpha, z)
        )
    }

    private fun memberships(value: Double, lowMax: Double, midPeak: Double, highMin: Double): Map<String, Double> {
        val low = when {
            value <= lowMax -> 1.0
            value >= midPeak -> 0.0
            else -> (midPeak - value) / (midPeak - lowMax)
        }
        val medium = when {
            value <= lowMax || value >= highMin -> 0.0
            value == midPeak -> 1.0
            value < midPeak -> (value - lowMax) / (midPeak - lowMax)
            else -> (highMin - value) / (highMin - midPeak)
        }
        val high = when {
            value <= midPeak -> 0.0
            value >= highMin -> 1.0
            else -> (value - midPeak) / (highMin - midPeak)
        }
        return mapOf(
            "Rendah" to low.coerce(),
            "Sedang" to medium.coerce(),
            "Tinggi" to high.coerce()
        )
    }

    private fun inferRisk(sales: String, stock: String, demand: String): RiskLevel {
        var score = 0
        score += when (sales) {
            "Rendah" -> 2
            "Sedang" -> 1
            else -> 0
        }
        score += when (stock) {
            "Tinggi" -> 2
            "Sedang" -> 1
            else -> 0
        }
        score += when (demand) {
            "Rendah" -> 2
            "Sedang" -> 1
            else -> 0
        }
        return when {
            score <= 2 -> RiskLevel.LOW
            score <= 4 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }
    }

    private fun crispZ(risk: RiskLevel, alpha: Double): Double {
        return when (risk) {
            RiskLevel.LOW -> 40.0 - (alpha * 20.0)
            RiskLevel.MEDIUM -> 40.0 + (alpha * 30.0)
            RiskLevel.HIGH -> 70.0 + (alpha * 30.0)
        }
    }

    private fun buildFuzzification(
        sales: Map<String, Double>,
        stock: Map<String, Double>,
        demand: Map<String, Double>
    ): String {
        return listOf(
            "Penjualan: ${formatSet(sales)}",
            "Stok: ${formatSet(stock)}",
            "Permintaan: ${formatSet(demand)}"
        ).joinToString("\n")
    }

    private fun buildInference(rules: List<RuleResult>): String {
        if (rules.isEmpty()) return "Tidak ada aturan aktif. Sistem menggunakan nilai risiko tengah."
        return rules.sortedByDescending { it.alpha }.mapIndexed { index, rule ->
            "R${index + 1}: IF Penjualan ${rule.sales} AND Stok ${rule.stock} AND Permintaan ${rule.demand} THEN Risiko ${rule.risk.label} | alpha=${format(rule.alpha)}, z=${format(rule.z)}"
        }.joinToString("\n")
    }

    private fun buildDefuzzification(sumWeightedZ: Double, sumAlpha: Double, z: Double): String {
        if (sumAlpha == 0.0) {
            return "Tidak ada alpha aktif.\nZ default = ${format(z)}"
        }
        return listOf(
            "Z = sum(alpha * z) / sum(alpha)",
            "sum(alpha * z) = ${format(sumWeightedZ)}",
            "sum(alpha) = ${format(sumAlpha)}",
            "Z = ${format(sumWeightedZ)} / ${format(sumAlpha)}",
            "Z = ${format(z)}"
        ).joinToString("\n")
    }

    private fun formatSet(values: Map<String, Double>): String {
        return values.entries.joinToString(", ") { "${it.key}=${format(it.value)}" }
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.2f", value)

    private fun Double.coerce(): Double = max(0.0, min(1.0, this))
}

private data class RuleResult(
    val sales: String,
    val stock: String,
    val demand: String,
    val risk: RiskLevel,
    val alpha: Double,
    val z: Double
)
