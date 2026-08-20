package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ChatCompanionRole
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Worry Time", appName)
  }

  @Test
  fun `verify chat message model and roles`() {
    val message = ChatMessage(
      sender = ChatSender.USER,
      text = "I am worried about my project tomorrow"
    )
    assertEquals(ChatSender.USER, message.sender)
    assertEquals("I am worried about my project tomorrow", message.text)
    assertNotNull(message.id)

    val roles = ChatCompanionRole.values()
    assertTrue(roles.contains(ChatCompanionRole.GENERAL))
    assertTrue(roles.contains(ChatCompanionRole.PARK_AND_DEFER))
    assertTrue(roles.contains(ChatCompanionRole.THOUGHT_REFRAMER))
    assertTrue(roles.contains(ChatCompanionRole.GROUNDING_GUIDE))
    assertTrue(roles.contains(ChatCompanionRole.SESSION_COACH))
  }

  @Test
  fun `verify breathing patterns configurations`() {
    val box = com.example.ui.components.BreathingPattern.BOX_BREATHING
    assertEquals(4, box.inhaleSec)
    assertEquals(4, box.holdInSec)
    assertEquals(4, box.exhaleSec)
    assertEquals(4, box.holdOutSec)

    val relax478 = com.example.ui.components.BreathingPattern.RELAX_4_7_8
    assertEquals(4, relax478.inhaleSec)
    assertEquals(7, relax478.holdInSec)
    assertEquals(8, relax478.exhaleSec)
    assertEquals(0, relax478.holdOutSec)

    val calm46 = com.example.ui.components.BreathingPattern.CALM_4_6
    assertEquals(4, calm46.inhaleSec)
    assertEquals(6, calm46.exhaleSec)
  }

  @Test
  fun `verify notification channel creation and test notification trigger`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.util.NotificationScheduler.createNotificationChannel(context)
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val channel = notificationManager.getNotificationChannel(com.example.util.NotificationScheduler.CHANNEL_ID)
    assertNotNull(channel)
    assertEquals("Worry Time Gentle Reminders", channel.name)

    // Trigger test reminder
    com.example.util.NotificationScheduler.sendTestNotification(context, advanceMinutes = 15, zone = "Garden")
  }
}

