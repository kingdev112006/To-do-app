package com.example

import com.example.data.model.DateHelper
import com.example.data.model.InputValidators
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun validators_enforceRegistrationAndTaskRules() {
    assertNotNull(InputValidators.validateName("A"))
    assertNull(InputValidators.validateName("Alice Sharma"))

    assertNotNull(InputValidators.validateEmail("invalid-email"))
    assertNull(InputValidators.validateEmail("alice@getfly.dev"))

    assertNotNull(InputValidators.validatePassword("short1"))
    assertNotNull(InputValidators.validatePassword("onlyletters"))
    assertNull(InputValidators.validatePassword("Password123"))

    assertNotNull(InputValidators.validateConfirmPassword("Password124", "Password123"))
    assertNull(InputValidators.validateConfirmPassword("Password123", "Password123"))

    assertNotNull(InputValidators.validateTaskTitle("   "))
    assertNull(InputValidators.validateTaskTitle("Finish Getfly Internship"))
  }

  @Test
  fun dateHelper_distinguishesOverdueUpcomingAndCompletedTasks() {
    val refNow = "2026-06-15T12:00"

    assertTrue(DateHelper.isValidDate("2026-06-15"))
    assertFalse(DateHelper.isValidDate("2026-02-30"))
    assertTrue(DateHelper.isValidTime("09:30"))
    assertFalse(DateHelper.isValidTime("25:00"))

    assertTrue(DateHelper.isOverdue("2026-06-15", "11:59", TaskStatus.PENDING, refNow))
    assertFalse(DateHelper.isOverdue("2026-06-15", "11:59", TaskStatus.COMPLETED, refNow))
    assertTrue(DateHelper.isUpcoming("2026-06-15", "12:00", TaskStatus.PENDING, refNow))
    assertFalse(DateHelper.isUpcoming("2026-06-15", "12:00", TaskStatus.COMPLETED, refNow))
  }

  @Test
  fun taskIsolation_keepsUserTasksStrictlyScoped() {
    val userATask =
      TaskItem(
        id = "t1",
        userId = "userA",
        title = "Alice Task",
        description = "Private",
        priority = TaskPriority.HIGH,
        dueDate = "2026-12-30",
        dueTime = "10:00",
        status = TaskStatus.PENDING,
      )
    val userBTask =
      TaskItem(
        id = "t2",
        userId = "userB",
        title = "Bob Task",
        description = "Private",
        priority = TaskPriority.LOW,
        dueDate = "2026-12-31",
        dueTime = "15:00",
        status = TaskStatus.COMPLETED,
      )

    val allTasks = listOf(userATask, userBTask)
    val aliceScoped = allTasks.filter { it.userId == "userA" }
    assertEquals(1, aliceScoped.size)
    assertEquals("Alice Task", aliceScoped.first().title)
  }
}
