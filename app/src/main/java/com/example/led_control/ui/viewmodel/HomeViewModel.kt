package com.example.led_control.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.led_control.data.model.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern
import javax.net.ssl.SSLSocketFactory

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _floors = MutableStateFlow<List<Floor>>(emptyList())
    val floors: StateFlow<List<Floor>> = _floors.asStateFlow()

    private val _currentTime = MutableStateFlow("")
    val currentTime: StateFlow<String> = _currentTime.asStateFlow()

    private val _mqttStatus = MutableStateFlow("Disconnected")
    val mqttStatus: StateFlow<String> = _mqttStatus.asStateFlow()

    // Danh sách các thiết bị Online tìm thấy (Set để tránh trùng lặp)
    private val _discoveredDevices = MutableStateFlow<Set<String>>(emptySet())
    val discoveredDevices: StateFlow<Set<String>> = _discoveredDevices.asStateFlow()

    // MQTT Config
    private var mqttClient: MqttClient? = null
    private val serverUri = "ssl://k91196e0.ala.asia-southeast1.emqxsl.com:8883"
    private val username = "anhtdh"
    private val password = "anhtdh"

    private val gson = Gson()

    init {
        initStructure()
        updateTime()
        connectMqtt()
    }

    private fun initStructure() {
        _floors.value = listOf(
            Floor("Tầng 1", listOf(Room("Ngoài cửa"), Room("Phòng khách"), Room("Phòng Bếp"), Room("Phòng ngủ"))),
            Floor("Tầng 2", listOf(Room("Ngủ 1"), Room("Ngủ 2"), Room("Sân phơi"))),
            Floor("Tầng 3", listOf(Room("Chum"), Room("Sân thượng")))
        )
    }

    // --- HÀM CẤU HÌNH & THÊM THIẾT BỊ ---
    fun configureAndAddDevice(chipId: String, floorIndex: Int, roomIndex: Int, name: String, power: Int) {
        val currentFloors = _floors.value
        val floor = currentFloors[floorIndex]
        val room = floor.rooms[roomIndex]

        // 1. Tạo Topic chuẩn hóa dựa trên vị trí người dùng chọn
        val safeFloorName = normalizeString(floor.name)
        val safeRoomName = normalizeString(room.name)
        val safeDeviceName = normalizeString(name)

        val sendTopic = "home/send/$safeFloorName/$safeRoomName/$safeDeviceName"
        val recvTopic = "home/recv/$safeFloorName/$safeRoomName/$safeDeviceName"

        // 2. Gửi lệnh cấu hình xuống ESP32 (Qua Topic Setup riêng của ChipID)
        // Payload: {"sub": "...", "pub": "..."}
        val configPayload = mapOf("sub" to sendTopic, "pub" to recvTopic)
        val jsonConfig = gson.toJson(configPayload)

        publishMessage("home/setup/$chipId", jsonConfig)

        // 3. Lưu vào danh sách App để hiển thị và điều khiển
        val newDevice = SmartDevice(
            deviceId = chipId, // Lưu ChipID để nhận diện
            name = name,
            sendTopic = sendTopic,
            recvTopic = recvTopic,
            powerWatts = power
        )

        _floors.update { floors ->
            val newFloors = floors.toMutableList()
            val newRooms = floor.rooms.toMutableList()
            newRooms[roomIndex] = room.copy(devices = room.devices + newDevice)
            newFloors[floorIndex] = floor.copy(rooms = newRooms)
            newFloors
        }
    }

    // --- ĐIỀU KHIỂN THIẾT BỊ ---
    fun toggleDevice(floorIndex: Int, roomIndex: Int, deviceIndex: Int, currentState: Boolean) {
        val device = _floors.value[floorIndex].rooms[roomIndex].devices[deviceIndex]
        val newState = !currentState

        val payloadObj = MqttPayload(
            command = "SEND",
            device_id = device.deviceId, // Gửi kèm ChipID
            state = if (newState) "ON" else "OFF",
            time = getCurrentDateTime()
        )
        val jsonBody = gson.toJson(payloadObj)

        // Gửi vào topic đã cấu hình
        publishMessage(device.sendTopic, jsonBody)

        // Cập nhật UI ngay lập tức
        updateDeviceStateUI(device.deviceId, newState)
    }

    private fun connectMqtt() {
        try {
            val clientId = MqttClient.generateClientId()
            mqttClient = MqttClient(serverUri, clientId, MemoryPersistence())

            val options = MqttConnectOptions().apply {
                isCleanSession = true
                userName = username
                password = this@HomeViewModel.password.toCharArray()
                socketFactory = SSLSocketFactory.getDefault()
                keepAliveInterval = 60
            }

            mqttClient?.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    _mqttStatus.value = "Mất kết nối!"
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    try {
                        val msgStr = message.toString()

                        // 1. XỬ LÝ DISCOVERY (Tìm thiết bị)
                        if (topic == "home/discovery") {
                            val discoveryData = gson.fromJson(msgStr, DiscoveryPayload::class.java)
                            // Thêm ID vào danh sách (Set tự lọc trùng)
                            _discoveredDevices.update { it + discoveryData.id }
                        }

                        // 2. XỬ LÝ PHẢN HỒI TRẠNG THÁI (RECV)
                        else if (topic?.startsWith("home/recv/") == true) {
                            val payload = gson.fromJson(msgStr, MqttPayload::class.java)
                            if (payload.command == "RECV") {
                                updateDeviceStateUI(payload.device_id, payload.state == "ON")
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            viewModelScope.launch(Dispatchers.IO) {
                try {
                    mqttClient?.connect(options)
                    _mqttStatus.value = "Connected"

                    // Subscribe kênh Discovery
                    mqttClient?.subscribe("home/discovery", 0)

                    // Subscribe toàn bộ kênh phản hồi
                    mqttClient?.subscribe("home/recv/#", 1)

                } catch (e: Exception) {
                    _mqttStatus.value = "Lỗi: ${e.message}"
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun publishMessage(topic: String, jsonPayload: String) {
        try {
            if (mqttClient?.isConnected == true) {
                val message = MqttMessage(jsonPayload.toByteArray())
                message.qos = 1
                mqttClient?.publish(topic, message)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun updateDeviceStateUI(targetChipId: String, isOn: Boolean) {
        _floors.update { currentFloors ->
            currentFloors.map { floor ->
                floor.copy(rooms = floor.rooms.map { room ->
                    room.copy(devices = room.devices.map { device ->
                        if (device.deviceId == targetChipId) device.copy(isOn = isOn) else device
                    })
                })
            }
        }
    }

    // Các hàm phụ trợ (Toggle Expand, Time, String Normalize...)
    fun toggleFloorExpansion(index: Int) {
        _floors.update { currentFloors ->
            val newFloors = currentFloors.toMutableList()
            newFloors[index] = newFloors[index].copy(isExpanded = !newFloors[index].isExpanded)
            newFloors
        }
    }
    private fun updateTime() {
        val sdf = SimpleDateFormat("HH:mm | dd/MM/yyyy", Locale.getDefault())
        _currentTime.value = sdf.format(Date())
    }
    private fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy:HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }
    private fun normalizeString(input: String): String {
        val temp = Normalizer.normalize(input, Normalizer.Form.NFD)
        val pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+")
        return pattern.matcher(temp).replaceAll("").lowercase().replace(" ", "_").replace("đ", "d")
    }

    // --- HÀM TÍNH TỔNG ĐIỆN NĂNG (BỊ THIẾU) ---
    fun calculateTotalKwh(): Float {
        var total = 0f
        _floors.value.forEach { floor ->
            floor.rooms.forEach { room ->
                room.devices.forEach { device ->
                    // Logic giả lập: Nếu đèn đang bật thì cộng công suất vào
                    // Trong thực tế bạn cần lưu thời gian on/off vào DB để tính chính xác
                    if (device.isOn) {
                        total += device.powerWatts
                    }
                }
            }
        }
        // Chia 1000 để ra kWh (Số điện)
        return total / 1000f
    }
}