package com.personal.investmenttracker.data.backup

import com.personal.investmenttracker.data.local.entity.AccountEntity
import com.personal.investmenttracker.data.local.entity.InterestRatePeriodEntity
import com.personal.investmenttracker.data.local.entity.MonthlyDepositEntity
import com.personal.investmenttracker.data.local.entity.TransactionEntity
import com.personal.investmenttracker.domain.model.InvestmentType
import com.personal.investmenttracker.domain.model.TransactionType
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

data class PortfolioBackupPayload(
    val accounts: List<AccountEntity>,
    val monthlyDeposits: List<MonthlyDepositEntity>,
    val interestRatePeriods: List<InterestRatePeriodEntity>,
    val transactions: List<TransactionEntity>,
)

object PortfolioBackupCodec {
    const val FORMAT_VERSION = 1
    private const val KEY_FORMAT_VERSION = "formatVersion"
    private const val KEY_EXPORTED_AT = "exportedAtEpochMillis"
    private const val KEY_ACCOUNTS = "accounts"
    private const val KEY_DEPOSITS = "monthlyDeposits"
    private const val KEY_RATES = "interestRatePeriods"
    private const val KEY_TRANSACTIONS = "transactions"

    fun encode(payload: PortfolioBackupPayload, exportedAtEpochMillis: Long): String {
        val root = JSONObject()
        root.put(KEY_FORMAT_VERSION, FORMAT_VERSION)
        root.put(KEY_EXPORTED_AT, exportedAtEpochMillis)
        root.put(KEY_ACCOUNTS, JSONArray(payload.accounts.map(::accountToJson)))
        root.put(KEY_DEPOSITS, JSONArray(payload.monthlyDeposits.map(::depositToJson)))
        root.put(KEY_RATES, JSONArray(payload.interestRatePeriods.map(::rateToJson)))
        root.put(KEY_TRANSACTIONS, JSONArray(payload.transactions.map(::transactionToJson)))
        return root.toString(2)
    }

    fun decode(json: String): Result<PortfolioBackupPayload> = runCatching {
        val root = JSONObject(json)
        val version = root.getInt(KEY_FORMAT_VERSION)
        require(version == FORMAT_VERSION) { "Unsupported backup format version $version." }
        val accounts = root.getJSONArray(KEY_ACCOUNTS).mapJsonObjects(::accountFromJson)
        val deposits = root.getJSONArray(KEY_DEPOSITS).mapJsonObjects(::depositFromJson)
        val rates = root.getJSONArray(KEY_RATES).mapJsonObjects(::rateFromJson)
        val transactions = root.getJSONArray(KEY_TRANSACTIONS).mapJsonObjects(::transactionFromJson)
        PortfolioBackupPayload(accounts, deposits, rates, transactions)
    }

    private inline fun <T> JSONArray.mapJsonObjects(crossinline block: (JSONObject) -> T): List<T> =
        (0 until length()).map { i -> block(getJSONObject(i)) }

    private fun accountToJson(entity: AccountEntity): JSONObject = JSONObject().apply {
        put("id", entity.id)
        put("name", entity.name)
        put("type", entity.type.name)
        put("openingBalanceMinor", entity.openingBalanceMinor)
        put("openingBalanceDate", entity.openingBalanceDate.toString())
        put("openingBalanceIncludesCreditedInterest", entity.openingBalanceIncludesCreditedInterest)
        put("createdAtEpochMillis", entity.createdAtEpochMillis)
        put("notes", entity.notes)
        put("fixedAnnualRateBasisPoints", entity.fixedAnnualRateBasisPoints)
        put("termEndDate", entity.termEndDate?.toString())
        put("rdMonthlyAmountMinor", entity.rdMonthlyAmountMinor)
        put("termStartYear", entity.termStartYear)
        put("termStartMonth", entity.termStartMonth)
        put("termEndYear", entity.termEndYear)
        put("termEndMonth", entity.termEndMonth)
        put("shareQuantity", entity.shareQuantity)
        put("currentSharePriceMinor", entity.currentSharePriceMinor)
        put("currentValueMinor", entity.currentValueMinor)
    }

    private fun accountFromJson(o: JSONObject): AccountEntity = AccountEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        type = InvestmentType.valueOf(o.getString("type")),
        openingBalanceMinor = o.getLong("openingBalanceMinor"),
        openingBalanceDate = LocalDate.parse(o.getString("openingBalanceDate")),
        openingBalanceIncludesCreditedInterest = o.getBoolean("openingBalanceIncludesCreditedInterest"),
        createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
        notes = o.optString("notes").takeIf { it.isNotEmpty() },
        fixedAnnualRateBasisPoints = o.optIntOrNull("fixedAnnualRateBasisPoints"),
        termEndDate = o.optString("termEndDate").takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
        rdMonthlyAmountMinor = o.optLongOrNull("rdMonthlyAmountMinor"),
        termStartYear = o.optIntOrNull("termStartYear"),
        termStartMonth = o.optIntOrNull("termStartMonth"),
        termEndYear = o.optIntOrNull("termEndYear"),
        termEndMonth = o.optIntOrNull("termEndMonth"),
        shareQuantity = o.optDoubleOrNull("shareQuantity"),
        currentSharePriceMinor = o.optLongOrNull("currentSharePriceMinor"),
        currentValueMinor = o.optLongOrNull("currentValueMinor"),
    )

    private fun depositToJson(entity: MonthlyDepositEntity): JSONObject = JSONObject().apply {
        put("id", entity.id)
        put("accountId", entity.accountId)
        put("year", entity.year)
        put("month", entity.month)
        put("amountMinor", entity.amountMinor)
        put("updatedAtEpochMillis", entity.updatedAtEpochMillis)
    }

    private fun depositFromJson(o: JSONObject): MonthlyDepositEntity = MonthlyDepositEntity(
        id = o.getLong("id"),
        accountId = o.getLong("accountId"),
        year = o.getInt("year"),
        month = o.getInt("month"),
        amountMinor = o.getLong("amountMinor"),
        updatedAtEpochMillis = o.getLong("updatedAtEpochMillis"),
    )

    private fun rateToJson(entity: InterestRatePeriodEntity): JSONObject = JSONObject().apply {
        put("id", entity.id)
        put("accountId", entity.accountId)
        put("annualRateBasisPoints", entity.annualRateBasisPoints)
        put("effectiveFrom", entity.effectiveFrom.toString())
        put("effectiveTo", entity.effectiveTo?.toString())
        put("sourceNote", entity.sourceNote)
    }

    private fun rateFromJson(o: JSONObject): InterestRatePeriodEntity = InterestRatePeriodEntity(
        id = o.getLong("id"),
        accountId = o.getLong("accountId"),
        annualRateBasisPoints = o.getInt("annualRateBasisPoints"),
        effectiveFrom = LocalDate.parse(o.getString("effectiveFrom")),
        effectiveTo = o.optString("effectiveTo").takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
        sourceNote = o.optString("sourceNote").takeIf { it.isNotEmpty() },
    )

    private fun transactionToJson(entity: TransactionEntity): JSONObject = JSONObject().apply {
        put("id", entity.id)
        put("accountId", entity.accountId)
        put("type", entity.type.name)
        put("amountMinor", entity.amountMinor)
        put("effectiveDate", entity.effectiveDate.toString())
        put("description", entity.description)
        put("createdAtEpochMillis", entity.createdAtEpochMillis)
    }

    private fun transactionFromJson(o: JSONObject): TransactionEntity = TransactionEntity(
        id = o.getLong("id"),
        accountId = o.getLong("accountId"),
        type = TransactionType.valueOf(o.getString("type")),
        amountMinor = o.getLong("amountMinor"),
        effectiveDate = LocalDate.parse(o.getString("effectiveDate")),
        description = o.optString("description").takeIf { it.isNotEmpty() },
        createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
    )

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (!has(key) || isNull(key)) null else getDouble(key)
}