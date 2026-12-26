package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.analytics.AlertStatus
import com.example.domain.analytics.PredictionParameters
import com.example.domain.analytics.StockPredictionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("StockFlow", appName)
    }

    @Test
    fun `test Caso 1 Estable sin mermas Lentes Modelo 2387T`() {
        // I_0 = 40, S_safety = 10, L = 5 días, a = 1.2, b = 0, mu = 0
        // Expected: t_crit = 25.00 días, H = +20.00 días, Estado = Normal
        val params = PredictionParameters(
            initialStock = 40.0,
            safetyStock = 10.0,
            leadTimeDays = 5.0,
            baseSalesRate = 1.2,
            peakSalesAmplitude = 0.0,
            cyclePeriodDays = 7.0,
            defectRateMu = 0.0
        )
        val result = StockPredictionEngine.simulate(params)

        assertEquals(25.00, result.criticalTimeDays, 0.01)
        assertEquals(20.00, result.operationalMarginH, 0.01)
        assertEquals("Normal", result.alertTitle)
        assertEquals(AlertStatus.OPTIMAL, result.alertStatus)
    }

    @Test
    fun `test Caso 2 Con factor de merma Lentes Modelo 81760`() {
        // I_0 = 35, S_safety = 5, L = 10 días, a = 2.0, b = 0, mu = 0.01
        // Integral con factor integrante: I(t) = 235*e^(-0.01t) - 200
        // Expected: t_crit ≈ 13.66 días, H = +3.66 días, Estado = Normal
        val params = PredictionParameters(
            initialStock = 35.0,
            safetyStock = 5.0,
            leadTimeDays = 10.0,
            baseSalesRate = 2.0,
            peakSalesAmplitude = 0.0,
            cyclePeriodDays = 7.0,
            defectRateMu = 0.01
        )
        val result = StockPredictionEngine.simulate(params)

        assertEquals(13.66, result.criticalTimeDays, 0.02)
        assertEquals(3.66, result.operationalMarginH, 0.02)
        assertEquals("Normal", result.alertTitle)
        assertTrue(result.operationalMarginH > 0)
    }

    @Test
    fun `test Caso 3 Quiebre inminente de stock Lentes Modelo 1208`() {
        // I_0 = 30, S_safety = 5, L = 15 días, a = 2.5, b = 0, mu = 0
        // Expected: t_crit = 10.00 días, H = -5.00 días, Estado = ORDENAR YA
        val params = PredictionParameters(
            initialStock = 30.0,
            safetyStock = 5.0,
            leadTimeDays = 15.0,
            baseSalesRate = 2.5,
            peakSalesAmplitude = 0.0,
            cyclePeriodDays = 7.0,
            defectRateMu = 0.0
        )
        val result = StockPredictionEngine.simulate(params)

        assertEquals(10.00, result.criticalTimeDays, 0.01)
        assertEquals(-5.00, result.operationalMarginH, 0.01)
        assertEquals("ORDENAR YA", result.alertTitle)
        assertEquals(AlertStatus.CRITICAL, result.alertStatus)
    }

    @Test
    fun `test Turnover Ranking integral calculus ordering`() {
        val prod1 = com.example.data.model.Product(
            id = 1,
            sku = "LEN-2387T",
            name = "Lentes Modelo 2387T",
            category = "Óptica",
            color = "Negro",
            size = "Estándar",
            purchaseCost = 10.0,
            salePrice = 25.0,
            stockAvailable = 40,
            defectiveUnits = 0,
            safetyStock = 10.0,
            leadTimeDays = 5.0,
            baseSalesRate = 1.2,
            peakSalesAmplitude = 0.0,
            cycleDays = 7.0,
            defectRateMu = 0.0
        )
        val prod2 = com.example.data.model.Product(
            id = 2,
            sku = "LEN-81760",
            name = "Lentes Modelo 81760",
            category = "Óptica",
            color = "Carey",
            size = "Estándar",
            purchaseCost = 12.0,
            salePrice = 30.0,
            stockAvailable = 35,
            defectiveUnits = 1,
            safetyStock = 5.0,
            leadTimeDays = 10.0,
            baseSalesRate = 2.0,
            peakSalesAmplitude = 0.0,
            cycleDays = 7.0,
            defectRateMu = 0.01
        )
        val prod3 = com.example.data.model.Product(
            id = 3,
            sku = "LEN-1208",
            name = "Lentes Modelo 1208",
            category = "Óptica",
            color = "Dorado",
            size = "Estándar",
            purchaseCost = 15.0,
            salePrice = 35.0,
            stockAvailable = 30,
            defectiveUnits = 0,
            safetyStock = 5.0,
            leadTimeDays = 15.0,
            baseSalesRate = 2.5,
            peakSalesAmplitude = 0.0,
            cycleDays = 7.0,
            defectRateMu = 0.0
        )

        // For T = 30 days:
        // prod3 (v_base=2.5): integral = 2.5 * 30 = 75.0 units
        // prod2 (v_base=2.0): integral = 2.0 * 30 = 60.0 units
        // prod1 (v_base=1.2): integral = 1.2 * 30 = 36.0 units
        val ranking = StockPredictionEngine.calculateTurnoverRanking(listOf(prod1, prod2, prod3), 30.0)

        assertEquals(3, ranking.size)
        // Ordered descending
        assertEquals("LEN-1208", ranking[0].product.sku)
        assertEquals(75.0, ranking[0].accumulatedSalesIntegral, 0.01)
        assertEquals("Alta Rotación (Top)", ranking[0].turnoverCategory)

        assertEquals("LEN-81760", ranking[1].product.sku)
        assertEquals(60.0, ranking[1].accumulatedSalesIntegral, 0.01)

        assertEquals("LEN-2387T", ranking[2].product.sku)
        assertEquals(36.0, ranking[2].accumulatedSalesIntegral, 0.01)
        assertEquals("Bajo Rendimiento (Estancado)", ranking[2].turnoverCategory)
    }
}
