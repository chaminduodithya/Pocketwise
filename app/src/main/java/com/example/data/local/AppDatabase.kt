package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        SavingsGoalEntity::class,
        CategoryEntity::class,
        CapturedTransactionEntity::class,
        InstallmentEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN budgetBucket TEXT NOT NULL DEFAULT 'NEEDS'")
                db.execSQL(
                    "UPDATE categories SET budgetBucket = 'WANTS' WHERE LOWER(name) IN ('shopping', 'entertainment', 'other')"
                )
                db.execSQL(
                    "UPDATE categories SET budgetBucket = 'SAVINGS' WHERE LOWER(name) IN ('salary', 'savings')"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `captured_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourcePackage` TEXT NOT NULL,
                        `sourceLabel` TEXT NOT NULL,
                        `rawText` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `suggestedCategory` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `dedupeKey` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_captured_transactions_dedupeKey` ON `captured_transactions` (`dedupeKey`)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `installments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `planId` TEXT NOT NULL,
                        `provider` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `installmentNumber` INTEGER NOT NULL,
                        `totalInstallments` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `totalPurchaseAmount` REAL NOT NULL,
                        `feeAmount` REAL NOT NULL,
                        `dueDateMillis` INTEGER NOT NULL,
                        `isPaid` INTEGER NOT NULL,
                        `paidAtMillis` INTEGER,
                        `linkedTransactionId` INTEGER,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `installments` ADD COLUMN `cloudId` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "finance_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
