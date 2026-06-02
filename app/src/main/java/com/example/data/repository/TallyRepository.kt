package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class TallyRepository(private val db: AppDatabase) {
    private val supplierDao = db.supplierDao()
    private val customerDao = db.customerDao()
    private val productDao = db.productDao()
    private val purchaseDao = db.purchaseDao()
    private val saleDao = db.saleDao()

    // Reactive Flows for Live UI
    val suppliers: Flow<List<SupplierEntity>> = supplierDao.getAllSuppliers()
    val customers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()
    val products: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val purchases: Flow<List<PurchaseEntity>> = purchaseDao.getAllPurchases()
    val sales: Flow<List<SaleEntity>> = saleDao.getAllSales()

    // CRUD Suppliers
    suspend fun addSupplier(name: String, phone: String, initialDue: Double = 0.0): Long {
        return supplierDao.insertSupplier(SupplierEntity(name = name, phone = phone, totalDue = initialDue))
    }

    suspend fun updateSupplier(supplier: SupplierEntity) {
        supplierDao.updateSupplier(supplier)
    }

    suspend fun deleteSupplier(supplier: SupplierEntity) {
        supplierDao.deleteSupplier(supplier)
    }

    // CRUD Customers
    suspend fun addCustomer(name: String, phone: String, initialDue: Double = 0.0): Long {
        return customerDao.insertCustomer(CustomerEntity(name = name, phone = phone, totalDue = initialDue))
    }

    suspend fun updateCustomer(customer: CustomerEntity) {
        customerDao.updateCustomer(customer)
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.deleteCustomer(customer)
    }

    // Product updates
    suspend fun addProduct(name: String, model: String, stockQuantity: Int, averageCost: Double): Long {
        return productDao.insertProduct(ProductEntity(name = name, model = model, stockQuantity = stockQuantity, averageCost = averageCost))
    }

    suspend fun updateProduct(product: ProductEntity) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.deleteProduct(product)
    }

    // Advanced Purchase Entry Transaction with Expense Cost-Averaging
    suspend fun recordPurchase(
        productName: String,
        productModel: String,
        supplierId: Int,
        supplierName: String,
        buyingPrice: Double,
        qty: Int,
        transport: Double,
        labor: Double,
        wrapping: Double,
        repair: Double
    ) {
        db.withTransaction {
            val totalCostOfPurchaseBatch = buyingPrice + transport + labor + wrapping + repair
            val unitTotalCost = if (qty > 0) totalCostOfPurchaseBatch / qty else 0.0

            // Query existing products to find if this product & model combination already exists
            val existingProducts = productDao.getAllProductsDirect()
            var targetProduct = existingProducts.find {
                it.name.equals(productName, ignoreCase = true) && it.model.equals(productModel, ignoreCase = true)
            }

            val pId: Int
            if (targetProduct == null) {
                val newProduct = ProductEntity(
                    name = productName,
                    model = productModel,
                    stockQuantity = qty,
                    averageCost = unitTotalCost
                )
                pId = productDao.insertProduct(newProduct).toInt()
            } else {
                pId = targetProduct.id
                val oldQty = targetProduct.stockQuantity
                val oldAvg = targetProduct.averageCost
                val newQty = oldQty + qty
                val newAvgCost = if (newQty > 0) {
                    ((oldQty * oldAvg) + (qty * unitTotalCost)) / newQty
                } else {
                    0.0
                }
                targetProduct = targetProduct.copy(
                    stockQuantity = newQty,
                    averageCost = newAvgCost
                )
                productDao.updateProduct(targetProduct)
            }

            // Insert the purchase entry
            val purchase = PurchaseEntity(
                productId = pId,
                productName = productName,
                productModel = productModel,
                supplierId = supplierId,
                supplierName = supplierName,
                buyingPrice = buyingPrice,
                transportCost = transport,
                laborCost = labor,
                wrappingCost = wrapping,
                repairCost = repair,
                totalCost = totalCostOfPurchaseBatch,
                quantity = qty
            )
            purchaseDao.insertPurchase(purchase)
        }
    }

    // Sales Entry Module
    suspend fun recordSale(
        productId: Int,
        productName: String,
        customerId: Int?,
        customerName: String?,
        qty: Int,
        sellingPricePerUnit: Double,
        paidFromSale: Double,
        paymentType: String // CASH or DUE
    ): Boolean {
        return db.withTransaction {
            val product = productDao.getProductById(productId) ?: return@withTransaction false
            if (product.stockQuantity < qty) {
                return@withTransaction false // Insufficient inventory
            }

            val totalSellingPrice = sellingPricePerUnit * qty
            val totalPurchaseCost = product.averageCost * qty
            val totalProfit = totalSellingPrice - totalPurchaseCost

            val dueAmount = if (paymentType == "DUE") {
                (totalSellingPrice - paidFromSale).coerceAtLeast(0.0)
            } else {
                0.0
            }

            // 1. Reduce stock level
            val updatedProduct = product.copy(
                stockQuantity = product.stockQuantity - qty
            )
            productDao.updateProduct(updatedProduct)

            // 2. Adjust customer due balance
            if (paymentType == "DUE" && customerId != null && dueAmount > 0) {
                val customer = customerDao.getCustomerById(customerId)
                if (customer != null) {
                    customerDao.updateCustomer(
                        customer.copy(totalDue = customer.totalDue + dueAmount)
                    )
                }
            }

            // 3. Save the Sale record
            val sale = SaleEntity(
                productId = productId,
                productName = productName,
                customerId = customerId,
                customerName = customerName,
                quantity = qty,
                sellingPrice = totalSellingPrice,
                purchaseTotalCost = totalPurchaseCost,
                profit = totalProfit,
                paymentType = paymentType,
                dueAmount = dueAmount
            )
            saleDao.insertSale(sale)
            true
        }
    }

    // Collect Customer Payment
    suspend fun collectCustomerPayment(customerId: Int, amount: Double) {
        db.withTransaction {
            val customer = customerDao.getCustomerById(customerId)
            if (customer != null) {
                val updatedDue = (customer.totalDue - amount).coerceAtLeast(0.0)
                customerDao.updateCustomer(customer.copy(totalDue = updatedDue))
            }
        }
    }

    // Pay Supplier Balance
    suspend fun paySupplierBalance(supplierId: Int, amount: Double) {
        db.withTransaction {
            val supplier = supplierDao.getSupplierById(supplierId)
            if (supplier != null) {
                val updatedDue = (supplier.totalDue - amount).coerceAtLeast(0.0)
                supplierDao.updateSupplier(supplier.copy(totalDue = updatedDue))
            }
        }
    }

    // Simulated Firestore/Cloud Sync Coordinator
    suspend fun syncAllLocalDataWithCloud(): Boolean {
        // Here we simulate uploading all un-synced database entities to firestore
        db.withTransaction {
            // Read direct versions
            val unSyncedSuppliers = db.supplierDao().getUnsyncedDirect()
            unSyncedSuppliers.forEach {
                db.supplierDao().updateSupplier(it.copy(isSynced = true))
            }
            val unSyncedCustomers = db.customerDao().getUnsyncedDirect()
            unSyncedCustomers.forEach {
                db.customerDao().updateCustomer(it.copy(isSynced = true))
            }
            val unSyncedProducts = db.productDao().getUnsyncedDirect()
            unSyncedProducts.forEach {
                db.productDao().updateProduct(it.copy(isSynced = true))
            }
        }
        return true
    }
}
