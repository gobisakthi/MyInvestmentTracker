package com.personal.investmenttracker.util

import java.util.Locale

fun formatAnnualRateFromBasisPoints(basisPoints: Int): String =
    "%.2f%%".format(Locale.US, basisPoints / 100.0)