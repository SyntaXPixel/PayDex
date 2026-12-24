package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

fun getCategoryIcon(category: String): ImageVector {
    return when (category.trim().lowercase()) {
        "food & drink", "food", "dinner", "lunch", "restaurant", "cafe & food", "meal", "food & dining" -> Icons.Filled.Restaurant
        "coffee", "cafe", "tea", "chai" -> Icons.Filled.LocalCafe
        "transport", "cab", "travel", "taxi", "ride", "auto", "metro", "bus" -> Icons.Filled.DirectionsCar
        "shopping", "shop", "clothes", "store", "fashion" -> Icons.Filled.ShoppingBag
        "groceries", "grocery", "market", "vegetables", "supermarket", "mart" -> Icons.Filled.ShoppingCart
        "utilities", "bills", "utility", "electricity", "recharge", "wifi", "water" -> Icons.Filled.Bolt
        "rent", "home", "house", "flat", "maintenance" -> Icons.Filled.Home
        "entertainment", "movies", "movie", "cinema", "ott", "tickets", "show" -> Icons.Filled.ConfirmationNumber
        else -> Icons.Filled.MoreHoriz
    }
}
