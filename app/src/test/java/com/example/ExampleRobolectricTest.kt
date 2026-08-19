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
}

