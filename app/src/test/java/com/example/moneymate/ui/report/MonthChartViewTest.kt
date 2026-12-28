package com.example.moneymate.ui.report

import com.example.moneymate.util.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthChartViewTest {

    @Test
    fun axisEndsAtACleanNumberAboveTheLargestBar() {
        assertEquals(10L, MonthChartView.axisMax(0))
        assertEquals(40_000L, MonthChartView.axisMax(37_000))
        assertEquals(1_000_000L, MonthChartView.axisMax(1_000_000))
        assertEquals(2_000_000L, MonthChartView.axisMax(1_000_001))
        assertEquals(Money.MAX, MonthChartView.axisMax(Money.MAX))
        assertEquals(10_000_000_000_000L, MonthChartView.axisMax(9_999_999_999_999))
    }
}
