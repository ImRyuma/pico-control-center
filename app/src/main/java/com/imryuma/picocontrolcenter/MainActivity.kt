package com.imryuma.picocontrolcenter

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.imryuma.picocontrolcenter.core.Locales
import com.imryuma.picocontrolcenter.ui.AppRoot
import com.imryuma.picocontrolcenter.ui.AppTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Locales.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                AppRoot(vm, onLanguageChanged = { recreate() })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.polling = true
    }

    override fun onStop() {
        vm.polling = false
        super.onStop()
    }
}
