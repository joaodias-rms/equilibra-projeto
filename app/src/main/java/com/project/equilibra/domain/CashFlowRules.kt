package com.project.equilibra.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val brazilLocale = Locale.forLanguageTag("pt-BR")
private val storageDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val displayDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", brazilLocale)

fun calculateSummary(entries: List<CashFlowEntry>): CashFlowSummary {
    val income = entries
        .filter { it.type == CashFlowType.Income }
        .sumOf { it.amountInCents }
    val expense = entries
        .filter { it.type == CashFlowType.Expense }
        .sumOf { it.amountInCents }

    return CashFlowSummary(
        totalIncomeInCents = income,
        totalExpenseInCents = expense,
    )
}

fun applyCashFlowFilters(
    entries: List<CashFlowEntry>,
    filters: CashFlowFilters,
    today: LocalDate = LocalDate.now(),
): List<CashFlowEntry> {
    val periodRange = filters.period.toDateRange(
        today = today,
        customStartDate = filters.customStartDate,
        customEndDate = filters.customEndDate,
    )
    val normalizedQuery = filters.searchQuery.trim()

    return entries.filter { entry ->
        val matchesPeriod = periodRange?.let { range ->
            !entry.date.isBefore(range.start) && !entry.date.isAfter(range.end)
        } ?: true
        val matchesCategory = filters.category?.let { entry.category == it } ?: true
        val matchesType = filters.type?.let { entry.type == it } ?: true
        val matchesMinAmount = filters.minAmountInCents?.let { entry.amountInCents >= it } ?: true
        val matchesMaxAmount = filters.maxAmountInCents?.let { entry.amountInCents <= it } ?: true
        val matchesSearch = normalizedQuery.isBlank() ||
            entry.description.contains(normalizedQuery, ignoreCase = true)

        matchesPeriod &&
            matchesCategory &&
            matchesType &&
            matchesMinAmount &&
            matchesMaxAmount &&
            matchesSearch
    }.sortBy(filters.sortOption)
}

fun calculateExpenseByCategory(entries: List<CashFlowEntry>): List<CategorySummary> =
    entries
        .filter { it.type == CashFlowType.Expense }
        .groupBy { it.category }
        .map { (category, categoryEntries) ->
            CategorySummary(
                category = category,
                totalInCents = categoryEntries.sumOf { it.amountInCents },
            )
        }
        .sortedByDescending { it.totalInCents }

fun exportEntriesToCsv(entries: List<CashFlowEntry>): String {
    val header = listOf("data", "descricao", "tipo", "categoria", "valor", "comprovante")
    val rows = entries.map { entry ->
        listOf(
            formatDateForStorage(entry.date),
            entry.description,
            entry.type.label(),
            entry.category.label,
            "%.2f".format(Locale.US, entry.amountInCents / 100.0),
            entry.receipt,
        )
    }

    return (listOf(header) + rows)
        .joinToString(separator = "\n") { row ->
            row.joinToString(separator = ",") { value -> value.toCsvCell() }
        }
}

private fun List<CashFlowEntry>.sortBy(sortOption: CashFlowSortOption): List<CashFlowEntry> =
    when (sortOption) {
        CashFlowSortOption.DateNewest -> sortedWith(compareByDescending<CashFlowEntry> { it.date }.thenByDescending { it.id })
        CashFlowSortOption.DateOldest -> sortedWith(compareBy<CashFlowEntry> { it.date }.thenBy { it.id })
        CashFlowSortOption.AmountHighest -> sortedByDescending { it.amountInCents }
        CashFlowSortOption.AmountLowest -> sortedBy { it.amountInCents }
        CashFlowSortOption.Category -> sortedWith(compareBy<CashFlowEntry> { it.category.label }.thenByDescending { it.date })
        CashFlowSortOption.Type -> sortedWith(compareBy<CashFlowEntry> { it.type.label() }.thenByDescending { it.date })
    }

private fun String.toCsvCell(): String {
    val escapedValue = replace("\"", "\"\"")
    return if (escapedValue.any { it == ',' || it == '"' || it == '\n' }) {
        "\"$escapedValue\""
    } else {
        escapedValue
    }
}

fun CashFlowType.label(): String = when (this) {
    CashFlowType.Income -> "Receita"
    CashFlowType.Expense -> "Despesa"
}

private data class DateRange(
    val start: LocalDate,
    val end: LocalDate,
)

private fun CashFlowPeriodFilter.toDateRange(
    today: LocalDate,
    customStartDate: LocalDate?,
    customEndDate: LocalDate?,
): DateRange? = when (this) {
    CashFlowPeriodFilter.All -> null
    CashFlowPeriodFilter.Today -> DateRange(today, today)
    CashFlowPeriodFilter.Week -> DateRange(today.minusDays(6), today)
    CashFlowPeriodFilter.Month -> DateRange(today.withDayOfMonth(1), today)
    CashFlowPeriodFilter.Year -> DateRange(today.withDayOfYear(1), today)
    CashFlowPeriodFilter.Custom -> {
        val startDate = customStartDate
        val endDate = customEndDate
        when {
            startDate == null && endDate == null -> null
            startDate == null -> endDate?.let { DateRange(it, it) }
            endDate == null -> DateRange(startDate, startDate)
            startDate.isAfter(endDate) -> DateRange(endDate, startDate)
            else -> DateRange(startDate, endDate)
        }
    }
}

fun formatDateForDisplay(date: LocalDate): String = date.format(displayDateFormatter)

fun formatDateForStorage(date: LocalDate): String = date.format(storageDateFormatter)

fun parseStoredDate(value: String): LocalDate = LocalDate.parse(value, storageDateFormatter)

fun parseInputDate(value: String): LocalDate? {
    val trimmedValue = value.trim()
    return try {
        LocalDate.parse(trimmedValue, displayDateFormatter)
    } catch (_: DateTimeParseException) {
        null
    }
}

fun formatMoney(amountInCents: Long): String {
    val moneyLocale = if (Locale.getDefault().language == "pt") {
        brazilLocale
    } else {
        Locale.US
    }
    val formatter = NumberFormat.getCurrencyInstance(moneyLocale)
    return formatter.format(amountInCents / 100.0)
}

fun parseMoneyToCents(value: String): Long? {
    val cleanValue = value
        .replace("R$", "")
        .replace("$", "")
        .trim()

    val normalizedValue = when {
        cleanValue.contains(",") -> cleanValue
            .replace(".", "")
            .replace(",", ".")

        cleanValue.count { it == '.' } > 1 -> cleanValue.replace(".", "")
        cleanValue.substringAfter(".", "").length == 3 -> cleanValue.replace(".", "")
        else -> cleanValue
    }

    val amount = normalizedValue.toDoubleOrNull() ?: return null
    if (amount <= 0.0) return null

    return kotlin.math.round(amount * 100).toLong()
}

fun validateCashFlowInput(
    amountText: String,
    description: String,
    dateText: String,
    type: CashFlowType,
    category: CashFlowCategory,
    receipt: String,
    id: Long = 0,
): CashFlowInputResult {
    val amountInCents = parseMoneyToCents(amountText)
        ?: return CashFlowInputResult.Invalid("Informe um valor maior que zero.")
    val trimmedDescription = description.trim()
    if (trimmedDescription.isBlank()) {
        return CashFlowInputResult.Invalid("Informe uma descrição.")
    }
    val date = parseInputDate(dateText)
        ?: return CashFlowInputResult.Invalid("Informe uma data válida no formato dd/mm/aaaa.")

    return CashFlowInputResult.Valid(
        CashFlowEntry(
            id = id,
            amountInCents = amountInCents,
            description = trimmedDescription,
            date = date,
            type = type,
            category = category,
            receipt = receipt.trim(),
        ),
    )
}

fun generateRecurringEntries(
    firstEntry: CashFlowEntry,
    endDate: LocalDate?,
    groupId: String,
    openEndedOccurrences: Int = 12,
): List<CashFlowEntry> {
    val occurrenceCount = if (endDate == null) {
        openEndedOccurrences.coerceAtLeast(1)
    } else {
        generateSequence(firstEntry.date) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(endDate) }
            .count()
            .coerceAtLeast(1)
    }

    return (0 until occurrenceCount).map { index ->
        firstEntry.copy(
            id = if (index == 0) firstEntry.id else 0,
            date = firstEntry.date.plusMonths(index.toLong()),
            recurrence = CashFlowRecurrence.Scheduled(
                groupId = groupId,
                frequency = CashFlowRecurrenceFrequency.Monthly,
                occurrenceIndex = index,
                endDate = endDate,
            ),
        )
    }
}

sealed interface CashFlowInputResult {
    data class Valid(val entry: CashFlowEntry) : CashFlowInputResult
    data class Invalid(val message: String) : CashFlowInputResult
}
