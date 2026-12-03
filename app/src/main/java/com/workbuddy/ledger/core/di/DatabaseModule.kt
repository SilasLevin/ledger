package com.workbuddy.ledger.core.di

import android.content.Context
import androidx.room.Room
import com.workbuddy.ledger.core.database.AccountDao
import com.workbuddy.ledger.core.database.BackupDao
import com.workbuddy.ledger.core.database.BudgetDao
import com.workbuddy.ledger.core.database.CategoryDao
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.PhysicalAssetDao
import com.workbuddy.ledger.core.database.RecurringDao
import com.workbuddy.ledger.core.database.TransactionDao
import com.workbuddy.ledger.core.database.VirtualAssetDao
import com.workbuddy.ledger.core.database.WishlistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LedgerDatabase =
        Room.databaseBuilder(context, LedgerDatabase::class.java, "ledger.db")
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    @Provides fun provideAccountDao(database: LedgerDatabase): AccountDao = database.accountDao()
    @Provides fun provideCategoryDao(database: LedgerDatabase): CategoryDao = database.categoryDao()
    @Provides fun provideTransactionDao(database: LedgerDatabase): TransactionDao = database.transactionDao()
    @Provides fun provideBudgetDao(database: LedgerDatabase): BudgetDao = database.budgetDao()
    @Provides fun provideRecurringDao(database: LedgerDatabase): RecurringDao = database.recurringDao()
    @Provides fun providePhysicalAssetDao(database: LedgerDatabase): PhysicalAssetDao = database.physicalAssetDao()
    @Provides fun provideVirtualAssetDao(database: LedgerDatabase): VirtualAssetDao = database.virtualAssetDao()
    @Provides fun provideWishlistDao(database: LedgerDatabase): WishlistDao = database.wishlistDao()
    @Provides fun provideBackupDao(database: LedgerDatabase): BackupDao = database.backupDao()
}
