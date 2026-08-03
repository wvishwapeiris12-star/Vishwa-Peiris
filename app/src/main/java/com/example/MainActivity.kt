package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BillingViewModel
import com.example.ui.components.BluetoothPrinterDialog
import com.example.ui.components.BottomNavBar
import com.example.ui.components.HeaderBar
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.VishwaSparePartsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VishwaSparePartsTheme {
                val viewModel: BillingViewModel = viewModel()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val language by viewModel.language.collectAsState()
                val selectedPrinter by viewModel.selectedBtDevice.collectAsState()
                val showPrinterDialog by viewModel.showPrinterDialog.collectAsState()

                Scaffold(
                    topBar = {
                        HeaderBar(
                            language = language,
                            selectedPrinter = selectedPrinter,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onOpenPrinter = { viewModel.showPrinterDialog.value = true }
                        )
                    },
                    bottomBar = {
                        BottomNavBar(
                            selectedTab = selectedTab,
                            language = language,
                            onTabSelected = { viewModel.setTab(it) }
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)
                    when (selectedTab) {
                        0 -> BillingScreen(viewModel = viewModel, modifier = contentModifier)
                        1 -> HistoryScreen(viewModel = viewModel, modifier = contentModifier)
                        2 -> CatalogScreen(viewModel = viewModel, modifier = contentModifier)
                    }

                    if (showPrinterDialog) {
                        BluetoothPrinterDialog(
                            language = language,
                            selectedDevice = selectedPrinter,
                            onSelectDevice = { viewModel.selectedBtDevice.value = it },
                            onDismiss = { viewModel.showPrinterDialog.value = false },
                            onPrintDirect = { device ->
                                viewModel.printCurrentCartViaBluetooth(this@MainActivity, device)
                            }
                        )
                    }
                }
            }
        }
    }
}

