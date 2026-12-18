package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SessionManager
import com.example.data.model.BackendMode
import com.example.data.model.DateHelper
import com.example.data.model.InputValidators
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.remote.RetrofitClient
import com.example.data.repository.RepoResult
import com.example.data.repository.TodoRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("Requires network access for Robolectric MavenArtifactFetcher to download SDK 36 JAR")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase
  private lateinit var repo: TodoRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val session = SessionManager(context)
    val api = RetrofitClient.create({ null }, { RetrofitClient.DEFAULT_BASE_URL })
    repo = TodoRepository(api, db.userDao(), db.taskDao(), session)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `validators and date helper classify tasks accurately`() {
    assertNull(InputValidators.validateEmail("alice@getfly.dev"))
    assertNotNull(InputValidators.validateEmail("bad-email"))
    assertNotNull(InputValidators.validatePassword("weak"))
    assertNull(InputValidators.validatePassword("StrongPass1"))

    assertTrue(
      DateHelper.isOverdue("2025-01-01", "09:00", TaskStatus.PENDING, "2026-01-01T10:00")
    )
    assertFalse(
      DateHelper.isOverdue("2025-01-01", "09:00", TaskStatus.COMPLETED, "2026-01-01T10:00")
    )
    assertTrue(
      DateHelper.isUpcoming("2026-05-01", "10:00", TaskStatus.PENDING, "2026-01-01T10:00")
    )
  }

  @Test
  fun `multi-user privacy isolation prevents cross-user task access`() = runTest {
    repo.setBackendSettings(BackendMode.LOCAL_SANDBOX, RetrofitClient.DEFAULT_BASE_URL)

    // Register User A & create task
    val regA = repo.register("Alice", "alice@test.dev", "Password1", "Password1")
    assertTrue(regA is RepoResult.Success)
    val createA =
      repo.createTask(
        "Alice Private Task",
        "Secret notes",
        TaskPriority.HIGH,
        "2099-12-31",
        "12:00",
        TaskStatus.PENDING,
      )
    assertTrue(createA is RepoResult.Success)
    val aliceTask = (createA as RepoResult.Success).data

    // Logout User A, Register User B & create task
    repo.logout()
    val regB = repo.register("Bob", "bob@test.dev", "Password2", "Password2")
    assertTrue(regB is RepoResult.Success)
    val createB =
      repo.createTask(
        "Bob Private Task",
        "Bob secret",
        TaskPriority.LOW,
        "2020-01-01",
        "08:00",
        TaskStatus.PENDING,
      )
    assertTrue(createB is RepoResult.Success)

    // Verify User B sees ONLY Bob's task
    val bobList = repo.fetchTasks(category = TaskCategory.ALL)
    assertTrue(bobList is RepoResult.Success)
    val bobTasks = (bobList as RepoResult.Success).data.tasks
    assertEquals(1, bobTasks.size)
    assertEquals("Bob Private Task", bobTasks[0].title)

    // Verify User B cannot edit, toggle, or delete Alice's task
    val bobEditAlice =
      repo.updateTask(
        aliceTask.id,
        "Tampered",
        "",
        TaskPriority.LOW,
        "2099-01-01",
        "09:00",
        TaskStatus.PENDING,
      )
    assertTrue(bobEditAlice is RepoResult.Error)

    val bobToggleAlice = repo.toggleTaskStatus(aliceTask)
    assertTrue(bobToggleAlice is RepoResult.Error)

    val bobDeleteAlice = repo.deleteTask(aliceTask.id)
    assertTrue(bobDeleteAlice is RepoResult.Error)

    // Verify Alice's task remains intact
    repo.logout()
    assertTrue(repo.login("alice@test.dev", "Password1") is RepoResult.Success)
    val aliceList = repo.fetchTasks(category = TaskCategory.ALL) as RepoResult.Success
    assertEquals(1, aliceList.data.tasks.size)
    assertEquals("Alice Private Task", aliceList.data.tasks[0].title)
  }
}
