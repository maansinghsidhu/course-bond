package com.northfield.coursebond

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.ui.AppAction
import com.northfield.coursebond.ui.CourseBondApp
import com.northfield.coursebond.ui.CourseBondViewModel
import com.northfield.coursebond.ui.StudioDestination
import com.northfield.coursebond.ui.WallAction

class MainActivity : ComponentActivity() {
    private val viewModel: CourseBondViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleShortcutIntent()
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            CourseBondApp(
                state = state,
                onWallAction = viewModel::onWallAction,
                onAppAction = viewModel::onAppAction,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    private fun handleShortcutIntent() {
        when (intent?.getStringExtra("shortcut_target")) {
            "inspector" -> viewModel.onAppAction(AppAction.Navigate(StudioDestination.INSPECTOR))
            "cmu_wall" -> viewModel.onWallAction(WallAction.SetUnitType(MasonryUnitType.CMU_8))
        }
    }
}
