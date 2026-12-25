package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconChoice(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconHelper {
    val choices = listOf(
        CategoryIconChoice("petrol", "પેટ્રોલ", Icons.Filled.LocalGasStation),
        CategoryIconChoice("food", "ભોજન", Icons.Filled.Restaurant),
        CategoryIconChoice("shopping", "ખરીદી", Icons.Filled.ShoppingBag),
        CategoryIconChoice("travel", "મુસાફરી", Icons.Filled.DirectionsCar),
        CategoryIconChoice("flight", "પ્રવાસ", Icons.Filled.Flight),
        CategoryIconChoice("mobile", "મોબાઇલ", Icons.Filled.PhoneAndroid),
        CategoryIconChoice("electricity", "વીજળી", Icons.Filled.Bolt),
        CategoryIconChoice("medical", "મેડિકલ", Icons.Filled.LocalHospital),
        CategoryIconChoice("personal", "વ્યક્તિગત", Icons.Filled.Person),
        CategoryIconChoice("home", "ઘર", Icons.Filled.Home),
        CategoryIconChoice("salary", "પગાર", Icons.Filled.Payments),
        CategoryIconChoice("business", "વેપાર", Icons.Filled.Storefront),
        CategoryIconChoice("freelance", "ફ્રીલાન્સ", Icons.Filled.Laptop),
        CategoryIconChoice("investment", "રોકાણ", Icons.AutoMirrored.Filled.TrendingUp),
        CategoryIconChoice("bank", "બેંક", Icons.Filled.AccountBalance),
        CategoryIconChoice("gift", "ભેટ", Icons.Filled.CardGiftcard),
        CategoryIconChoice("debt_payable", "દેવું", Icons.AutoMirrored.Filled.CallMade),
        CategoryIconChoice("debt_receivable", "લેણું", Icons.AutoMirrored.Filled.CallReceived),
        CategoryIconChoice("other", "અન્ય", Icons.Filled.Category)
    )

    val colorPalette: List<Long> = listOf(
        0xFFEA580CL,
        0xFFF59E0BL,
        0xFFD97706L,
        0xFFDB2777L,
        0xFF2563EBL,
        0xFF0891B2L,
        0xFF7C3AEDL,
        0xFFDC2626L,
        0xFF0D9488L,
        0xFF15803DL,
        0xFF0A6847L,
        0xFF64748BL
    )

    fun iconForKey(key: String): ImageVector =
        choices.firstOrNull { it.key == key }?.icon ?: Icons.Filled.Category
}
