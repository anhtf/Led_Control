package com.example.led_control.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.led_control.data.model.SmartDevice

@Composable
fun AppHeader(time: String, temp: Int, mqttStatus: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Xin chào, Gia chủ!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = if(mqttStatus == "Connected") Icons.Default.CloudQueue else Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = if(mqttStatus == "Connected") Color(0xFF00C853) else Color.Red
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = time, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(16.dp))
                Icon(Icons.Default.Thermostat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "$temp°C", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun DeviceItemCard(device: SmartDevice, onToggle: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (device.isOn) Color(0xFFE0F7FA) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = device.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "ID: ${device.deviceId}", fontSize = 10.sp, color = Color.Gray)
                Text(text = "Topic: ${device.sendTopic}", fontSize = 9.sp, color = Color.LightGray, lineHeight = 10.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = "Power", modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Text(text = "${device.powerWatts}W", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Switch(checked = device.isOn, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun AddDeviceDialog(
    discoveredDevices: Set<String>, // Danh sách ID tìm thấy
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var power by remember { mutableStateOf("10") }

    // State cho Dropdown
    var selectedId by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Thêm & Cấu Hình Thiết Bị") },
        text = {
            Column {
                Text("Vui lòng chọn thiết bị đang Online:", fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                // Dropdown Menu chọn ID
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = if (selectedId.isEmpty()) "Chọn thiết bị..." else selectedId,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Device ID") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                        modifier = Modifier.fillMaxWidth().clickable { expanded = true }
                    )
                    // Lớp phủ trong suốt để bắt sự kiện click mở menu
                    Box(modifier = Modifier.matchParentSize().clickable { expanded = true })

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.fillMaxWidth(0.7f)
                    ) {
                        if (discoveredDevices.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Đang tìm thiết bị...", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) },
                                onClick = {}
                            )
                        } else {
                            discoveredDevices.forEach { id ->
                                DropdownMenuItem(
                                    text = { Text(id) },
                                    onClick = {
                                        selectedId = id
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên (VD: Đèn Chùm)") })
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = power,
                    onValueChange = { power = it },
                    label = { Text("Công suất (W)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotEmpty() && selectedId.isNotEmpty()) {
                        onConfirm(selectedId, name, power.toIntOrNull() ?: 0)
                    }
                },
                enabled = selectedId.isNotEmpty()
            ) { Text("Cấu hình") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}