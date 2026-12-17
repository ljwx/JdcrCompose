package com.jdcr.jdcrcompose.data

import java.io.IOException

internal class OfflineException : IOException("网络不可用")

internal data class CatalogQuery(val text: String = "", val category: String = "") {
    fun matches(product: Product): Boolean {
        val term = text.trim()
        return (category.isEmpty() || product.category == category) &&
            listOf(product.name, product.category, product.summary).any { it.contains(term, ignoreCase = true) }
    }
}

internal enum class Scenario {
    Browse, Empty, FirstFailure, RefreshFailure, AppendFailure, Offline, Cached
}

internal enum class Availability { Available, SoldOut, Ended }

internal val Product.availability: Availability
    get() = when (id) {
        3L -> Availability.SoldOut
        4L -> Availability.Ended
        else -> Availability.Available
    }

internal fun Set<Long>.toggle(id: Long) = if (id in this) this - id else this + id
