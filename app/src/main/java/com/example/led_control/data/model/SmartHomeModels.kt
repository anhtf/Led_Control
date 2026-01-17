package com.example.led_control.data.model

import java.util.UUID

// Bản tin điều khiển/phản hồi
data class MqttPayload(
    val command: String,
    val device_id: String,
    val state: String,
    val time: String
)

// Bản tin Discovery từ ESP32 gửi lên (home/discovery)
data class DiscoveryPayload(
    val id: String,         // Chip ID
    val configured: Boolean,
    val ip: String
)

data class SmartDevice(
    val uniqueId: String = UUID.randomUUID().toString(), // ID nội bộ App
    val deviceId: String,    // Chip ID thực tế của ESP32 (VD: ESP32_A1B2C3)
    val name: String,
    val sendTopic: String,
    val recvTopic: String,
    val powerWatts: Int,
    val isOn: Boolean = false,
    val monthlyUsageHours: Float = 0f
)

data class Room(
    val name: String,
    val devices: List<SmartDevice> = emptyList()
)

data class Floor(
    val name: String,
    val rooms: List<Room>,
    val isExpanded: Boolean = false
)