package com.workbuddy.ledger

import android.app.Application
import com.workbuddy.ledger.core.notification.LedgerNotifier
import com.workbuddy.ledger.core.work.RecurringScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LedgerApplication : Application() {
    @Inject lateinit var notifier: LedgerNotifier

    override fun onCreate() {
        super.onCreate()
        notifier.createChannel()
        RecurringScheduler.schedule(this)
        RecurringScheduler.reconcileNow(this)
    }
}
