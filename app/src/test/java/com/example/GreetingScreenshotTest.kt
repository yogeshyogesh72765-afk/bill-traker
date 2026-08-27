package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.ChartDisplayMode
import com.example.data.model.MonthlySpendingBarData
import com.example.data.model.TimeRangeOption
import com.example.ui.components.MonthlyExpenseBarChart
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun bar_chart_screenshot() {
    val sampleTrends = listOf(
      MonthlySpendingBarData(id = "1", label = "Mar", fullLabel = "March 2026", totalAmount = 1100.0, paidAmount = 1100.0, pendingAmount = 0.0, overdueAmount = 0.0, billCount = 3),
      MonthlySpendingBarData(id = "2", label = "Apr", fullLabel = "April 2026", totalAmount = 1450.0, paidAmount = 1450.0, pendingAmount = 0.0, overdueAmount = 0.0, billCount = 4, changePercentFromPrev = 31.8),
      MonthlySpendingBarData(id = "3", label = "May", fullLabel = "May 2026", totalAmount = 1320.0, paidAmount = 1320.0, pendingAmount = 0.0, overdueAmount = 0.0, billCount = 3, changePercentFromPrev = -8.9),
      MonthlySpendingBarData(id = "4", label = "Jun", fullLabel = "June 2026", totalAmount = 1600.0, paidAmount = 1600.0, pendingAmount = 0.0, overdueAmount = 0.0, billCount = 5, changePercentFromPrev = 21.2),
      MonthlySpendingBarData(id = "5", label = "Jul", fullLabel = "July 2026", totalAmount = 1250.0, paidAmount = 1250.0, pendingAmount = 0.0, overdueAmount = 0.0, billCount = 4, changePercentFromPrev = -21.8),
      MonthlySpendingBarData(id = "6", label = "Aug", fullLabel = "August 2026", totalAmount = 1850.0, paidAmount = 1200.0, pendingAmount = 650.0, overdueAmount = 0.0, billCount = 6, isCurrentPeriod = true, changePercentFromPrev = 48.0)
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        MonthlyExpenseBarChart(
          trends = sampleTrends,
          selectedTimeRange = TimeRangeOption.LAST_6_MONTHS,
          onTimeRangeSelected = {},
          selectedDisplayMode = ChartDisplayMode.TOTAL,
          onDisplayModeSelected = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/bar_chart.png")
  }
}

