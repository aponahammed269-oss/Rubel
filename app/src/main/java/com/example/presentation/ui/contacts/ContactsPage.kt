package com.example.presentation.ui.contacts

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.*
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
import com.example.data.model.SupplierEntity
import com.example.presentation.ui.purchase.AddSupplierDialog
import com.example.presentation.ui.sales.AddCustomerDialog
import com.example.presentation.viewmodel.TallyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsPage(
    viewModel: TallyViewModel,
    modifier: Modifier = Modifier
) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Customers, 1 = Suppliers

    // Quick Add Modals
    var showAddCustomer by remember { mutableStateOf(false) }
    var showAddSupplier by remember { mutableStateOf(false) }

    // Dues Collect/Pay Action Modal
    var activeCustomerForPayment by remember { mutableStateOf<CustomerEntity?>(null) }
    var activeSupplierForPayment by remember { mutableStateOf<SupplierEntity?>(null) }

    // Delete confirm dialogue states
    var customerToDelete by remember { mutableStateOf<CustomerEntity?>(null) }
    var supplierToDelete by remember { mutableStateOf<SupplierEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedSubTab == 0) showAddCustomer = true else showAddSupplier = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_contact_fab")
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add Contact")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "গ্রাহক ও মহাজন খাতা",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Sub tabs
            TabRow(
                selectedTabIndex = selectedSubTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(8.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("গ্রাহক (খদ্দের) খাতা", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("পাইকারি (মহাজন) খাতা", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
            }

            if (selectedSubTab == 0) {
                // Customer screen
                if (customers.isEmpty()) {
                    EmptyContactsState(msg = "গ্রাহক খাতা সম্পূর্ণ খালি!", detail = "নতুন কাস্টমার বা খদ্দের যুক্ত করতে নিচের '+' ক্লিক করুন।")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(customers) { cust ->
                            CustomerItemRow(
                                customer = cust,
                                onCollectClick = { activeCustomerForPayment = cust },
                                onDeleteClick = { customerToDelete = cust }
                            )
                        }
                    }
                }
            } else {
                // Supplier Screen
                if (suppliers.isEmpty()) {
                    EmptyContactsState(msg = "মহাজন দেনা খাতা সম্পূর্ণ খালি!", detail = "পাইকারি বিক্রেতা বা সাপ্লায়ারদের হিসাব এখানে যুক্ত হবে।")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(suppliers) { supp ->
                            SupplierItemRow(
                                supplier = supp,
                                onPayClick = { activeSupplierForPayment = supp },
                                onDeleteClick = { supplierToDelete = supp }
                            )
                        }
                    }
                }
            }
        }

        // --- Dialog overlays ---

        // Add customer
        if (showAddCustomer) {
            AddCustomerDialog(
                onDismiss = { showAddCustomer = false },
                onSave = { name, phone, initialDue ->
                    viewModel.addCustomer(name, phone, initialDue) {
                        Toast.makeText(context, "$name ক্রেতার একাউন্ট সম্পন্ন হয়েছে", Toast.LENGTH_SHORT).show()
                        showAddCustomer = false
                    }
                }
            )
        }

        // Add supplier
        if (showAddSupplier) {
            AddSupplierDialog(
                onDismiss = { showAddSupplier = false },
                onSave = { name, phone, initialDue ->
                    viewModel.addSupplier(name, phone, initialDue) {
                        Toast.makeText(context, "$name সরবরাহকারী যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                        showAddSupplier = false
                    }
                }
            )
        }

        // Customer due collection dialog
        if (activeCustomerForPayment != null) {
            DueActionDialog(
                title = "গ্রাহক টাকা আদায় (কালেকশন)",
                name = activeCustomerForPayment!!.name,
                phone = activeCustomerForPayment!!.phone,
                outstandingDue = activeCustomerForPayment!!.totalDue,
                isPayment = false, // Collect
                onDismiss = { activeCustomerForPayment = null },
                onSubmit = { amount ->
                    viewModel.collectCustomerPayment(activeCustomerForPayment!!.id, amount)
                    Toast.makeText(context, "৳${amount.toInt()} আদায় সম্পন্ন হয়েছে!", Toast.LENGTH_SHORT).show()
                    activeCustomerForPayment = null
                }
            )
        }

        // Supplier payment dispatch dialog
        if (activeSupplierForPayment != null) {
            DueActionDialog(
                title = "মহাজন দেনা পরিশোধ ভাউচার",
                name = activeSupplierForPayment!!.name,
                phone = activeSupplierForPayment!!.phone,
                outstandingDue = activeSupplierForPayment!!.totalDue,
                isPayment = true, // Pay
                onDismiss = { activeSupplierForPayment = null },
                onSubmit = { amount ->
                    viewModel.paySupplierBalance(activeSupplierForPayment!!.id, amount)
                    Toast.makeText(context, "৳${amount.toInt()} পরিশোধ সম্পন্ন হয়েছে!", Toast.LENGTH_SHORT).show()
                    activeSupplierForPayment = null
                }
            )
        }

        // Confirm delete customer
        if (customerToDelete != null) {
            AlertDialog(
                onDismissRequest = { customerToDelete = null },
                title = { Text("ক্রেতা মুছে ফেলুন", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
                text = { Text("আপনি কি সত্যিই '${customerToDelete?.name}' কে ডিলিট করতে চান? ডিলিট করলে ওনার সম্পূর্ণ বকেয়া হিসেব মুছে যাবে।") },
                confirmButton = {
                    Button(
                        onClick = {
                            customerToDelete?.let {
                                viewModel.deleteCustomer(it)
                                Toast.makeText(context, "${it.name} ডিলিট সম্পন্ন হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                            customerToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("মুছে ফেলুন")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { customerToDelete = null }) {
                        Text("বাতিল")
                    }
                }
            )
        }

        // Confirm delete supplier
        if (supplierToDelete != null) {
            AlertDialog(
                onDismissRequest = { supplierToDelete = null },
                title = { Text("মহাজন মুছে ফেলুন", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
                text = { Text("আপনি কি সত্যিই '${supplierToDelete?.name}' কে ডিলিট করতে চান? ওনার দেনা পরিশোধ বিবরণী মুছে যাবে।") },
                confirmButton = {
                    Button(
                        onClick = {
                            supplierToDelete?.let {
                                viewModel.deleteSupplier(it)
                                Toast.makeText(context, "${it.name} এবং তার হিসাব মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                            supplierToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("মুছে ফেলুন")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { supplierToDelete = null }) {
                        Text("বাতিল")
                    }
                }
            )
        }
    }
}

@Composable
fun EmptyContactsState(msg: String, detail: String) {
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
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PeopleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = msg,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = detail,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun CustomerItemRow(
    customer: CustomerEntity,
    onCollectClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_card_${customer.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFFE3F2FD), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF1565C0),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = customer.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "Phone",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = customer.phone,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Call and Delete Actions
                Row {
                    if (customer.phone != "N/A" && customer.phone.isNotBlank()) {
                        IconButton(onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "ফোন ডায়াল করার কোনো অ্যাপ খুঁজে পাওয়া যায়নি। নম্বর: ${customer.phone}", Toast.LENGTH_LONG).show()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Customer",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "বাকি পাওনা খাতা:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳ ${String.format("%,.0f", customer.totalDue)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = if (customer.totalDue > 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                    )
                }

                // Collection payment register button
                Button(
                    onClick = onCollectClick,
                    enabled = customer.totalDue > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("টাকা আদায় করুন", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SupplierItemRow(
    supplier: SupplierEntity,
    onPayClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("supplier_card_${supplier.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFFFFF3E0), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Store,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = supplier.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "Phone",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = supplier.phone,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row {
                    if (supplier.phone != "N/A" && supplier.phone.isNotBlank()) {
                        IconButton(onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${supplier.phone}"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "ফোন ডায়াল করার কোনো অ্যাপ খুঁজে পাওয়া যায়নি। নম্বর: ${supplier.phone}", Toast.LENGTH_LONG).show()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Supplier",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "বাকি দেনা খাতা:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳ ${String.format("%,.0f", supplier.totalDue)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = if (supplier.totalDue > 0) Color(0xFFD84315) else Color(0xFF2E7D32)
                    )
                }

                // Pay supplier button
                Button(
                    onClick = onPayClick,
                    enabled = supplier.totalDue > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(imageVector = Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("মহাজন পরিশোধ", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DueActionDialog(
    title: String,
    name: String,
    phone: String,
    outstandingDue: Double,
    isPayment: Boolean, // false = customer money collect, true = payment made to supplier
    onDismiss: () -> Unit,
    onSubmit: (amount: Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    val enteredAmt = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "নাম: $name", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = "মোবাইল: $phone", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "আগের মোট বাকি: ৳ ${String.format("%,.0f", outstandingDue)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (isPayment) "পরিশোধ পরিমাণ টাকা (৳)" else "আদায়কৃত টাকা (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_due_amount"),
                    singleLine = true
                )

                if (enteredAmt > outstandingDue) {
                    Text(
                        text = "শতর্কতা: পরিশোধিত পরিমাণ বকেয়া বাকি দাম অতিক্রম করছে!",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (enteredAmt > 0) {
                        onSubmit(enteredAmt)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isPayment) "পরিশোধ করুন" else "আদায় করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
