package com.example.presentation.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PurchaseEntity
import com.example.data.model.SaleEntity
import com.example.presentation.viewmodel.DashboardState
import com.example.presentation.viewmodel.SyncState
import com.example.presentation.viewmodel.TallyViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardPage(
    viewModel: TallyViewModel,
    onNavigateToTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dashboard by viewModel.dashboardState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()

    // Combine recent operations for feeds
    val recentItems = remember(sales, purchases) {
        val merged = mutableListOf<TallyOperation>()
        merged.addAll(sales.take(5).map { TallyOperation.Sale(it) })
        merged.addAll(purchases.take(5).map { TallyOperation.Purchase(it) })
        merged.sortByDescending { it.timestamp }
        merged.take(5)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Cloud Sync Status Bar
        item {
            SyncProgressBar(syncState = syncState, onSyncClick = { viewModel.syncAllWithCloud() })
        }

        // 2. High Value Business Summary Grid
        item {
            Text(
                text = "আজকের হিসাব সারসংক্ষেপ",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            BusinessMetricsGrid(dashboard = dashboard)
        }

        // 3. Quick Action Shortcut Grid
        item {
            Text(
                text = "দ্রুত খাতা এন্ট্রি",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            QuickActionsBar(onNavigateToTab = onNavigateToTab)
        }

        // 4. Activity Logs (হিসাব ফিড)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "সাম্প্রতিক লেনদেন সমূহ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { onNavigateToTab(1) /* Purchases tab */ }) {
                    Text("সব দেখুন", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (recentItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "No transaction yet",
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "কোনো লেনদেনের তথ্য পাওয়া যায়নি।",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "আজকের প্রথম ক্রয় বা বিক্রয় নিবন্ধন করুন!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(recentItems) { op ->
                OperationLogItem(op = op)
            }
        }
    }
}

@Composable
fun SyncProgressBar(
    syncState: SyncState,
    onSyncClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_panel"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (syncState) {
                is SyncState.Syncing -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            when (syncState) {
                                is SyncState.Syncing -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                is SyncState.Success -> Color(0xFFE8F5E9)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (syncState) {
                        is SyncState.Syncing -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        is SyncState.Success -> Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Synced Successfully",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(22.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = "Cloud Status",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    val statusText = when (syncState) {
                        is SyncState.Syncing -> "ক্লাউডে তথ্য সিঙ্ক হচ্ছে..."
                        is SyncState.Success -> "সব তথ্য ক্লাউডে সিঙ্ক হয়েছে!"
                        else -> "অফলাইন স্টোর সচল (সহজ ব্যাকআপ)"
                    }
                    val tipText = when (syncState) {
                        is SyncState.Syncing -> "দয়া করে অপেক্ষা করুন, সার্ভার কানেকশন পরীক্ষা করা হচ্ছে"
                        is SyncState.Success -> "আজকের সব খাতা ও স্টক ডেভেলেপার ফায়ারস্টোরে আপলোড হয়েছে"
                        else -> "ফায়ারবেস ক্লাউডের সাথে যুক্ত করুন"
                    }
                    Text(
                        text = statusText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tipText,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (syncState is SyncState.Idle) {
                IconButton(
                    onClick = onSyncClick,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .size(36.dp)
                        .testTag("sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Sync Now",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BusinessMetricsGrid(dashboard: DashboardState) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "মোট বিক্রি (নগদ)",
                value = dashboard.totalSales,
                imageVector = Icons.Default.MonetizationOn,
                containerColor = Color(0xFFD8E2FF),
                contentColor = Color(0xFF001A41),
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                title = "মোট নিট লাভ",
                value = dashboard.totalProfit,
                imageVector = Icons.Default.ShowChart,
                containerColor = Color(0xFFD2F4D3),
                contentColor = Color(0xFF052105),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "মোট পাওনা (বাকি)",
                value = dashboard.totalCustomerDue,
                imageVector = Icons.Default.AccountBalanceWallet,
                containerColor = Color(0xFFFFDAD6),
                contentColor = Color(0xFF410002),
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                title = "মোট দেনা (মহাজন)",
                value = dashboard.totalSupplierDue,
                imageVector = Icons.Default.BusinessCenter,
                containerColor = Color(0xFFE3E2E6),
                contentColor = Color(0xFF1B1B1F),
                modifier = Modifier.weight(1f)
            )
        }

        // Global Inventory Metrics Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = "Stock",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "ইনভেন্টরি আইটেম স্টক সংখ্যা",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "মোট পণ্য ধরণ: ${dashboard.uniqueProductsCount} টি",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
                Text(
                    text = "${dashboard.totalStockCount} টি সামগ্রী",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: Double,
    imageVector: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(110.dp)
            .testTag("metric_${title.take(5)}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = "৳ ${String.format("%,.0f", value)}",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
fun QuickActionsBar(onNavigateToTab: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionItem(
            label = "নতুন বিক্রি",
            icon = Icons.Default.AddShoppingCart,
            backgroundColor = MaterialTheme.colorScheme.primary,
            iconColor = Color.White,
            modifier = Modifier.weight(1f),
            onClick = { onNavigateToTab(2) } // Sales Tab
        )

        QuickActionItem(
            label = "পণ্য ক্রয়",
            icon = Icons.Default.LocalMall,
            backgroundColor = Color(0xFFE3E2E6),
            iconColor = Color(0xFF1C1B1F),
            modifier = Modifier.weight(1f),
            onClick = { onNavigateToTab(1) } // Purchases Tab
        )

        QuickActionItem(
            label = "ক্রেতা খাতা",
            icon = Icons.Default.GroupAdd,
            backgroundColor = Color(0xFFD8E2FF),
            iconColor = Color(0xFF001A41),
            modifier = Modifier.weight(1f),
            onClick = { onNavigateToTab(4) } // Contacts Tab
        )
    }
}

@Composable
fun QuickActionItem(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .height(84.dp)
            .testTag("action_${label}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = iconColor
            )
        }
    }
}

sealed class TallyOperation {
    abstract val timestamp: Long
    abstract val label: String

    data class Sale(val data: SaleEntity) : TallyOperation() {
        override val timestamp = data.timestamp
        override val label = "বিক্রি"
    }

    data class Purchase(val data: PurchaseEntity) : TallyOperation() {
        override val timestamp = data.timestamp
        override val label = "ক্রয়"
    }
}

@Composable
fun OperationLogItem(op: TallyOperation) {
    val formatter = remember { SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()) }
    val timeLabel = formatter.format(Date(op.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (op is TallyOperation.Sale) Color(0xFFE8F5E9) else Color(0xFFFCE4EC)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (op is TallyOperation.Sale) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        contentDescription = null,
                        tint = if (op is TallyOperation.Sale) Color(0xFF2E7D32) else Color(0xFFC2185B),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    val entityName = if (op is TallyOperation.Sale) {
                        op.data.productName
                    } else {
                        (op as TallyOperation.Purchase).data.productName
                    }
                    val qty = if (op is TallyOperation.Sale) op.data.quantity else (op as TallyOperation.Purchase).data.quantity

                    Text(
                        text = entityName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${op.label} • পরিমাণ: $qty টি • $timeLabel",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val amount = if (op is TallyOperation.Sale) op.data.sellingPrice else (op as TallyOperation.Purchase).data.totalCost
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (op is TallyOperation.Sale) "+" else "-"}৳${String.format("%,.0f", amount)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (op is TallyOperation.Sale) Color(0xFF2E7D32) else Color(0xFFC2185B)
                )
                if (op is TallyOperation.Sale && op.data.paymentType == "DUE" && op.data.dueAmount > 0) {
                    AssistChip(
                        onClick = {},
                        label = { Text("বাকি", fontSize = 9.sp, color = Color(0xFFD32F2F)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xFFFFEBEE))
                    )
                }
            }
        }
    }
}
