package com.golbarg.reader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.golbarg.reader.ui.AppViewModel
import com.golbarg.reader.ui.GolbargTheme
import com.golbarg.reader.ui.LibraryScreen
import com.golbarg.reader.ui.ReaderScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GolbargTheme {
                if (vm.current != null && vm.content != null) ReaderScreen(vm) else LibraryScreen(vm)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        vm.setPosition(vm.current?.lastOffset ?: 0)
    }
}
