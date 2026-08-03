package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.db.InvoiceWithItems
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.WhatsAppGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.material.icons.filled.Print

@Composable
fun InvoiceDetailDialog(
    invoiceWithItems: InvoiceWithItems,
    language: String,
    onDismiss: () -> Unit,
    onPrint: () -> Unit = {}
) {
    val context = LocalContext.current
    val invoice = invoiceWithItems.invoice
    val items = invoiceWithItems.items
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = GreenPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "#${invoice.invoiceNumber}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                Text(
                    text = "${if (language == "SI") "දිනය:" else "Date:"} ${dateFormat.format(Date(invoice.timestamp))}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Divider(modifier = Modifier.padding(vertical = 10.dp))

                // Customer details
                Text(
                    text = "${if (language == "SI") "කස්ටමර්:" else "Customer:"} ${invoice.customerName}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (invoice.customerPhone.isNotBlank()) {
                    Text(
                        text = "WhatsApp: ${invoice.customerPhone}",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                }
                if (invoice.vehicleNumber.isNotBlank()) {
                    Text(
                        text = "${if (language == "SI") "වාහන අංකය:" else "Vehicle No:"} ${invoice.vehicleNumber}",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (language == "SI") "භාණ්ඩ ලැයිස්තුව:" else "Items List:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenPrimary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF6F8F6), RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${item.quantity} x Rs. ${String.format("%.2f", item.price)}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                text = "Rs. ${String.format("%.2f", item.total)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenPrimary
                            )
                        }
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                if (invoice.discount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Discount:", fontSize = 12.sp, color = Color.Gray)
                        Text(text = "Rs. ${String.format("%.2f", invoice.discount)}", fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == "SI") "එකතුව:" else "Grand Total:",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rs. ${String.format("%.2f", invoice.grandTotal)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onPrint,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (language == "SI") "ප්‍රින්ට්" else "Print", color = Color.White, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            var phone = invoice.customerPhone.replace(" ", "").replace("-", "").replace("+", "")
                            if (phone.startsWith("0")) phone = "94" + phone.substring(1)

                            val sb = StringBuilder()
                            sb.append("*විශ්ව ස්පෙයාර් පාට්ස් (Vishwa Spare Parts)*\n")
                            sb.append("බිල්පත් අංකය: #${invoice.invoiceNumber}\n")
                            sb.append("ස්තුතියි ${invoice.customerName}!\n\n")
                            items.forEach { itm ->
                                sb.append("- ${itm.name} (${itm.quantity} x ${itm.price}) = Rs. ${itm.total}\n")
                            }
                            sb.append("\n*මුළු එකතුව: Rs. ${String.format("%.2f", invoice.grandTotal)}*\n")
                            sb.append("ස්තූතියි, නැවත පැමිණෙන්න! 🙏")

                            try {
                                val url = "https://api.whatsapp.com/send?phone=$phone&text=${Uri.encode(sb.toString())}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                })
                            } catch (e: Exception) {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, sb.toString())
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Receipt"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_send_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", color = Color.White, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val sb = StringBuilder()
                            sb.append("VISHWA SPARE PARTS BILLING\n")
                            sb.append("Invoice: #${invoice.invoiceNumber}\n")
                            sb.append("Customer: ${invoice.customerName}\n")
                            sb.append("Total: Rs. ${String.format("%.2f", invoice.grandTotal)}\n")
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Receipt", sb.toString())
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied receipt text", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", fontSize = 12.sp, color = GreenPrimary)
                    }
                }
            }
        }
    }
}
