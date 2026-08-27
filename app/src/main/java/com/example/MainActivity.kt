package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.example.data.ThemeManager
import com.example.ui.BatEditorScreen
import com.example.ui.ImgMakeScreen
import com.example.ui.ImgMakeViewModel
import com.example.ui.ImgMakeViewModelFactory
import com.example.ui.theme.ImgMakeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    
    private val viewModel: ImgMakeViewModel by viewModels { ImgMakeViewModelFactory(application) }
    private lateinit var themeManager: ThemeManager

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themeManager = ThemeManager(this)
        enableEdgeToEdge()
        setContent {
            val themeName by themeManager.themeFlow.collectAsState(initial = "Classic Gray")
            var selectedTabIndex by remember { mutableIntStateOf(0) }
            val tabs = listOf("IMGMAKE", "BAT Editor")

            ImgMakeTheme(themeName = themeName) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold(
                        topBar = {
                            Column {
                                TopAppBar(
                                    title = { 
                                        Column {
                                            Text("IMGMAKE", fontFamily = FontFamily.SansSerif)
                                            Text("DOS Disk Image Creator", style = MaterialTheme.typography.bodySmall)
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                                TabRow(selectedTabIndex = selectedTabIndex) {
                                    tabs.forEachIndexed { index, title ->
                                        Tab(
                                            selected = selectedTabIndex == index,
                                            onClick = { selectedTabIndex = index },
                                            text = { Text(title) }
                                        )
                                    }
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues)) {
                            when (selectedTabIndex) {
                                0 -> ImgMakeScreen(viewModel, themeManager)
                                1 -> BatEditorScreen(viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
