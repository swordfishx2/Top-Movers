package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.FavoritesRepository
import com.example.data.repository.MarketRepository
import com.example.ui.screener.MarketScreenerScreen
import com.example.ui.screener.MarketScreenerViewModel
import com.example.ui.theme.BinanceMoversTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    val marketRepository = MarketRepository()
    val favoritesRepository = FavoritesRepository(applicationContext)

    setContent {
      BinanceMoversTheme {
        val screenerViewModel: MarketScreenerViewModel = viewModel(
          factory = MarketScreenerViewModel.Factory(
            marketRepository = marketRepository,
            favoritesRepository = favoritesRepository,
          ),
        )
        MarketScreenerScreen(viewModel = screenerViewModel)
      }
    }
  }
}
