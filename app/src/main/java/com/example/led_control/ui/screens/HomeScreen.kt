package com.example.led_control.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.led_control.ui.components.AddDeviceDialog
import com.example.led_control.ui.components.AppHeader
import com.example.led_control.ui.components.DeviceItemCard
import com.example.led_control.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val floors by viewModel.floors.collectAsState()
    val time by viewModel.currentTime.collectAsState()
    val mqttStatus by viewModel.mqttStatus.collectAsState()

    // Lấy danh sách thiết bị tìm thấy từ ViewModel
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var selectedFloorIndex by remember { mutableStateOf(-1) }
    var selectedRoomIndex by remember { mutableStateOf(-1) }

    if (showDialog) {
        AddDeviceDialog(
            discoveredDevices = discoveredDevices,
            onDismiss = { showDialog = false },
            onConfirm = { chipId, name, power ->
                // Gọi hàm cấu hình & thêm mới
                viewModel.configureAndAddDevice(chipId, selectedFloorIndex, selectedRoomIndex, name, power)
                showDialog = false
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(time = time, temp = 28, mqttStatus = mqttStatus)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            itemsIndexed(floors) { floorIndex, floor ->
                FloorItem(
                    floorName = floor.name,
                    isExpanded = floor.isExpanded,
                    onExpandClick = { viewModel.toggleFloorExpansion(floorIndex) }
                ) {
                    floor.rooms.forEachIndexed { roomIndex, room ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = {
                                selectedFloorIndex = floorIndex
                                selectedRoomIndex = roomIndex
                                showDialog = true
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (room.devices.isEmpty()) {
                            Text("Chưa có thiết bị", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(bottom = 8.dp))
                        } else {
                            room.devices.forEachIndexed { deviceIndex, device ->
                                DeviceItemCard(
                                    device = device,
                                    onToggle = {
                                        viewModel.toggleDevice(floorIndex, roomIndex, deviceIndex, device.isOn)
                                    }
                                )
                            }
                        }
                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = Color.LightGray)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun FloorItem(floorName: String, isExpanded: Boolean, onExpandClick: () -> Unit, content: @Composable () -> Unit) {
    Card(elevation = CardDefaults.cardElevation(4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onExpandClick() }.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = floorName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Icon(imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null)
            }
            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { content() }
            }
        }
    }


}