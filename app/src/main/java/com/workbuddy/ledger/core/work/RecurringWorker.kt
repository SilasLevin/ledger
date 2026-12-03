package com.workbuddy.ledger.core.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.workbuddy.ledger.core.notification.LedgerNotifier
import com.workbuddy.ledger.domain.usecase.RecurringProcessor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RecurringWorkerDependencies {
    fun processor(): RecurringProcessor
    fun notifier(): LedgerNotifier
}

class RecurringWorker(
    appContext: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result {
        val dependencies = EntryPointAccessors.fromApplication(
            applicationContext,
            RecurringWorkerDependencies::class.java,
        )
        return runCatching {
            val posted = dependencies.processor().processDue()
            dependencies.notifier().notifyPosted(posted)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
