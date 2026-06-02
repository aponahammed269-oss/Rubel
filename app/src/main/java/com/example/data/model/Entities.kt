package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val totalDue: Double = 0.0,
    val isSynced: Boolean = false
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val totalDue: Double = 0.0,
    val isSynced: Boolean = false
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val model: String,
    val stockQuantity: Int = 0,
    val averageCost: Double = 0.0, // Buying Price + additionals divided by quantity
    val isSynced: Boolean = false
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val productName: String,
    val productModel: String = "",
    val supplierId: Int,
    val supplierName: String,
    val buyingPrice: Double,
    val transportCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val wrappingCost: Double = 0.0,
    val repairCost: Double = 0.0,
    val totalCost: Double, // calculated: buyingPrice + transport + labor + wrapping + repair
    val quantity: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val productName: String,
    val customerId: Int? = null,
    val customerName: String? = null,
    val quantity: Int,
    val sellingPrice: Double,
    val purchaseTotalCost: Double,
    val profit: Double,
    val paymentType: String, // "CASH" or "DUE"
    val dueAmount: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)
