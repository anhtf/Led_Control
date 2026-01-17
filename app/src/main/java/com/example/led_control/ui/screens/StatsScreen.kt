package com.example.led_control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.led_control.ui.viewmodel.HomeViewModel

@Composable
fun StatsScreen(viewModel: HomeViewModel) {
    val totalKwh = viewModel.calculateTotalKwh()
    val estimatedCost = totalKwh * 3000 // Giả sử 3000đ/số điện

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("THEO DÕI ĐIỆN NĂNG", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(30.dp))

        Box(
            modifier = Modifier
                .size(250.dp)
                .background(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Tổng tiêu thụ", fontSize = 18.sp)
                Text(
                    text = "%.2f kWh".format(totalKwh),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        CardInfo(label = "Ước tính chi phí", value = "%,.0f VNĐ".format(estimatedCost))
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = "(Dựa trên công suất & thời gian sử dụng)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}

@Composable
fun CardInfo(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color.LightGray.copy(alpha = 0.3f), MaterialTheme.shapes.medium).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.Medium)
        Text(value, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
    }
}