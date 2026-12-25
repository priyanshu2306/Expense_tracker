package com.example.expensetracker.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

object IconRegistry {

    private val iconMap: Map<String, ImageVector> = mapOf(
        "fastfood" to Icons.Default.Fastfood,
        "restaurant" to Icons.Default.Restaurant,
        "flight" to Icons.Default.Flight,
        "shopping_bag" to Icons.Default.ShoppingBag,
        "local_mall" to Icons.Default.LocalMall,
        "receipt" to Icons.Default.Receipt,
        "receipt_long" to Icons.Default.ReceiptLong,
        "movie" to Icons.Default.Movie,
        "sports_esports" to Icons.Default.SportsEsports,
        "favorite" to Icons.Default.Favorite,
        "local_hospital" to Icons.Default.LocalHospital,
        "medical_services" to Icons.Default.MedicalServices,
        "directions_car" to Icons.Default.DirectionsCar,
        "commute" to Icons.Default.Commute,
        "train" to Icons.Default.Train,
        "more_horiz" to Icons.Default.MoreHoriz,
        "home" to Icons.Default.Home,
        "work" to Icons.Default.Work,
        "fitness" to Icons.Default.FitnessCenter,
        "gift" to Icons.Default.CardGiftcard,
        "coffee" to Icons.Default.Coffee,
        "local_cafe" to Icons.Default.LocalCafe,
        "school" to Icons.Default.School,
        "pets" to Icons.Default.Pets,
        "child_care" to Icons.Default.ChildCare,
        "savings" to Icons.Default.Savings,
        "payments" to Icons.Default.Payments,
        "electricity" to Icons.Default.ElectricBolt,
        "wifi" to Icons.Default.Wifi,
        "phone" to Icons.Default.Phone,
        "subscriptions" to Icons.Default.Subscriptions,
        "account_balance_wallet" to Icons.Default.AccountBalanceWallet,
        "credit_card" to Icons.Default.CreditCard,
        "account_balance" to Icons.Default.AccountBalance,
        "attach_money" to Icons.Default.AttachMoney,
        "monetization_on" to Icons.Default.MonetizationOn,
        "currency_exchange" to Icons.Default.CurrencyExchange,
        "folder" to Icons.Default.Folder,
        "person" to Icons.Default.Person
    )

    val categoryColorOptions = listOf(
        "#FF6B6B", "#3B82F6", "#A855F7", "#64748B",
        "#EC4899", "#10B981", "#F59E0B", "#06B6D4",
        "#8B5CF6", "#E11D48", "#84CC16", "#795548"
    )

    val categoryIconOptions = listOf(
        "fastfood", "restaurant", "local_cafe", "coffee",
        "flight", "train", "directions_car", "commute",
        "shopping_bag", "local_mall", "receipt_long", "payments",
        "movie", "sports_esports", "subscriptions",
        "medical_services", "fitness", "favorite",
        "home", "work", "school", "pets", "child_care",
        "savings", "electricity", "wifi", "phone",
        "gift", "currency_exchange", "monetization_on", "more_horiz"
    )

    fun getCategoryIcon(iconName: String): ImageVector =
        iconMap[iconName] ?: Icons.Default.MoreVert

    fun getWalletIcon(iconName: String): ImageVector =
        iconMap[iconName] ?: Icons.Default.AccountBalanceWallet
}
