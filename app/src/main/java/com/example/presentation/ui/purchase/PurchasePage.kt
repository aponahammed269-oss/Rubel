package com.example.presentation.ui.purchase

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PurchaseEntity
import com.example.data.model.SupplierEntity
import com.example.presentation.viewmodel.TallyViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasePage(
    viewModel: TallyViewModel,
    modifier: Modifier = Modifier
) {
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showForm by remember { mutableStateOf(false) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }

    // Form states
    var productName by remember { mutableStateOf("") }
    var productModel by remember { mutableStateOf("") }
    var selectedSupplierId by remember { mutableStateOf<Int?>(null) }
    var selectedSupplierName by remember { mutableStateOf("") }
    var buyingPriceText by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }

    // Additional Expenses
    var transportCostText by remember { mutableStateOf("") }
    var laborCostText by remember { mutableStateOf("") }
    var wrappingCostText by remember { mutableStateOf("") }
    var repairCostText by remember { mutableStateOf("") }

    // Reactive Cost Computations
    val buyingPrice = buyingPriceText.toDoubleOrNull() ?: 0.0
    val quantity = quantityText.toIntOrNull() ?: 0
    val transportCost = transportCostText.toDoubleOrNull() ?: 0.0
    val laborCost = laborCostText.toDoubleOrNull() ?: 0.0
    val wrappingCost = wrappingCostText.toDoubleOrNull() ?: 0.0
    val repairCost = repairCostText.toDoubleOrNull() ?: 0.0

    val additionalExpenses = transportCost + laborCost + wrappingCost + repairCost
    val calculatedTotalCost = buyingPrice + additionalExpenses

    // Dropdown state
    var dropdownExpanded by remember { mutableStateOf(false) }

    // Reset Form Helper
    fun resetForm() {
        productName = ""
        productModel = ""
        selectedSupplierId = null
        selectedSupplierName = ""
        buyingPriceText = ""
        quantityText = ""
        transportCostText = ""
        laborCostText = ""
        wrappingCostText = ""
        repairCostText = ""
    }

    Scaffold(
        floatingActionButton = {
            if (!showForm) {
                FloatingActionButton(
                    onClick = { showForm = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_purchase_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Purchase")
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (showForm) {
                // Scrollable buying entry form
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // Back Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showForm = false }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "নতুন পণ্য ক্রয় ভাউচার",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Product Details
                        item {
                            Text(
                                text = "পণ্যের বিবরণ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = productName,
                                onValueChange = { productName = it },
                                label = { Text("পণ্যের নাম / বিবরণ") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_product_name"),
                                singleLine = true
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = productModel,
                                onValueChange = { productModel = it },
                                label = { Text("মডেল / ক্যাটাগরি (ঐচ্ছিক)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_product_model"),
                                singleLine = true
                            )
                        }

                        // Supplier dropdown section
                        item {
                            Text(
                                text = "সরবরাহকারী (মহাজন) খাতা",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedCard(
                                        onClick = { dropdownExpanded = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (selectedSupplierName.isEmpty()) "সরবরাহকারী নির্বাচন করুন" else selectedSupplierName,
                                                fontSize = 14.sp,
                                                color = if (selectedSupplierName.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text("▼", fontSize = 11.sp)
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = dropdownExpanded,
                                        onDismissRequest = { dropdownExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.8f)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("নগদ অজ্ঞাত সরবরাহকারী") },
                                            onClick = {
                                                selectedSupplierId = 0
                                                selectedSupplierName = "নগদ সাপ্লায়ার"
                                                dropdownExpanded = false
                                            }
                                        )
                                        suppliers.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text(s.name) },
                                                onClick = {
                                                    selectedSupplierId = s.id
                                                    selectedSupplierName = s.name
                                                    dropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Shortcut button to register a new supplier
                                Button(
                                    onClick = { showAddSupplierDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "New Contact")
                                }
                            }
                        }

                        // Base Prices & Stock Metrics
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = buyingPriceText,
                                    onValueChange = { buyingPriceText = it },
                                    label = { Text("মূল ক্রয় দাম (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_buying_price"),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = quantityText,
                                    onValueChange = { quantityText = it },
                                    label = { Text("পরিমাণ (টি / কেজি)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_buying_qty"),
                                    singleLine = true
                                )
                            }
                        }

                        // Additional Expenses list
                        item {
                            Text(
                                text = "অতিরিক্ত খরচসমূহ (প্রকৃত ক্রয় মূল্য হিসাব)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = transportCostText,
                                        onValueChange = { transportCostText = it },
                                        label = { Text("পরিবহন / গাড়ি ভাড়া", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = laborCostText,
                                        onValueChange = { laborCostText = it },
                                        label = { Text("শ্রমিক / কুলি মজুরি", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = wrappingCostText,
                                        onValueChange = { wrappingCostText = it },
                                        label = { Text("প্যাকিং ও স্টিকার", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = repairCostText,
                                        onValueChange = { repairCostText = it },
                                        label = { Text("রক্ষণাবেক্ষণ / কাজ", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                            }
                        }

                        // Live Reactive Pricing Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "মোট প্রকৃত খরচ:",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "(ক্রয় দাম + অতিরিক্ত অনুষঙ্গ)",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "৳ ${String.format("%,.0f", calculatedTotalCost)}",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (quantity > 0) {
                                            val perItemCost = calculatedTotalCost / quantity
                                            Text(
                                                text = "প্রতি ইউনিটে: ৳ ${String.format("%,.1f", perItemCost)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(12.dp)) }
                    }

                    // Save Trigger Button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        tonalElevation = 8.dp
                    ) {
                        Button(
                            onClick = {
                                if (productName.isBlank()) {
                                    Toast.makeText(context, "দয়া করে পণ্যের নাম নিশ্চিত করুন", Toast.LENGTH_SHORT).show()
                                } else if (buyingPrice <= 0 || quantity <= 0) {
                                    Toast.makeText(context, "ক্রয় দাম ও পরিমাণ সঠিক হতে হবে", Toast.LENGTH_SHORT).show()
                                } else if (selectedSupplierName.isEmpty()) {
                                    Toast.makeText(context, "মহাজন বা নগদ খাত নির্বাচন করুন", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.recordPurchase(
                                        productName = productName,
                                        productModel = productModel.ifBlank { "ডিফল্ট" },
                                        supplierId = selectedSupplierId ?: 0,
                                        supplierName = selectedSupplierName,
                                        buyingPrice = buyingPrice,
                                        qty = quantity,
                                        transport = transportCost,
                                        labor = laborCost,
                                        wrapping = wrappingCost,
                                        repair = repairCost,
                                        onSuccess = {
                                            Toast.makeText(context, "ঐতিহাসিক ক্রয় ভাউচার সফলভাবে সংরক্ষণ হয়েছে!", Toast.LENGTH_SHORT).show()
                                            resetForm()
                                            showForm = false
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .height(52.dp)
                                .testTag("submit_purchase"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "ক্রয় এন্ট্রি সম্পন্ন করুন",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                // Historical Purchase Logs view
                if (purchases.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalMall,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "ক্রয়ের বিবরণী খাতা খালি!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "আপনার ব্যবসার পণ্য খরিদ রশিদ বা ক্রয় বাউচার সংরক্ষণ করতে নিচে '+' চিহ্নে চাপুন।",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "সকল ক্রয় বিবরণী",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(purchases) { item ->
                                PurchaseItemCard(purchase = item)
                            }
                        }
                    }
                }
            }

            // Quick dialog to add inline supplier
            if (showAddSupplierDialog) {
                AddSupplierDialog(
                    onDismiss = { showAddSupplierDialog = false },
                    onSave = { name, phone, initialDue ->
                        viewModel.addSupplier(name, phone, initialDue) {
                            selectedSupplierName = name
                            // Just pre-select a matching name.
                            // To look up id, we can listen or simply let the user run it.
                            Toast.makeText(context, "$name সরবরাহকারী তৈরি হয়েছে এবং প্রসিলেক্ট হযেছে", Toast.LENGTH_SHORT).show()
                            showAddSupplierDialog = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun PurchaseItemCard(purchase: PurchaseEntity) {
    val formatter = remember { SimpleDateFormat("hh:mm a, dd MMM yyyy", Locale.getDefault()) }
    val timeLabel = formatter.format(Date(purchase.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                Column {
                    Text(
                        text = purchase.productName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "মডেল: ${purchase.productModel}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${purchase.quantity} টি",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "মহাজন: ${purchase.supplierName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "সময়: $timeLabel",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "৳ ${String.format("%,.0f", purchase.totalCost)}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC2185B)
                    )
                    if (purchase.transportCost + purchase.laborCost + purchase.wrappingCost + purchase.repairCost > 0) {
                        Text(
                            text = "অতিরক্তি খরচ: ৳ ${String.format("%.0f", (purchase.transportCost + purchase.laborCost + purchase.wrappingCost + purchase.repairCost))}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddSupplierDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, initialDue: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var initialDueText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "নতুন পাইকারি মহাজন যুক্ত করুন",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("মহাজনের নাম") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = initialDueText,
                    onValueChange = { initialDueText = it },
                    label = { Text("আগের দেনা / বাকি (৳ - ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val initialDue = initialDueText.toDoubleOrNull() ?: 0.0
                        onSave(name, phone.ifBlank { "N/A" }, initialDue)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("যুক্ত করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
