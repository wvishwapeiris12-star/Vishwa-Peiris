package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [PartEntity::class, InvoiceEntity::class, InvoiceItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun billingDao(): BillingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vishwa_spare_parts_db"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialParts(database.billingDao())
                    }
                }
            }

            suspend fun populateInitialParts(dao: BillingDao) {
                val defaultParts = listOf(
                    PartEntity(name = "Engine Oil 20W50 1L", nameSinhala = "එන්ජින් ඔයිල් 20W50", defaultPrice = 2800.0, category = "Oils & Fluids", code = "OIL-20W50", isPopular = true),
                    PartEntity(name = "Oil Filter", nameSinhala = "ඔයිල් ෆිල්ටර්", defaultPrice = 650.0, category = "Filters", code = "FLT-OIL", isPopular = true),
                    PartEntity(name = "Spark Plug CPR8EA", nameSinhala = "ස්පාර්ක් ප්ලග්", defaultPrice = 1200.0, category = "Electrical", code = "SPK-01", isPopular = true),
                    PartEntity(name = "Brake Shoe Set Rear", nameSinhala = "බ්‍රේක් ෂූ සෙට්", defaultPrice = 1850.0, category = "Brakes", code = "BRK-R", isPopular = true),
                    PartEntity(name = "Brake Pad Front", nameSinhala = "ඉදිරිපස බ්‍රේක් පෑඩ්", defaultPrice = 1650.0, category = "Brakes", code = "BRK-F", isPopular = true),
                    PartEntity(name = "Chain & Sprocket Kit", nameSinhala = "චේන් ස්ප්‍රොකට් කිට්", defaultPrice = 6500.0, category = "Drive Train", code = "CHN-KIT", isPopular = true),
                    PartEntity(name = "Clutch Cable", nameSinhala = "ක්ලච් කේබල්", defaultPrice = 750.0, category = "Cables", code = "CBL-CLT", isPopular = true),
                    PartEntity(name = "Brake Cable", nameSinhala = "බ්‍රේක් කේබල්", defaultPrice = 750.0, category = "Cables", code = "CBL-BRK", isPopular = true),
                    PartEntity(name = "Battery 12V 5Ah", nameSinhala = "බැටරි 12V", defaultPrice = 8900.0, category = "Electrical", code = "BAT-12V5A", isPopular = true),
                    PartEntity(name = "Headlight Bulb 12V 35W", nameSinhala = "හෙඩ්ලයිට් බල්බ්", defaultPrice = 850.0, category = "Electrical", code = "BLB-HL", isPopular = true),
                    PartEntity(name = "Air Filter Element", nameSinhala = "එයාර් ෆිල්ටර්", defaultPrice = 1250.0, category = "Filters", code = "FLT-AIR", isPopular = false),
                    PartEntity(name = "Side Mirror Pair", nameSinhala = "සයිඩ් මිරර් යුගල", defaultPrice = 2200.0, category = "Body", code = "MIR-PR", isPopular = false),
                    PartEntity(name = "Tube 3.00-17", nameSinhala = "ටියුබ් 3.00-17", defaultPrice = 1450.0, category = "Tyres & Tubes", code = "TUB-17", isPopular = false),
                    PartEntity(name = "Horn Set 12V", nameSinhala = "හෝන් සෙට්", defaultPrice = 2400.0, category = "Electrical", code = "HRN-12V", isPopular = false),
                    PartEntity(name = "Chain Lube Spray 400ml", nameSinhala = "චේන් ලූබ් ස්ප්‍රේ", defaultPrice = 1950.0, category = "Maintenance", code = "LUB-SPR", isPopular = false)
                )
                dao.insertParts(defaultParts)
            }
        }
    }
}
