package com.ivy.wallet.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsSubway
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val id: String,
    val icon: ImageVector,
)

val monefyIconOptions: List<CategoryIconOption> = listOf(
    CategoryIconOption("house", Icons.Outlined.Home),
    CategoryIconOption("groceries", Icons.Outlined.LocalGroceryStore),
    CategoryIconOption("food", Icons.Outlined.Restaurant),
    CategoryIconOption("coffee", Icons.Outlined.LocalCafe),
    CategoryIconOption("car", Icons.Outlined.DirectionsCar),
    CategoryIconOption("transport", Icons.Outlined.DirectionsSubway),
    CategoryIconOption("taxi", Icons.Outlined.LocalTaxi),
    CategoryIconOption("fuel", Icons.Outlined.LocalGasStation),
    CategoryIconOption("clothes", Icons.Outlined.Checkroom),
    CategoryIconOption("shopping", Icons.Outlined.ShoppingBag),
    CategoryIconOption("bills", Icons.Outlined.ReceiptLong),
    CategoryIconOption("phone", Icons.Outlined.Phone),
    CategoryIconOption("health", Icons.Outlined.LocalHospital),
    CategoryIconOption("fitness", Icons.Outlined.FitnessCenter),
    CategoryIconOption("gift", Icons.Outlined.CardGiftcard),
    CategoryIconOption("pet", Icons.Outlined.Pets),
    CategoryIconOption("baby", Icons.Outlined.ChildCare),
    CategoryIconOption("education", Icons.Outlined.School),
    CategoryIconOption("travel", Icons.Outlined.Flight),
    CategoryIconOption("game", Icons.Outlined.SportsEsports),
    CategoryIconOption("music", Icons.Outlined.MusicNote),
    CategoryIconOption("tech", Icons.Outlined.Laptop),
    CategoryIconOption("salary", Icons.Outlined.AttachMoney),
    CategoryIconOption("savings", Icons.Outlined.Savings),
    CategoryIconOption("bank", Icons.Outlined.AccountBalance),
    CategoryIconOption("card", Icons.Outlined.CreditCard),
    CategoryIconOption("cash", Icons.Outlined.AccountBalanceWallet),
    CategoryIconOption("heart", Icons.Outlined.FavoriteBorder),
)

fun resolveCategoryIcon(iconId: String?): ImageVector {
    if (iconId.isNullOrBlank()) return Icons.Outlined.LocalGroceryStore
    val normalized = iconId.lowercase()
    return monefyIconOptions.firstOrNull { normalized == it.id || normalized.contains(it.id) }?.icon
        ?: Icons.Outlined.ShoppingBag
}
