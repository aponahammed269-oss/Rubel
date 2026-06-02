package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.TallyRepository
import com.example.presentation.ui.dashboard.DashboardPage
import com.example.presentation.ui.purchase.PurchasePage
import com.example.presentation.ui.sales.SalesPage
import com.example.presentation.ui.inventory.InventoryPage
import com.example.presentation.ui.contacts.ContactsPage
import com.example.presentation.viewmodel.TallyViewModel
import com.example.ui.theme.MyApplicationTheme

enum class Screen(val title: String, val icon: ImageVector) {
    DASHBOARD("ড্যাশবোর্ড", Icons.Filled.Dashboard),
    PURCHASES("ক্রয় খাতা", Icons.Filled.LocalMall),
    SALES("বিক্রি খাতা", Icons.Filled.ShoppingCart),
    INVENTORY("স্টক", Icons.Filled.Inventory),
    CONTACTS("খাতা", Icons.Filled.People)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize databases and repositories under Clean Architecture principles
        val db = AppDatabase.getDatabase(applicationContext)
        val repository = TallyRepository(db)
        
        // 2. Build TallyViewModel through custom Factory provider
        val viewModel = ViewModelProvider(
            this,
            TallyViewModel.Factory(repository)
        )[TallyViewModel::class.java]

        setContent {
            MyApplicationTheme {
                AppMainScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppMainScreen(viewModel: TallyViewModel) {
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "হ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "সহজ হিসাব খাতা",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE3E2E6), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LAL KHATA PRO",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1C1B1F)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.testTag("app_top_bar")
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars,
                modifier = Modifier.testTag("app_bottom_bar")
            ) {
                Screen.values().forEach { screen ->
                    NavigationBarItem(
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        
        // Render content pages smoothly depending on selected navigation tab
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (currentScreen) {
                Screen.DASHBOARD -> DashboardPage(
                    viewModel = viewModel,
                    onNavigateToTab = { index ->
                        currentScreen = when (index) {
                            1 -> Screen.PURCHASES
                            2 -> Screen.SALES
                            4 -> Screen.CONTACTS
                            else -> Screen.DASHBOARD
                        }
                    }
                )
                Screen.PURCHASES -> PurchasePage(viewModel = viewModel)
                Screen.SALES -> SalesPage(viewModel = viewModel)
                Screen.INVENTORY -> InventoryPage(viewModel = viewModel)
                Screen.CONTACTS -> ContactsPage(viewModel = viewModel)
            }
        }
    }
}
