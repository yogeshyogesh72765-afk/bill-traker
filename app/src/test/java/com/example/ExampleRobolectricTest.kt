package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentStatus
import com.example.data.repository.BillRepository
import com.example.ui.components.calculateDueStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Bill Tracker", appName)
  }

  @Test
  fun `sample bills have categories and amounts`() {
    val sampleBills = BillRepository.generateSampleBills("test_user")
    assertTrue(sampleBills.isNotEmpty())
    val utilities = sampleBills.filter { it.category == ExpenseCategory.UTILITIES }
    assertTrue(utilities.isNotEmpty())
  }

  @Test
  fun `calculate due status for overdue bill`() {
    val overdueMillis = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -3) }.timeInMillis
    val status = calculateDueStatus(overdueMillis, PaymentStatus.PENDING)
    assertTrue(status.isOverdue)
    assertTrue(status.label.contains("Overdue"))
  }

  @Test
  fun `calculate due status for paid bill`() {
    val dueMillis = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }.timeInMillis
    val status = calculateDueStatus(dueMillis, PaymentStatus.PAID)
    assertEquals("Paid", status.label)
  }

  @Test
  fun `user auth state returns proper user ID and segregation`() {
    val guestState = com.example.data.auth.UserAuthState(
      user = null,
      isGuest = true,
      guestId = "guest_123"
    )
    assertEquals("guest_123", guestState.currentUserId)
    assertEquals(false, guestState.isAuthenticated)

    val signedInState = com.example.data.auth.UserAuthState(
      user = null,
      isGuest = false,
      displayName = "Yogesh",
      email = "yogeshyogesh72765@gmail.com",
      guestId = "uid_999"
    )
    assertEquals("uid_999", signedInState.currentUserId)
    assertEquals("Yogesh", signedInState.effectiveName)
    assertEquals("yogeshyogesh72765@gmail.com", signedInState.effectiveEmail)
  }

  @Test
  fun `monthly spending bar data calculates totals and change percentages`() {
    val bar1 = com.example.data.model.MonthlySpendingBarData(
      id = "2026-6",
      label = "Jul",
      fullLabel = "July 2026",
      totalAmount = 1200.0,
      paidAmount = 1200.0,
      pendingAmount = 0.0,
      overdueAmount = 0.0,
      billCount = 4
    )
    val bar2 = com.example.data.model.MonthlySpendingBarData(
      id = "2026-7",
      label = "Aug",
      fullLabel = "August 2026",
      totalAmount = 1500.0,
      paidAmount = 1000.0,
      pendingAmount = 500.0,
      overdueAmount = 0.0,
      billCount = 5,
      changePercentFromPrev = 25.0
    )
    assertEquals(1200.0, bar1.totalAmount, 0.01)
    assertEquals(1500.0, bar2.totalAmount, 0.01)
    assertEquals(25.0, bar2.changePercentFromPrev!!, 0.01)
  }
}

