package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.ui.models.CartItem
import com.example.ui.theme.GreenPrimary
import com.example.utils.BtDeviceInfo
import com.example.utils.BluetoothPrinterHelper
import kotlinx.coroutines.launch

@Composable
fun BluetoothPrinterDialog(
    language: String,
    selectedDevice: BtDeviceInfo?,
    onSelectDevice: (BtDeviceInfo) -> Unit,
    onDismiss: () -> Unit,
    onPrintDirect: (suspend (BtDeviceInfo) -> Pair<Boolean, String>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pairedDevices by remember { mutableStateOf<List<BtDeviceInfo>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(BluetoothPrinterHelper.hasBluetoothPermission(context)) }
    var isPrinting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        hasPermission = granted
        if (granted) {
            pairedDevices = BluetoothPrinterHelper.getPairedDevices(context)
        } else {
            Toast.makeText(context, "Bluetooth permission is required to print", Toast.LENGTH_SHORT).show()
        }
    }

    fun refreshDevices() {
        if (!hasPermission) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                    )
                )
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH,
                        Manifest.permission.BLUETOOTH_ADMIN
                    )
                )
            }
        } else {
            pairedDevices = BluetoothPrinterHelper.getPairedDevices(context)
        }
    }

    LaunchedEffect(Unit) {
        refreshDevices()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = GreenPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = GreenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (language == "SI") "බ්ලූටූත් ප්‍රින්ටරය (BT Printer)" else "Bluetooth Printer",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenPrimary
                            )
                            Text(
                                text = if (language == "SI") "තර්මල් ප්‍රින්ටරය තෝරන්න" else "Select thermal POS printer",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = { refreshDevices() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = GreenPrimary)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                        }
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                if (!hasPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (language == "SI") "බ්ලූටූත් භාවිතයට අවසර ලබා දෙන්න" else "Bluetooth permission required",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { refreshDevices() },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (language == "SI") "අවසර දෙන්න" else "Grant Permission")
                        }
                    }
                } else if (pairedDevices.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (language == "SI") "සම්බන්ධිත බ්ලූටූත් ප්‍රින්ටර් හමු නොවීය" else "No paired Bluetooth printers found",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (language == "SI") "දුරකථනයේ Bluetooth Settings වෙත ගොස් Printer එක Pair කරගන්න (e.g. POS-58)" else "Pair your thermal printer in phone Bluetooth settings first (e.g. POS-58)",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (language == "SI") "පෙර සම්බන්ධිත උපකරණ:" else "Paired Devices:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.DarkGray,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(pairedDevices) { item ->
                            val isSelected = selectedDevice?.address == item.address
                            Card(
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) GreenPrimary.copy(alpha = 0.12f) else Color(0xFFF7F9F2)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDevice(item) }
                                    .testTag("printer_device_${item.address}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Print,
                                            contentDescription = null,
                                            tint = if (isSelected) GreenPrimary else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = item.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) GreenPrimary else Color.Black
                                            )
                                            Text(
                                                text = item.address,
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = GreenPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                statusText?.let { text ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        color = if (text.contains("successfully", ignoreCase = true)) GreenPrimary else Color.Red,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedDevice?.let { dev ->
                                isPrinting = true
                                statusText = if (language == "SI") "පරීක්ෂණ මුද්‍රණය කරමින්..." else "Printing test receipt..."
                                scope.launch {
                                    val testItems = listOf(
                                        CartItem(name = "Test Spare Part", price = 250.0, qty = 1)
                                    )
                                    val result = BluetoothPrinterHelper.printReceipt(
                                        context = context,
                                        device = dev.device,
                                        invoiceNumber = "TEST-01",
                                        customerName = "Test Customer",
                                        customerPhone = "",
                                        vehicleNo = "WP ABC-1234",
                                        items = testItems,
                                        subtotal = 250.0,
                                        discount = 0.0,
                                        grandTotal = 250.0,
                                        paymentMethod = "Cash"
                                    )
                                    isPrinting = false
                                    statusText = result.second
                                }
                            } ?: run {
                                statusText = if (language == "SI") "කරුණාකර ප්‍රින්ටරයක් තෝරන්න!" else "Please select a printer!"
                            }
                        },
                        enabled = !isPrinting && selectedDevice != null,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (language == "SI") "පරීක්ෂා කරන්න" else "Test Print", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            selectedDevice?.let { dev ->
                                onPrintDirect?.let { printAction ->
                                    isPrinting = true
                                    statusText = if (language == "SI") "මුද්‍රණය කරමින්..." else "Printing..."
                                    scope.launch {
                                        val res = printAction(dev)
                                        isPrinting = false
                                        statusText = res.second
                                        if (res.first) {
                                            kotlinx.coroutines.delay(1200)
                                            onDismiss()
                                        }
                                    }
                                } ?: onDismiss()
                            } ?: run {
                                statusText = if (language == "SI") "කරුණාකර ප්‍රින්ටරයක් තෝරන්න!" else "Please select a printer!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        enabled = !isPrinting && selectedDevice != null,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_print_button")
                    ) {
                        if (isPrinting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (language == "SI") "මුද්‍රණය කරන්න" else "Print Now", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
