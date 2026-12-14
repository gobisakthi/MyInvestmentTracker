package com.personal.investmenttracker.di

import android.content.Context
import com.personal.investmenttracker.data.cloud.AuthRepository
import com.personal.investmenttracker.data.cloud.CloudPortfolioRepository
import com.personal.investmenttracker.data.cloud.CloudSyncCoordinator
import com.personal.investmenttracker.data.cloud.SyncPreferences
import com.personal.investmenttracker.data.local.InvestmentDatabase
import com.personal.investmenttracker.data.repository.AccountCalculationRepository
import com.personal.investmenttracker.data.repository.AccountRepository
import com.personal.investmenttracker.data.repository.InterestRateRepository
import com.personal.investmenttracker.data.repository.MonthlyDepositRepository
import com.personal.investmenttracker.data.repository.PortfolioBackupRepository
import com.personal.investmenttracker.data.security.PinStore

class AppContainer(
    database: InvestmentDatabase,
    context: Context,
) {
    val accountRepository: AccountRepository = AccountRepository(database.accountDao())
    val monthlyDepositRepository: MonthlyDepositRepository =
        MonthlyDepositRepository(database.monthlyDepositDao())
    val interestRateRepository: InterestRateRepository =
        InterestRateRepository(database.interestRatePeriodDao())
    val accountCalculationRepository: AccountCalculationRepository =
        AccountCalculationRepository(
            database.accountDao(),
            database.monthlyDepositDao(),
            database.interestRatePeriodDao(),
        )
    val portfolioBackupRepository: PortfolioBackupRepository =
        PortfolioBackupRepository(
            database,
            database.accountDao(),
            database.monthlyDepositDao(),
            database.interestRatePeriodDao(),
            database.transactionDao(),
        )

    val pinStore: PinStore = PinStore(context)
    val authRepository: AuthRepository = AuthRepository()
    private val syncPreferences: SyncPreferences = SyncPreferences(context)
    val cloudSyncCoordinator: CloudSyncCoordinator =
        CloudSyncCoordinator(
            backupRepository = portfolioBackupRepository,
            cloudRepository = CloudPortfolioRepository(),
            syncPreferences = syncPreferences,
        )
}