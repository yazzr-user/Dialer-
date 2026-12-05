package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.sonicdialer.ui.SonicDialerApp
import com.example.sonicdialer.ui.viewmodel.DialerViewModel

class MainActivity : ComponentActivity() {

  private val dialerViewModel: DialerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleDialIntent(intent)
    setContent {
      SonicDialerApp(viewModel = dialerViewModel)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleDialIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    dialerViewModel.refreshSystemData()
  }

  private fun handleDialIntent(intent: Intent?) {
    if (intent == null) return
    val action = intent.action
    if (action == Intent.ACTION_DIAL || action == Intent.ACTION_VIEW) {
      val data = intent.data
      if (data != null && data.scheme == "tel") {
        val number = data.schemeSpecificPart.orEmpty()
        if (number.isNotBlank()) {
          dialerViewModel.setDialedNumber(number)
        }
      }
    }
  }
}
