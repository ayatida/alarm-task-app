package com.adishra.alarmtask

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.adishra.alarmtask.ui.AlarmTheme
import com.adishra.alarmtask.ui.AlarmViewModel
import com.adishra.alarmtask.ui.EditAlarmScreen
import com.adishra.alarmtask.ui.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // No permission pop-ups at startup: the Home screen shows what is missing, camera is asked in TaskActivity.
        setContent {
            AlarmTheme {
                val nav = rememberNavController()
                val vm: AlarmViewModel = viewModel()
                NavHost(nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(vm, onAdd = { nav.navigate("edit/0") }, onEdit = { nav.navigate("edit/$it") })
                    }
                    composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
                        EditAlarmScreen(entry.arguments?.getInt("id") ?: 0, vm) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}
