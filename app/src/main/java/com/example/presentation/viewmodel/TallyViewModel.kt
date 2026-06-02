package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.TallyRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    object Success : SyncState()
}

data class DashboardState(
    val totalSales: Double = 0.0,
    val totalProfit: Double = 0.0,
    val totalCustomerDue: Double = 0.0,
    val totalSupplierDue: Double = 0.0,
    val totalStockCount: Int = 0,
    val uniqueProductsCount: Int = 0
)

class TallyViewModel(private val repository: TallyRepository) : ViewModel() {

    // Lists
    val suppliers: StateFlow<List<SupplierEntity>> = repository.suppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseEntity>> = repository.purchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = repository.sales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Dashboard Calculation
    private val _dashboardState = MutableStateFlow(DashboardState())
    val dashboardState: StateFlow<DashboardState> = _dashboardState.asStateFlow()

    // Sync State
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        // Automatically re-compute dashboard when lists update
        combine(suppliers, customers, products, sales) { sList, cList, pList, saList ->
            val totalSalesValue = saList.sumOf { it.sellingPrice }
            val totalProfitValue = saList.sumOf { it.profit }
            val totalCustDue = cList.sumOf { it.totalDue }
            val totalSuppDue = sList.sumOf { it.totalDue }
            val stockTotal = pList.sumOf { it.stockQuantity }
            val uniqueProd = pList.size

            DashboardState(
                totalSales = totalSalesValue,
                totalProfit = totalProfitValue,
                totalCustomerDue = totalCustDue,
                totalSupplierDue = totalSuppDue,
                totalStockCount = stockTotal,
                uniqueProductsCount = uniqueProd
            )
        }
        .onEach { _dashboardState.value = it }
        .launchIn(viewModelScope)

        viewModelScope.launch {
            delay(1200)
            if (suppliers.value.isEmpty() && customers.value.isEmpty() && products.value.isEmpty()) {
                prepopulateWithTutorialData()
            }
        }
    }

    // Suppliers CRUD
    fun addSupplier(name: String, phone: String, initialDue: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addSupplier(name, phone, initialDue)
            onSuccess()
        }
    }

    fun updateSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            repository.updateSupplier(supplier)
        }
    }

    fun deleteSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            repository.deleteSupplier(supplier)
        }
    }

    // Customers CRUD
    fun addCustomer(name: String, phone: String, initialDue: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addCustomer(name, phone, initialDue)
            onSuccess()
        }
    }

    fun updateCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
        }
    }

    // Record Purchases (Buying)
    fun recordPurchase(
        productName: String,
        productModel: String,
        supplierId: Int,
        supplierName: String,
        buyingPrice: Double,
        qty: Int,
        transport: Double,
        labor: Double,
        wrapping: Double,
        repair: Double,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordPurchase(
                productName = productName,
                productModel = productModel,
                supplierId = supplierId,
                supplierName = supplierName,
                buyingPrice = buyingPrice,
                qty = qty,
                transport = transport,
                labor = labor,
                wrapping = wrapping,
                repair = repair
            )
            onSuccess()
        }
    }

    // Record Sales
    fun recordSale(
        productId: Int,
        productName: String,
        customerId: Int?,
        customerName: String?,
        qty: Int,
        sellingPricePerUnit: Double,
        paidFromSale: Double,
        paymentType: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val success = repository.recordSale(
                productId = productId,
                productName = productName,
                customerId = customerId,
                customerName = customerName,
                qty = qty,
                sellingPricePerUnit = sellingPricePerUnit,
                paidFromSale = paidFromSale,
                paymentType = paymentType
            )
            if (success) {
                onSuccess()
            } else {
                onError("স্টক পর্যাপ্ত নয় বা ভুল তথ্য দেওয়া হয়েছে।")
            }
        }
    }

    // Adjust outstanding dues
    fun collectCustomerPayment(customerId: Int, paymentAmount: Double) {
        viewModelScope.launch {
            repository.collectCustomerPayment(customerId, paymentAmount)
        }
    }

    fun paySupplierBalance(supplierId: Int, paymentAmount: Double) {
        viewModelScope.launch {
            repository.paySupplierBalance(supplierId, paymentAmount)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // Animated Mock Cloud Firestore Syncing
    fun syncAllWithCloud() {
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing
            // Simulate networking latency (1.5 seconds)
            delay(1500)
            repository.syncAllLocalDataWithCloud()
            _syncState.value = SyncState.Success
            // Return back to Idle state after 3 seconds of showing success checkmark
            delay(3000)
            _syncState.value = SyncState.Idle
        }
    }

    private suspend fun prepopulateWithTutorialData() {
        val sId1 = repository.addSupplier("করিম ব্রাদার্স (মহাজন)", "01712345678", 5000.0)
        val sId2 = repository.addSupplier("রহমান এন্ড সন্স", "01511223344", 0.0)

        val cId1 = repository.addCustomer("রহিম মিয়া (ক্রেতা)", "01812345678", 1200.0)
        val cId2 = repository.addCustomer("আরিফ আহমেদ", "01911889900", 0.0)

        repository.recordPurchase(
            productName = "মিনি সিলিং ফ্যান ২০ ইঞ্চি",
            productModel = "ইলেকট্রনিক্স",
            supplierId = sId1.toInt(),
            supplierName = "করিম ব্রাদার্স (মহাজন)",
            buyingPrice = 18000.0,
            qty = 10,
            transport = 150.0,
            labor = 50.0,
            wrapping = 0.0,
            repair = 0.0
        )

        repository.recordPurchase(
            productName = "এলইডি সুপার বাল্ব ১৫ ওয়াট",
            productModel = "বৈদ্যুতিক",
            supplierId = sId2.toInt(),
            supplierName = "রহমান এন্ড সন্স",
            buyingPrice = 7000.0,
            qty = 50,
            transport = 80.0,
            labor = 20.0,
            wrapping = 0.0,
            repair = 0.0
        )
    }

    // General ViewModel Factory for manual instantiation in MainActivity
    class Factory(private val repository: TallyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TallyViewModel::class.java)) {
                return TallyViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
