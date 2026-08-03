package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.GreenPrimary

@Composable
fun AddPartDialog(
    language: String,
    onDismiss: () -> Unit,
    onAddPart: (name: String, nameSi: String, price: Double, category: String, code: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nameSi by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var code by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (language == "SI") "නව ස්පෙයාර් පාට්ස් එක් කරන්න" else "Add New Spare Part",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (language == "SI") "භාණ්ඩයේ නම (English Name)" else "Item Name (English)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_part_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = nameSi,
                    onValueChange = { nameSi = it },
                    label = { Text(if (language == "SI") "සිංහල නම (Sinhala Name)" else "Sinhala Name (Optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_part_name_si"),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text(if (language == "SI") "මිළ (Price Rs.)" else "Price (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_part_price"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(if (language == "SI") "කෝඩ් එක" else "Part Code") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_part_code"),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (language == "SI") "වර්ගය (Category e.g. Engine, Brakes)" else "Category") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                errorMessage?.let { msg ->
                    Text(text = msg, color = Color.Red, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (language == "SI") "අවලංගුයි" else "Cancel")
                    }

                    Button(
                        onClick = {
                            val price = priceStr.toDoubleOrNull()
                            if (name.isBlank() || price == null || price <= 0) {
                                errorMessage = if (language == "SI") "කරුණාකර නම සහ නිවැරදි මිල ඇතුළත් කරන්න" else "Please enter name and valid price"
                            } else {
                                onAddPart(name, nameSi, price, category, code)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("dialog_save_part_button")
                    ) {
                        Text(if (language == "SI") "එක් කරන්න" else "Save Part", color = Color.White)
                    }
                }
            }
        }
    }
}
