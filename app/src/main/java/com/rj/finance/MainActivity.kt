package com.rj.finance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.rj.finance.ui.ExpenseViewModel
import com.rj.finance.ui.screens.HomeScreen
import com.rj.finance.ui.screens.ManageCategoriesScreen
import com.rj.finance.ui.theme.SpendTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SpendTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SpendRoot(viewModel)
                }
            }
        }
    }
}

private enum class Route { Home, Categories }

@Composable
private fun SpendRoot(viewModel: ExpenseViewModel) {
    var route by rememberSaveable { mutableStateOf(Route.Home) }

    when (route) {
        Route.Home -> HomeScreen(
            viewModel = viewModel,
            onManageCategories = { route = Route.Categories }
        )
        Route.Categories -> {
            // Intercept system back so it returns to the dashboard instead of exiting.
            BackHandler { route = Route.Home }
            ManageCategoriesScreen(
                viewModel = viewModel,
                onBack = { route = Route.Home }
            )
        }
    }
}
