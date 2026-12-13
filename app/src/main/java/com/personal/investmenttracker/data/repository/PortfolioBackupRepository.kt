package com.personal.investmenttracker.data.repository

import androidx.room.withTransaction
import com.personal.investmenttracker.data.backup.PortfolioBackupCodec
import com.personal.investmenttracker.data.backup.PortfolioBackupPayload
import com.personal.investmenttracker.data.local.InvestmentDatabase
import com.personal.investmenttracker.data.local.dao.AccountDao
import com.personal.investmenttracker.data.local.dao.InterestRatePeriodDao
import com.personal.investmenttracker.data.local.dao.MonthlyDepositDao
import com.personal.investmenttracker.data.local.dao.TransactionDao

class PortfolioBackupRepository(
    private val database: InvestmentDatabase,
    private val accountDao: AccountDao,
    private val monthlyDepositDao: MonthlyDepositDao,
    private val interestRatePeriodDao: InterestRatePeriodDao,
    private val transactionDao: TransactionDao,
) {
    suspend fun exportJson(): String {
        val payload = PortfolioBackupPayload(
            accounts = accountDao.getAll(),
            monthlyDeposits = monthlyDepositDao.getAll(),
            interestRatePeriods = interestRatePeriodDao.getAll(),
            transactions = transactionDao.getAll(),
        )
        return PortfolioBackupCodec.encode(payload, exportedAtEpochMillis = System.currentTimeMillis())
    }

    suspend fun importJson(json: String): Result<Unit> = runCatching {
        val payload = PortfolioBackupCodec.decode(json).getOrThrow()
        database.withTransaction {
            monthlyDepositDao.deleteAll()
            interestRatePeriodDao.deleteAll()
            transactionDao.deleteAll()
            accountDao.deleteAll()
            accountDao.insertAllReplace(payload.accounts)
            monthlyDepositDao.insertAllReplace(payload.monthlyDeposits)
            interestRatePeriodDao.insertAllReplace(payload.interestRatePeriods)
            transactionDao.insertAllReplace(payload.transactions)
        }
    }
}