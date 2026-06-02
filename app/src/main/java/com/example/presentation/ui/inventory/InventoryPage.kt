package com.example.presentation.ui.inventory

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ProductEntity
import com.example.presentation.viewmodel.TallyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryPage(
    viewModel: TallyViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    var searchQueries by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Confirmation dialog state
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }

    // Filter products
    val filteredProducts = remember(products, searchQueries) {
        if (searchQueries.isBlank()) {
            products
        } else {
            products.filter {
                it.name.contains(searchQueries, ignoreCase = true) ||
                        it.model.contains(searchQueries, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "স্টক ও ইনভেন্টরি ম্যানেজমেন্ট",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Search Bar custom styled
        OutlinedTextField(
            value = searchQueries,
            onValueChange = { searchQueries = it },
            placeholder = { Text("পণ্যের নাম বা মডেল দিয়ে খুঁজুন...") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .testTag("inventory_search"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        if (filteredProducts.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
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
                        imageVector = Icons.Default.Inventory,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (products.isEmpty()) "ইনভেন্টরিতে কোনো পণ্য নেই!" else "পণ্যের সন্ধান পাওয়া যায়নি।",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (products.isEmpty()) "মহাজনের কাছ থেকে নতুন পণ্য খরিদ করে স্টক বৃদ্ধি করুন!" else "দয়া করে সঠিক বানান বা অন্য কী-ওয়ার্ড দিয়ে সার্চ করুন।",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredProducts) { prod ->
                    ProductStockCard(
                        product = prod,
                        onDeleteClick = { productToDelete = prod }
                    )
                }
            }
        }

        // Delete Confirm Dialog
        if (productToDelete != null) {
            AlertDialog(
                onDismissRequest = { productToDelete = null },
                title = { Text("পণ্য ডিলিট নিশ্চিত করুন", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
                text = { Text("আপনি কি সত্যিই '${productToDelete?.name}' স্টক তালিকা থেকে চিরতরে মুছে ফেলতে চান? আইটেম ডিলিট করলে এর পূর্বের হিসেব ক্ষতিগ্রস্ত হতে পারে।") },
                confirmButton = {
                    Button(
                        onClick = {
                            productToDelete?.let {
                                viewModel.deleteProduct(it)
                                Toast.makeText(context, "${it.name} ডিলিট সম্পন্ন হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                            productToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("ডিলিট")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { productToDelete = null }) {
                        Text("বাতিল")
                    }
                }
            )
        }
    }
}

@Composable
fun ProductStockCard(
    product: ProductEntity,
    onDeleteClick: () -> Unit
) {
    val totalStockValue = product.averageCost * product.stockQuantity
    val isLowStock = product.stockQuantity <= 5

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isLowStock && product.stockQuantity > 0) {
                Color(0xFFFFFDE7) // Warm organic warning yellow
            } else if (product.stockQuantity == 0) {
                Color(0xFFFFEBEE) // Urgent red empty stock alert
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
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
                        text = product.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "মডেল/ক্যাটাগরি: ${product.model}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Delete Icon
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Product",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "গড় ক্রয় দাম: ",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "৳ ${String.format("%,.1f", product.averageCost)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "স্টক মূলধন মূল্য: ",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "৳ ${String.format("%,.0f", totalStockValue)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Stock Badge with dynamic colors
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .background(
                                when {
                                    product.stockQuantity == 0 -> Color(0xFFD32F2F)
                                    isLowStock -> Color(0xFFFBC02D)
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (product.stockQuantity == 0) "স্টক শেষ!" else "স্টক: ${product.stockQuantity} টি",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLowStock && product.stockQuantity > 0) Color.Black else Color.White
                        )
                    }

                    if (isLowStock && product.stockQuantity > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Low Stock Alert",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "স্টক ফুরিয়ে আসছে!",
                                fontSize = 10.sp,
                                color = Color(0xFFE65100),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
