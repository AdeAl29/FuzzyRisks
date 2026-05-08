package com.ade.fuzzyrisk

import com.ade.fuzzyrisk.domain.FuzzyTsukamotoCalculator
import com.ade.fuzzyrisk.domain.RiskLevel
import org.junit.Test

import org.junit.Assert.*

class ExampleUnitTest {
    @Test
    fun calculate_highSalesLowStockHighDemand_returnsLowRisk() {
        val result = FuzzyTsukamotoCalculator.calculate(sales = 190, stock = 20, demand = 230)

        assertEquals(RiskLevel.LOW, result.riskLevel)
        assertTrue(result.zValue < 40.0)
        assertTrue(result.fuzzification.contains("Penjualan"))
        assertTrue(result.inference.contains("THEN Risiko Rendah"))
        assertTrue(result.defuzzification.contains("sum(alpha)"))
    }

    @Test
    fun calculate_lowSalesHighStockLowDemand_returnsHighRisk() {
        val result = FuzzyTsukamotoCalculator.calculate(sales = 40, stock = 170, demand = 50)

        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertTrue(result.zValue >= 70.0)
        assertTrue(result.inference.contains("THEN Risiko Tinggi"))
    }

    @Test
    fun calculate_middleValues_returnsMediumRisk() {
        val result = FuzzyTsukamotoCalculator.calculate(sales = 90, stock = 90, demand = 120)

        assertEquals(RiskLevel.MEDIUM, result.riskLevel)
        assertTrue(result.zValue in 40.0..70.0)
    }
}
