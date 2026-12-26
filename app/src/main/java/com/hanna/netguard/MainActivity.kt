package com.hanna.netguard

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hanna.netguard.ui.navigation.HannaNavGraph
import com.hanna.netguard.ui.theme.HannaTheme
import com.hanna.netguard.ui.viewmodel.HannaViewModel

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HannaTheme {
                val hannaViewModel: HannaViewModel = viewModel()
                HannaNavGraph(viewModel = hannaViewModel)
            }
        }
    }
}
