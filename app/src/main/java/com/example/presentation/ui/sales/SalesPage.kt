package com.example.presentation.ui.sales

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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowBack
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
import com.example.data.model.CustomerEntity
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.presentation.viewmodel.TallyViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesPage(
    viewModel: TallyViewModel,
    modifier: Modifier = Modifier
) {
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showForm by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    // Form inputs state
    var selectedProductId by remember { mutableStateOf<Int?>(null) }
    var selectedProductName by remember { mutableStateOf("") }
    var selectedProductCost by remember { mutableStateOf(0.0) }
    var selectedProductStock by remember { mutableStateOf(0) }

    var selectedCustomerId by remember { mutableStateOf<Int?>(null) }
    var selectedCustomerName by remember { mutableStateOf("") }

    var sellingPriceText by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    var paymentType by remember { mutableStateOf("CASH") } // CASH or DUE
    var paidAmountText by remember { mutableStateOf("") }

    // Reactive calculations
    val sellingPricePerUnit = sellingPriceText.toDoubleOrNull() ?: 0.0
    val quantity = quantityText.toIntOrNull() ?: 0
    val paidAmount = paidAmountText.toDoubleOrNull() ?: 0.0

    val totalBill = sellingPricePerUnit * quantity
    val totalEstimatedCost = selectedProductCost * quantity
    val estimatedProfit = if (quantity > 0 && selectedProductId != null) {
        totalBill - totalEstimatedCost
    } else {
        0.0
    }

    val dueAmount = if (paymentType == "DUE") {
        (totalBill - paidAmount).coerceAtLeast(0.0)
    } else {
        0.0
    }

    // Dropdowns
    var productDropdownExpanded by remember { mutableStateOf(false) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    // Reset Form Helpers
    fun resetForm() {
        selectedProductId = null
        selectedProductName = ""
        selectedProductCost = 0.0
        selectedProductStock = 0
        selectedCustomerId = null
        selectedCustomerName = ""
        sellingPriceText = ""
        quantityText = ""
        paymentType = "CASH"
        paidAmountText = ""
    }

    Scaffold(
        floatingActionButton = {
            if (!showForm) {
                FloatingActionButton(
                    onClick = { showForm = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_sale_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Sale")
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // Back Nav Bar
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
                            text = "নতুন বিক্রি রশিদ নিবন্ধন",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Product Dropdown Selection
                        item {
                            Text(
                                text = "বিক্রয় সামগ্রী নির্বাচন",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedCard(
                                    onClick = { productDropdownExpanded = true },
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
                                            text = if (selectedProductName.isEmpty()) "পণ্যের তালিকা থেকে নির্বাচন করুন" else "$selectedProductName (স্টক: $selectedProductStock টি)",
                                            fontSize = 14.sp,
                                            color = if (selectedProductName.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text("▼", fontSize = 11.sp)
                                    }
                                }

                                DropdownMenu(
                                    expanded = productDropdownExpanded,
                                    onDismissRequest = { productDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    val availableProducts = products.filter { it.stockQuantity > 0 }
                                    if (availableProducts.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("ইনভেন্টরিতে কোনো পণ্য অবশিষ্ট নেই!") },
                                            onClick = { productDropdownExpanded = false }
                                        )
                                    } else {
                                        availableProducts.forEach { prod ->
                                            DropdownMenuItem(
                                                text = { Text("${prod.name} (স্টক: ${prod.stockQuantity} টি / গড় ক্রয়: ৳${prod.averageCost.toInt()})") },
                                                onClick = {
                                                    selectedProductId = prod.id
                                                    selectedProductName = prod.name
                                                    selectedProductCost = prod.averageCost
                                                    selectedProductStock = prod.stockQuantity
                                                    productDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Display product price guidelines
                        if (selectedProductId != null) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "গড় ক্রয় মূল্য: ৳ ${String.format("%,.1f", selectedProductCost)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                                        Text(text = "অবশিষ্ট স্টক: $selectedProductStock টি", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        // Customer Selection & Create Quick Shortcut for DUE
                        item {
                            Text(
                                text = "পেমেন্টের বিবরণী",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // Payment Type Tabs
                            TabRow(
                                selectedTabIndex = if (paymentType == "CASH") 0 else 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp)),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Tab(
                                    selected = paymentType == "CASH",
                                    onClick = { paymentType = "CASH" },
                                    text = { Text("নগদ পরিশোধ (Cash)", fontWeight = FontWeight.Bold) }
                                )
                                Tab(
                                    selected = paymentType == "DUE",
                                    onClick = { paymentType = "DUE" },
                                    text = { Text("বাকি খাতা (Due)", fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        // Customer Selector (Visible if DUE is selected)
                        if (paymentType == "DUE") {
                            item {
                                Text(
                                    text = "ক্রেতার খাতা নির্বাচন করুন",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedCard(
                                            onClick = { customerDropdownExpanded = true },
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
                                                    text = if (selectedCustomerName.isEmpty()) "গ্রাহক / ক্রেতা বাছাই করুন" else selectedCustomerName,
                                                    fontSize = 14.sp,
                                                    color = if (selectedCustomerName.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text("▼", fontSize = 11.sp)
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = customerDropdownExpanded,
                                            onDismissRequest = { customerDropdownExpanded = false },
                                            modifier = Modifier.fillMaxWidth(0.8f)
                                        ) {
                                            customers.forEach { c ->
                                                DropdownMenuItem(
                                                    text = { Text("${c.name} (বাকি: ৳${c.totalDue.toInt()})") },
                                                    onClick = {
                                                        selectedCustomerId = c.id
                                                        selectedCustomerName = c.name
                                                        customerDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Quick Button to Register Customer
                                    Button(
                                        onClick = { showAddCustomerDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "New Contact")
                                    }
                                }
                            }
                        }

                        // Inputs: Selling price & quantity
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = sellingPriceText,
                                    onValueChange = { sellingPriceText = it },
                                    label = { Text("বিক্রয় মূল্য (প্রতি পিস ৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_selling_price"),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = quantityText,
                                    onValueChange = { quantityText = it },
                                    label = { Text("সংখ্যা (টি)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_selling_qty"),
                                    singleLine = true
                                )
                            }
                        }

                        // Due Paid breakdown if DUE
                        if (paymentType == "DUE") {
                            item {
                                OutlinedTextField(
                                    value = paidAmountText,
                                    onValueChange = { paidAmountText = it },
                                    label = { Text("জমা পরিমাণ টাকা (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_paid_amount"),
                                    singleLine = true
                                )
                            }
                        }

                        // Summary & Live Net Profit Card!
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (estimatedProfit >= 0) {
                                        Color(0xFFE8F5E9) // soft light green for profit
                                    } else {
                                        Color(0xFFFFEBEE) // soft pink for loss
                                    }
                                )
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
                                                text = "মোট বিল (বিক্রয় মূল্য):",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (paymentType == "DUE" && dueAmount > 0) {
                                                Text(
                                                    text = "বাকি হিসেবে খাতায় উঠবে: ৳ ${String.format("%,.0f", dueAmount)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFC62828)
                                                )
                                            }
                                        }

                                        Text(
                                            text = "৳ ${String.format("%,.0f", totalBill)}",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Divider(modifier = Modifier.padding(vertical = 10.dp), thickness = 0.5.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "আন্দাজ মুনাফা (নিট লাভ):",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (estimatedProfit >= 0) Color(0xFF2E7D32) else Color(0xFFC2185B)
                                        )

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${if (estimatedProfit >= 0) "৳" else "-৳"} ${String.format("%,.1f", Math.abs(estimatedProfit))}",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (estimatedProfit >= 0) Color(0xFF2E7D32) else Color(0xFFC2185B)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(10.dp)) }
                    }

                    // Submission Bottom Tray
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        tonalElevation = 8.dp
                    ) {
                        Button(
                            onClick = {
                                if (selectedProductId == null) {
                                    Toast.makeText(context, "দয়া করে ইনভেন্টরি থেকে পণ্য নির্বাচন করুন", Toast.LENGTH_SHORT).show()
                                } else if (sellingPricePerUnit <= 0 || quantity <= 0) {
                                    Toast.makeText(context, "বিক্রয় মূল্য ও পরিমাণ সঠিক হতে হবে", Toast.LENGTH_SHORT).show()
                                } else if (paymentType == "DUE" && selectedCustomerId == null) {
                                    Toast.makeText(context, "বাকি বিক্রয়ের ক্ষেত্রে ক্রেতা বাছাই করা বাধ্যতামূলক", Toast.LENGTH_SHORT).show()
                                } else if (quantity > selectedProductStock) {
                                    Toast.makeText(context, "স্টকে অপর্যাপ্ত পণ্য! জাস্ট $selectedProductStock টি জমা আছে", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.recordSale(
                                        productId = selectedProductId!!,
                                        productName = selectedProductName,
                                        customerId = if (paymentType == "DUE") selectedCustomerId else null,
                                        customerName = if (paymentType == "DUE") selectedCustomerName else "নগদ ক্রেতা",
                                        qty = quantity,
                                        sellingPricePerUnit = sellingPricePerUnit,
                                        paidFromSale = if (paymentType == "DUE") paidAmount else totalBill,
                                        paymentType = paymentType,
                                        onSuccess = {
                                            Toast.makeText(context, "বিক্রয় মেমো সফলভাবে সম্পন্ন হয়েছে!", Toast.LENGTH_SHORT).show()
                                            resetForm()
                                            showForm = false
                                        },
                                        onError = { errorMsg ->
                                            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .height(52.dp)
                                .testTag("submit_sale"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "বিক্রি সম্পন্ন করুন",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                // Historical Sales logs list
                if (sales.isEmpty()) {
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
                                imageVector = Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "বিক্রয় রেজিস্টার খাতা খালি!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "আজকের দিনে কাস্টমারের কোনো পণ্য নগদ বা বাকিতে বিক্রি করতে নিচে '+' বোতামে চাপুন।",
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
                            text = "আজকের বিক্রয় রসিদ সমূহ",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(sales) { s ->
                                SaleItemCard(sale = s)
                            }
                        }
                    }
                }
            }

            // Quick Add Customer Dialog
            if (showAddCustomerDialog) {
                AddCustomerDialog(
                    onDismiss = { showAddCustomerDialog = false },
                    onSave = { name, phone, initialDue ->
                        viewModel.addCustomer(name, phone, initialDue) {
                            selectedCustomerName = name
                            Toast.makeText(context, "$name ক্রেতার একাউন্ট তৈরি এবং প্রসিলেক্ট হযেছে", Toast.LENGTH_SHORT).show()
                            showAddCustomerDialog = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SaleItemCard(sale: SaleEntity) {
    val formatter = remember { SimpleDateFormat("hh:mm a, dd MMM yyyy", Locale.getDefault()) }
    val timeLabel = formatter.format(Date(sale.timestamp))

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
                        text = sale.productName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (sale.paymentType == "CASH") "পেমেন্ট: নগদ (Cash)" else "ক্রেতা: ${sale.customerName ?: "N/A"}",
                        fontSize = 12.sp,
                        color = if (sale.paymentType == "CASH") Color(0xFF2E7D32) else Color(0xFFC2185B),
                        fontWeight = FontWeight.Bold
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
                        text = "${sale.quantity} পিস",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "মোট বিল: ৳ ${String.format("%,.0f", sale.sellingPrice)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (sale.paymentType == "DUE" && sale.dueAmount > 0) {
                        Text(
                            text = "খাতায় বাকি জমল: ৳ ${String.format("%,.0f", sale.dueAmount)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFD32F2F)
                        )
                    }
                    Text(
                        text = "সময়: $timeLabel",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                // Profit Display Badge
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "নিট লাভ: +৳${String.format("%,.0f", sale.profit)}",
                        fontSize = 13.sp,
                        color = if (sale.profit >= 0) Color(0xFF2E7D32) else Color(0xFFC2185B),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AddCustomerDialog(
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
                text = "নতুন ক্রেতা বা গ্রাহক নিবন্ধন করুন",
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
                    label = { Text("গ্রাহকের নাম") },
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
                    label = { Text("আগের পাওনা / খাতা বাকি (৳ - ঐচ্ছিক)") },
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
