package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Movement
import com.example.data.model.Product
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Product::class, Movement::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun movementDao(): MovementDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "stockflow_database_v2"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed the 3 required test cases on launch
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedInitialData(database.productDao(), database.movementDao())
                    }
                }
            }
        }

        suspend fun seedInitialData(productDao: ProductDao, movementDao: MovementDao) {
            val standardProducts = listOf(
                // Caso 1 (Estable sin mermas): Lentes Modelo 2387T
                // I_0 = 40, S_safety = 10, L = 5, a = 1.2, b = 0, mu = 0
                // Resultado: t_crit = 25.00 días, H = +20.00 días, Estado: Normal
                Product(
                    sku = "LEN-2387T",
                    name = "Lentes Modelo 2387T",
                    category = "Óptica",
                    color = "Negro Mate",
                    size = "Estándar",
                    purchaseCost = 18.00,
                    salePrice = 59.90,
                    stockAvailable = 40,     // I_0 = 40
                    defectiveUnits = 0,      // mu = 0
                    originCountry = "China",
                    supplier = "Shenzhen Optics Co.",
                    safetyStock = 10.0,      // Reserva de Emergencia
                    leadTimeDays = 5.0,      // Tiempo de Importación
                    baseSalesRate = 1.2,     // Venta Diaria Regular (a)
                    peakSalesAmplitude = 0.0, // b = 0, A = 0
                    cycleDays = 7.0,
                    defectRateMu = 0.0,
                    notes = "Caso 1 (Estable sin mermas): t_crit = 25.00d, Holgura H = +20.00d. Estado: Normal"
                ),
                // Caso 2 (Con factor de merma): Lentes Modelo 81760
                // I_0 = 35, S_safety = 5, L = 10, a = 2.0, b = 0, mu = 0.01 (tasa 1% diario)
                // Integral: I(t) = 235*e^(-0.01t) - 200 => t_crit ≈ 13.66 días, H = +3.66 días, Estado: Normal
                Product(
                    sku = "LEN-81760",
                    name = "Lentes Modelo 81760",
                    category = "Óptica",
                    color = "Carey / Ámbar",
                    size = "Estándar",
                    purchaseCost = 22.00,
                    salePrice = 69.90,
                    stockAvailable = 35,     // I_0 = 35
                    defectiveUnits = 1,      // 1 merma registrada
                    originCountry = "China",
                    supplier = "Guangzhou Vision Tech",
                    safetyStock = 5.0,       // Reserva de Emergencia
                    leadTimeDays = 10.0,     // Tiempo de Importación
                    baseSalesRate = 2.0,     // Venta Diaria Regular (a)
                    peakSalesAmplitude = 0.0,
                    cycleDays = 7.0,
                    defectRateMu = 0.01,     // mu = 0.01 (1% diario)
                    notes = "Caso 2 (Con factor de merma): I(t) = 235*e^(-0.01t) - 200 => t_crit = 13.66d, H = +3.66d. Estado: Normal"
                ),
                // Caso 3 (Quiebre inminente de stock): Lentes Modelo 1208
                // I_0 = 30, S_safety = 5, L = 15, a = 2.5, b = 0, mu = 0
                // Resultado: t_crit = 10.00 días, H = -5.00 días => Alerta crítica: ORDENAR YA
                Product(
                    sku = "LEN-1208",
                    name = "Lentes Modelo 1208",
                    category = "Óptica",
                    color = "Plata Titanio",
                    size = "Estándar",
                    purchaseCost = 20.00,
                    salePrice = 65.00,
                    stockAvailable = 30,     // I_0 = 30
                    defectiveUnits = 0,      // mu = 0
                    originCountry = "China",
                    supplier = "Yiwu Glassware Market",
                    safetyStock = 5.0,       // Reserva de Emergencia
                    leadTimeDays = 15.0,     // Tiempo de Importación
                    baseSalesRate = 2.5,     // Venta Diaria Regular (a)
                    peakSalesAmplitude = 0.0,
                    cycleDays = 7.0,
                    defectRateMu = 0.0,
                    notes = "Caso 3 (Quiebre inminente): t_crit = 10.00d, Holgura H = -5.00d. Estado: ORDENAR YA"
                )
            )

            productDao.insertProducts(standardProducts)

            // Seed sample customer orders / movements
            val sampleMovements = listOf(
                Movement(
                    productId = 1,
                    productSku = "LEN-2387T",
                    productName = "Lentes Modelo 2387T",
                    type = "SALIDA",
                    quantity = 2,
                    unitPrice = 59.90,
                    customerDni = "72948192",
                    customerPhone = "+51 984 123 456",
                    shippingAddress = "Av. Javier Prado Este 2450, San Borja, Lima",
                    paymentMethod = "Yape / Plin",
                    orderStatus = "Entregado",
                    isDefectDiscard = false,
                    notes = "Venta regular en mostrador"
                ),
                Movement(
                    productId = 2,
                    productSku = "LEN-81760",
                    productName = "Lentes Modelo 81760",
                    type = "SALIDA",
                    quantity = 1,
                    unitPrice = 22.00,
                    customerDni = "MERMA",
                    customerPhone = "",
                    shippingAddress = "Almacén",
                    paymentMethod = "Pérdida",
                    orderStatus = "Entregado",
                    isDefectDiscard = true,
                    notes = "Marco quebrado en transporte (mu = 0.01)"
                ),
                Movement(
                    productId = 3,
                    productSku = "LEN-1208",
                    productName = "Lentes Modelo 1208",
                    type = "SALIDA",
                    quantity = 3,
                    unitPrice = 65.00,
                    customerDni = "10876543",
                    customerPhone = "+51 998 765 432",
                    shippingAddress = "Calle Las Flores 312, Arequipa (Agencia Olva)",
                    paymentMethod = "Transferencia",
                    orderStatus = "Enviado",
                    isDefectDiscard = false,
                    notes = "Envío urgente a provincia"
                )
            )

            for (m in sampleMovements) {
                movementDao.insertMovement(m)
            }
        }
    }
}
