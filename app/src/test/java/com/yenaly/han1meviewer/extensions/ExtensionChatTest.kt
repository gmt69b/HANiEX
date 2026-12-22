package com.yenaly.han1meviewer.extensions

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionChatTest {
    private val rules = listOf("chat.example.com", "*.push.example.com:8443")

    @Test
    fun hostAndPortMustMatchTheDeclaredRule() {
        assertTrue(ExtensionChat.allowed("wss://chat.example.com/room", rules))
        assertTrue(ExtensionChat.allowed("wss://a.push.example.com:8443/x", rules))
        assertFalse(ExtensionChat.allowed("ws://chat.example.com/room", rules))
        assertFalse(ExtensionChat.allowed("wss://chat.example.com:8443/room", rules))
        assertFalse(ExtensionChat.allowed("wss://a.b.push.example.com:8443/x", rules))
        assertFalse(ExtensionChat.allowed("wss://push.example.com:8443/x", rules))
    }
}
