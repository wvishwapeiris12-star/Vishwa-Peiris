package com.example.utils

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.ui.models.CartItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class BtDeviceInfo(
    val name: String,
    val address: String,
    val device: BluetoothDevice
)

object BluetoothPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BtDeviceInfo> {
        if (!hasBluetoothPermission(context)) return emptyList()

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter() ?: return emptyList()

        if (!adapter.isEnabled) return emptyList()

        val pairedDevices: Set<BluetoothDevice>? = try {
            adapter.bondedDevices
        } catch (e: SecurityException) {
            null
        }

        return pairedDevices?.map { device ->
            BtDeviceInfo(
                name = device.name ?: "Unknown Device",
                address = device.address,
                device = device
            )
        } ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        device: BluetoothDevice,
        invoiceNumber: String,
        customerName: String,
        customerPhone: String,
        vehicleNo: String,
        items: List<CartItem>,
        subtotal: Double,
        discount: Double,
        grandTotal: Double,
        paymentMethod: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Pair(false, "Bluetooth permission not granted.")
        }

        var socket: BluetoothSocket? = null
        try {
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()

            val outputStream: OutputStream = socket.outputStream

            // ESC/POS Commands
            val escInit = byteArrayOf(0x1B, 0x40)
            val alignCenter = byteArrayOf(0x1B, 0x61, 0x01)
            val alignLeft = byteArrayOf(0x1B, 0x61, 0x00)
            val alignRight = byteArrayOf(0x1B, 0x61, 0x02)
            val textBoldOn = byteArrayOf(0x1B, 0x45, 0x01)
            val textBoldOff = byteArrayOf(0x1B, 0x45, 0x00)
            val textSizeDouble = byteArrayOf(0x1D, 0x21, 0x11) // Double height & width
            val textSizeNormal = byteArrayOf(0x1D, 0x21, 0x00)
            val feedAndCut = byteArrayOf(0x1D, 0x56, 0x41, 0x10)
            val lineFeed = "\n".toByteArray(Charsets.ISO_8859_1)

            fun writeBytes(bytes: ByteArray) {
                outputStream.write(bytes)
            }

            fun writeText(text: String) {
                // Convert text to standard printable bytes for thermal printer
                outputStream.write(text.toByteArray(Charsets.ISO_8859_1))
            }

            // Start Print
            writeBytes(escInit)

            // Header
            writeBytes(alignCenter)
            writeBytes(textSizeDouble)
            writeBytes(textBoldOn)
            writeText("VISHWA SPARES\n")
            writeBytes(textSizeNormal)
            writeText("Vishwa Spare Parts & Services\n")
            writeText("Tel: 077 123 4567 / 071 987 6543\n")
            writeText("--------------------------------\n")

            // Invoice Info
            writeBytes(alignLeft)
            writeBytes(textBoldOn)
            writeText("INV NO : #$invoiceNumber\n")
            writeBytes(textBoldOff)
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            writeText("DATE   : $dateStr\n")

            if (customerName.isNotBlank()) {
                writeText("CUST   : $customerName\n")
            }
            if (customerPhone.isNotBlank()) {
                writeText("TEL    : $customerPhone\n")
            }
            if (vehicleNo.isNotBlank()) {
                writeText("VEHICLE: $vehicleNo\n")
            }
            writeText("PAYMENT: $paymentMethod\n")
            writeText("--------------------------------\n")

            // Table Header
            writeBytes(textBoldOn)
            writeText(format3Columns("ITEM", "QTY", "AMOUNT"))
            writeText("--------------------------------\n")
            writeBytes(textBoldOff)

            // Items List
            for (item in items) {
                val itemName = if (item.name.length > 32) item.name.substring(0, 32) else item.name
                writeText("$itemName\n")
                val qtyPrice = "${item.qty} x ${String.format("%.2f", item.price)}"
                val itemTotal = String.format("%.2f", item.total)
                writeText(format2Columns("  $qtyPrice", itemTotal))
            }

            writeText("--------------------------------\n")

            // Summary
            writeText(format2Columns("Subtotal:", String.format("Rs.%.2f", subtotal)))
            if (discount > 0) {
                writeText(format2Columns("Discount:", String.format("Rs.%.2f", discount)))
            }

            writeBytes(textBoldOn)
            writeBytes(textSizeDouble)
            writeText(format2Columns("TOTAL:", String.format("%.2f", grandTotal)))
            writeBytes(textSizeNormal)
            writeBytes(textBoldOff)

            writeText("--------------------------------\n")

            // Footer
            writeBytes(alignCenter)
            writeText("Thank You For Your Business!\n")
            writeText("Nawala Road, Nugegoda\n\n\n")

            // Paper Feed & Cut
            writeBytes(feedAndCut)
            outputStream.flush()

            socket.close()
            Pair(true, "Receipt printed successfully to ${device.name ?: "Printer"}")
        } catch (e: Exception) {
            try {
                socket?.close()
            } catch (_: Exception) {}
            Pair(false, "Printer error: ${e.localizedMessage ?: "Connection failed"}")
        }
    }

    private fun format2Columns(col1: String, col2: String, totalWidth: Int = 32): String {
        val spaceCount = totalWidth - col1.length - col2.length
        return if (spaceCount > 0) {
            col1 + " ".repeat(spaceCount) + col2 + "\n"
        } else {
            "$col1 $col2\n"
        }
    }

    private fun format3Columns(col1: String, col2: String, col3: String, totalWidth: Int = 32): String {
        val col1Width = 16
        val col2Width = 6
        val col3Width = 10

        val c1 = col1.take(col1Width).padEnd(col1Width)
        val c2 = col2.take(col2Width).padStart(col2Width)
        val c3 = col3.take(col3Width).padStart(col3Width)
        return c1 + c2 + c3 + "\n"
    }
}
