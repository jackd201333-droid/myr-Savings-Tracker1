package com.example.myrsavingstracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

private data class CurrencyNotes(val code: String, val denominations: List<Int>)

private val currencies = listOf(
    CurrencyNotes("USD", listOf(1, 2, 5, 10, 20, 50, 100)),
    CurrencyNotes("GBP", listOf(5, 10, 20, 50)),
    CurrencyNotes("EUR", listOf(5, 10, 20, 50, 100, 200)),
    CurrencyNotes("AUD", listOf(5, 10, 20, 50, 100)),
    CurrencyNotes("SGD", listOf(2, 5, 10, 50, 100)),
    CurrencyNotes("CNY", listOf(1, 5, 10, 20, 50, 100))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TrackerApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("tracker_data", Context.MODE_PRIVATE) }
    var selected by remember { mutableStateOf("USD") }
    var refresh by remember { mutableIntStateOf(0) }

    fun saved(key: String, fallback: String = "0"): String =
        prefs.getString(key, fallback) ?: fallback

    fun save(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
        refresh++
    }

    val totalMyr = remember(refresh) { currencies.sumOf { currency ->
        val rate = saved("rate_${currency.code}").toDoubleOrNull() ?: 0.0
        val foreignTotal = currency.denominations.sumOf { denom ->
            val qty = saved("qty_${currency.code}_$denom").toIntOrNull() ?: 0
            denom.toDouble() * qty
        }
        foreignTotal * rate
    } }

    MaterialTheme(colorScheme = lightColorScheme()) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("MYR Savings Tracker", fontWeight = FontWeight.Bold) }) }
        ) { padding ->
            Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("TOTAL PORTFOLIO VALUE", style = MaterialTheme.typography.labelMedium)
                        Text("MYR ${money(totalMyr)}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Calculated from saved banknote quantities and manual rates.")
                    }
                }
                Text("Select currency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    currencies.take(3).forEach { c -> FilterChip(selected == c.code, { selected = c.code }, label = { Text(c.code) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    currencies.drop(3).forEach { c -> FilterChip(selected == c.code, { selected = c.code }, label = { Text(c.code) }) }
                }
                val current = currencies.first { it.code == selected }
                val rateKey = "rate_${current.code}"
                OutlinedTextField(
                    value = saved(rateKey, ""),
                    onValueChange = { save(rateKey, it) },
                    label = { Text("Manual exchange rate (MYR per 1 ${current.code})") },
                    supportingText = { Text("Enter the rate you want to use. Example: 3.25") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Text("${current.code} banknotes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Enter the number of physical notes held for each denomination.")
                current.denominations.forEach { denom ->
                    val key = "qty_${current.code}_$denom"
                    OutlinedTextField(
                        value = saved(key, "0"),
                        onValueChange = { input -> save(key, input.filter { it.isDigit() }) },
                        label = { Text("${current.code} $denom notes — quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                }
                val rate = saved(rateKey).toDoubleOrNull() ?: 0.0
                val subtotal = current.denominations.sumOf { denom -> denom.toDouble() * (saved("qty_${current.code}_$denom").toIntOrNull() ?: 0) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${current.code} subtotal", fontWeight = FontWeight.Bold)
                        Text("${current.code} ${money(subtotal)}", style = MaterialTheme.typography.titleLarge)
                        Text("Estimated MYR value: MYR ${money(subtotal * rate)}")
                    }
                }
                Text("All currency summaries", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                currencies.forEach { c ->
                    val r = saved("rate_${c.code}").toDoubleOrNull() ?: 0.0
                    val amount = c.denominations.sumOf { d -> d.toDouble() * (saved("qty_${c.code}_$d").toIntOrNull() ?: 0) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${c.code}: ${money(amount)}")
                        Text("MYR ${money(amount * r)}", fontWeight = FontWeight.Medium)
                    }
                }
                Text("Rates are manual. All data is saved locally on this Android device.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun money(value: Double): String = String.format(Locale.US, "%,.2f", value)
