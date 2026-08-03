package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.InvoiceEntity
import com.example.data.db.InvoiceItemEntity
import com.example.data.db.InvoiceWithItems
import com.example.data.db.PartEntity
import com.example.data.repository.BillingRepository
import com.example.ui.models.CartItem
import com.example.utils.BtDeviceInfo
import com.example.utils.BluetoothPrinterHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BillingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BillingRepository

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = BillingRepository(database.billingDao())
    }

    // Bluetooth Printer State
    val selectedBtDevice = MutableStateFlow<BtDeviceInfo?>(null)
    val showPrinterDialog = MutableStateFlow(false)

    // Language state: "SI" for Sinhala, "EN" for English
    private val _language = MutableStateFlow("SI")
    val language: StateFlow<String> = _language.asStateFlow()

    // Active screen tab: 0 = New Bill, 1 = History, 2 = Catalog
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Customer Form State
    val customerName = MutableStateFlow("")
    val customerPhone = MutableStateFlow("")
    val vehicleNumber = MutableStateFlow("")

    // Item Input Form State
    val itemNameInput = MutableStateFlow("")
    val itemPriceInput = MutableStateFlow("")
    val itemQtyInput = MutableStateFlow("1")

    // Discount and Payment Method
    val discountInput = MutableStateFlow("0")
    val selectedPaymentMethod = MutableStateFlow("Cash") // Cash, Card, Bank Transfer

    // Cart Items
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    // Catalog search query
    val catalogSearchQuery = MutableStateFlow("")

    // Invoices search query
    val historySearchQuery = MutableStateFlow("")

    // Room Flows
    val allParts: StateFlow<List<PartEntity>> = repository.allParts.combine(catalogSearchQuery) { parts, query ->
        if (query.isBlank()) parts
        else parts.filter {
            it.name.contains(query, ignoreCase = true) ||
            it.nameSinhala.contains(query, ignoreCase = true) ||
            it.code.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInvoices: StateFlow<List<InvoiceWithItems>> = repository.allInvoices.combine(historySearchQuery) { invoices, query ->
        if (query.isBlank()) invoices
        else invoices.filter {
            it.invoice.customerName.contains(query, ignoreCase = true) ||
            it.invoice.customerPhone.contains(query, ignoreCase = true) ||
            it.invoice.invoiceNumber.contains(query, ignoreCase = true) ||
            it.invoice.vehicleNumber.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Calculations
    val subtotal: Double
        get() = _cart.value.sumOf { it.total }

    val discountAmount: Double
        get() {
            val d = discountInput.value.toDoubleOrNull() ?: 0.0
            return if (d < 0) 0.0 else d
        }

    val grandTotal: Double
        get() {
            val total = subtotal - discountAmount
            return if (total < 0) 0.0 else total
        }

    fun toggleLanguage() {
        _language.value = if (_language.value == "SI") "EN" else "SI"
    }

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun addItemToCart() {
        val name = itemNameInput.value.trim()
        val price = itemPriceInput.value.toDoubleOrNull()
        val qty = itemQtyInput.value.toIntOrNull() ?: 1

        if (name.isEmpty() || price == null || price < 0 || qty <= 0) {
            val msg = if (_language.value == "SI") "කරුණාකර නිවැරදි භාණ්ඩයේ නම සහ මිලක් ඇතුළත් කරන්න!" else "Please enter a valid item name and price!"
            Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
            return
        }

        val existingIndex = _cart.value.indexOfFirst { it.name.equals(name, ignoreCase = true) && it.price == price }
        if (existingIndex >= 0) {
            val currentList = _cart.value.toMutableList()
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(qty = existing.qty + qty)
            _cart.value = currentList
        } else {
            _cart.value = _cart.value + CartItem(name = name, price = price, qty = qty)
        }

        // Reset input fields
        itemNameInput.value = ""
        itemPriceInput.value = ""
        itemQtyInput.value = "1"
    }

    fun addPartFromCatalogToCart(part: PartEntity) {
        val displayName = if (_language.value == "SI" && part.nameSinhala.isNotBlank()) part.nameSinhala else part.name
        val existingIndex = _cart.value.indexOfFirst { it.name.equals(displayName, ignoreCase = true) }

        if (existingIndex >= 0) {
            val currentList = _cart.value.toMutableList()
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(qty = existing.qty + 1)
            _cart.value = currentList
        } else {
            _cart.value = _cart.value + CartItem(name = displayName, price = part.defaultPrice, qty = 1)
        }

        val msg = if (_language.value == "SI") "'$displayName' බිලට එකතු කළා" else "Added '$displayName' to bill"
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }

    fun updateCartItemQuantity(id: String, delta: Int) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == id }
        if (index >= 0) {
            val item = currentList[index]
            val newQty = item.qty + delta
            if (newQty <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = item.copy(qty = newQty)
            }
            _cart.value = currentList
        }
    }

    fun removeFromCart(id: String) {
        _cart.value = _cart.value.filterNot { it.id == id }
    }

    fun clearCart() {
        _cart.value = emptyList()
        customerName.value = ""
        customerPhone.value = ""
        vehicleNumber.value = ""
        itemNameInput.value = ""
        itemPriceInput.value = ""
        itemQtyInput.value = "1"
        discountInput.value = "0"
    }

    fun formatWhatsAppMessage(
        custName: String,
        phone: String,
        vehNo: String,
        items: List<CartItem>,
        subTotalVal: Double,
        discountVal: Double,
        grandTotalVal: Double,
        payMethod: String,
        invNum: String? = null
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        val nameToUse = if (custName.isBlank()) (if (_language.value == "SI") "පාරිභෝගිකයා" else "Valued Customer") else custName
        val invoiceNo = invNum ?: "INV-${(1000..9999).random()}"

        val sb = StringBuilder()
        if (_language.value == "SI") {
            sb.append("*විශ්ව ස්පෙයාර් පාට්ස්*\n")
            sb.append("Vishwa Spare Parts - Billing & Services\n")
            sb.append("📞 Contact: 077 123 4567\n")
            sb.append("─────────────────────\n")
            sb.append("ස්තුතියි *$nameToUse*!\n")
            sb.append("දිනය: $currentDate\n")
            sb.append("බිල් අංකය: #$invoiceNo\n")
            if (vehNo.isNotBlank()) sb.append("වාහන අංකය: $vehNo\n")
            sb.append("\n*බිල් විස්තර:*\n")
            items.forEachIndexed { i, item ->
                sb.append("${i + 1}. ${item.name}\n   (${item.qty} x Rs. ${String.format("%.2f", item.price)}) = *Rs. ${String.format("%.2f", item.total)}*\n")
            }
            sb.append("─────────────────────\n")
            if (discountVal > 0) {
                sb.append("එකතුව: Rs. ${String.format("%.2f", subTotalVal)}\n")
                sb.append("වට්ටම (Discount): Rs. ${String.format("%.2f", discountVal)}\n")
            }
            sb.append("*මුළු එකතුව: Rs. ${String.format("%.2f", grandTotalVal)}*\n")
            sb.append("ගෙවීම් ක්‍රමය: $payMethod\n\n")
            sb.append("විශ්ව ස්පෙයාර් පාට්ස් වෙතින් මිලදී ගැනීම ගැන ස්තූතියි! 🙏\n")
            sb.append("අප නැවත හමුවෙමු!")
        } else {
            sb.append("*VISHWA SPARE PARTS*\n")
            sb.append("Quality Motorcycle & Auto Spare Parts\n")
            sb.append("📞 Contact: 077 123 4567\n")
            sb.append("─────────────────────\n")
            sb.append("Thank you *$nameToUse*!\n")
            sb.append("Date: $currentDate\n")
            sb.append("Invoice No: #$invoiceNo\n")
            if (vehNo.isNotBlank()) sb.append("Vehicle No: $vehNo\n")
            sb.append("\n*Bill Summary:*\n")
            items.forEachIndexed { i, item ->
                sb.append("${i + 1}. ${item.name}\n   (${item.qty} x ${String.format("%.2f", item.price)}) = *Rs. ${String.format("%.2f", item.total)}*\n")
            }
            sb.append("─────────────────────\n")
            if (discountVal > 0) {
                sb.append("Subtotal: Rs. ${String.format("%.2f", subTotalVal)}\n")
                sb.append("Discount: Rs. ${String.format("%.2f", discountVal)}\n")
            }
            sb.append("*Grand Total: Rs. ${String.format("%.2f", grandTotalVal)}*\n")
            sb.append("Payment Method: $payMethod\n\n")
            sb.append("Thank you for buying from Vishwa Spare Parts! 🙏\n")
            sb.append("Have a safe ride!")
        }
        return sb.toString()
    }

    fun sendWhatsApp(context: Context) {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            val msg = if (_language.value == "SI") "බිල් එකට භාණ්ඩ එකතු කර නැත!" else "Cart is empty!"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val rawPhone = customerPhone.value.trim()
        if (rawPhone.isEmpty()) {
            val msg = if (_language.value == "SI") "කරුණාකර කස්ටමර්ගේ WhatsApp අංකය ඇතුළත් කරන්න!" else "Please enter customer's WhatsApp number!"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        // Format Sri Lankan phone number (e.g. 0771234567 -> 94771234567)
        var formattedPhone = rawPhone.replace(" ", "").replace("-", "").replace("+", "")
        if (formattedPhone.startsWith("0")) {
            formattedPhone = "94" + formattedPhone.substring(1)
        }

        // Save bill to Room DB first
        saveBillToDatabase { savedInvoiceNum ->
            val message = formatWhatsAppMessage(
                custName = customerName.value,
                phone = customerPhone.value,
                vehNo = vehicleNumber.value,
                items = currentCart,
                subTotalVal = subtotal,
                discountVal = discountAmount,
                grandTotalVal = grandTotal,
                payMethod = selectedPaymentMethod.value,
                invNum = savedInvoiceNum
            )

            try {
                val url = "https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Fallback to chooser / generic intent
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Bill Receipt"))
            }
        }
    }

    fun saveBillToDatabase(onSaved: (String) -> Unit = {}) {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) return

        val invNum = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
        val invoiceEntity = InvoiceEntity(
            invoiceNumber = invNum,
            customerName = customerName.value.ifBlank { "Customer" },
            customerPhone = customerPhone.value,
            vehicleNumber = vehicleNumber.value,
            timestamp = System.currentTimeMillis(),
            subtotal = subtotal,
            discount = discountAmount,
            grandTotal = grandTotal,
            paymentMethod = selectedPaymentMethod.value
        )

        val itemsEntities = currentCart.map {
            InvoiceItemEntity(
                invoiceId = 0,
                name = it.name,
                price = it.price,
                quantity = it.qty,
                total = it.total
            )
        }

        viewModelScope.launch {
            repository.saveInvoice(invoiceEntity, itemsEntities)
            onSaved(invNum)
        }
    }

    fun shareTextReceipt(context: Context) {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            val msg = if (_language.value == "SI") "බිල් එකට භාණ්ඩ එකතු කර නැත!" else "Cart is empty!"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        saveBillToDatabase { savedInvNum ->
            val message = formatWhatsAppMessage(
                custName = customerName.value,
                phone = customerPhone.value,
                vehNo = vehicleNumber.value,
                items = currentCart,
                subTotalVal = subtotal,
                discountVal = discountAmount,
                grandTotalVal = grandTotal,
                payMethod = selectedPaymentMethod.value,
                invNum = savedInvNum
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Receipt"))
        }
    }

    fun addNewPartToCatalog(name: String, nameSi: String, price: Double, category: String, code: String) {
        viewModelScope.launch {
            repository.addPart(
                PartEntity(
                    name = name,
                    nameSinhala = nameSi,
                    defaultPrice = price,
                    category = category.ifBlank { "General" },
                    code = code,
                    isPopular = true
                )
            )
            val msg = if (_language.value == "SI") "නව භාණ්ඩය සාර්ථකව ඇතුළත් කළා!" else "New spare part added to catalog!"
            Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun deletePartFromCatalog(partId: Int) {
        viewModelScope.launch {
            repository.deletePart(partId)
            val msg = if (_language.value == "SI") "භාණ්ඩය ඉවත් කළා" else "Item removed"
            Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteInvoiceFromHistory(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
            val msg = if (_language.value == "SI") "බිල්පත ඉවත් කළා" else "Invoice deleted"
            Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun printCurrentCartViaBluetooth(context: Context, device: BtDeviceInfo): Pair<Boolean, String> {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            return Pair(false, if (_language.value == "SI") "බිල් එක හිස්ය!" else "Cart is empty!")
        }

        var invNum = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
        saveBillToDatabase { savedNum ->
            invNum = savedNum
        }

        return BluetoothPrinterHelper.printReceipt(
            context = context,
            device = device.device,
            invoiceNumber = invNum,
            customerName = customerName.value.ifBlank { "Customer" },
            customerPhone = customerPhone.value,
            vehicleNo = vehicleNumber.value,
            items = currentCart,
            subtotal = subtotal,
            discount = discountAmount,
            grandTotal = grandTotal,
            paymentMethod = selectedPaymentMethod.value
        )
    }

    suspend fun printInvoiceViaBluetooth(context: Context, invoiceWithItems: InvoiceWithItems, device: BtDeviceInfo): Pair<Boolean, String> {
        val invoice = invoiceWithItems.invoice
        val cartItems = invoiceWithItems.items.map {
            CartItem(name = it.name, price = it.price, qty = it.quantity)
        }

        return BluetoothPrinterHelper.printReceipt(
            context = context,
            device = device.device,
            invoiceNumber = invoice.invoiceNumber,
            customerName = invoice.customerName,
            customerPhone = invoice.customerPhone,
            vehicleNo = invoice.vehicleNumber,
            items = cartItems,
            subtotal = invoice.subtotal,
            discount = invoice.discount,
            grandTotal = invoice.grandTotal,
            paymentMethod = invoice.paymentMethod
        )
    }
}
