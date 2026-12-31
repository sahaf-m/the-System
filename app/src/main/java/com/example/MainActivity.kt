package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.di.AppContainer
import com.example.domain.model.UserRole
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.customer.CustomerDashboardScreen
import com.example.ui.screens.employee.EmployeeDashboardScreen
import com.example.ui.theme.TrustQueueTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.EmployeeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(applicationContext)
        setContent {
            TrustQueueTheme {
                TrustQueueApp(container = container)
            }
        }
    }
}

@Composable
private fun TrustQueueApp(container: AppContainer) {
    val factory = remember(container) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
                modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(container.repository) as T
                modelClass.isAssignableFrom(CustomerViewModel::class.java) -> CustomerViewModel(container.repository) as T
                modelClass.isAssignableFrom(EmployeeViewModel::class.java) -> EmployeeViewModel(container.repository) as T
                modelClass.isAssignableFrom(AdminViewModel::class.java) -> AdminViewModel(container.repository) as T
                else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    val authVm: AuthViewModel = viewModel(factory = factory)
    val session by authVm.session.collectAsStateWithLifecycle()
    val authUi by authVm.uiState.collectAsStateWithLifecycle()
    val branches by authVm.branches.collectAsStateWithLifecycle()

    Crossfade(targetState = session, label = "role_router") { activeSession ->
        if (activeSession == null) {
            AuthScreen(
                uiState = authUi,
                branches = branches,
                onToggleMode = authVm::toggleMode,
                onLogin = authVm::login,
                onRegister = authVm::register,
                onClearError = authVm::clearError
            )
        } else {
            when (activeSession.role) {
                UserRole.CUSTOMER -> {
                    val vm: CustomerViewModel = viewModel(factory = factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    val banner by vm.banner.collectAsStateWithLifecycle()
                    CustomerDashboardScreen(
                        session = activeSession,
                        state = state,
                        banner = banner,
                        onDismissBanner = vm::clearBanner,
                        onSelectBranch = vm::selectBranch,
                        onSelectService = vm::selectService,
                        onSelectPriority = vm::selectPriority,
                        onGenerateTicket = vm::generateTicket,
                        onCancelTicket = vm::cancelTicket,
                        onMarkNotificationRead = vm::markNotificationRead,
                        onMarkAllRead = vm::markAllRead,
                        onSubmitComplaint = vm::submitComplaint,
                        onLogout = authVm::logout
                    )
                }

                UserRole.EMPLOYEE -> {
                    val vm: EmployeeViewModel = viewModel(factory = factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    val banner by vm.banner.collectAsStateWithLifecycle()
                    EmployeeDashboardScreen(
                        session = activeSession,
                        state = state,
                        banner = banner,
                        onDismissBanner = vm::clearBanner,
                        onSetStatus = vm::setStatus,
                        onCallNext = vm::callNext,
                        onStartServing = vm::startServing,
                        onRecall = vm::recall,
                        onComplete = vm::complete,
                        onSkip = vm::skip,
                        onTransfer = vm::transfer,
                        onLogout = authVm::logout
                    )
                }

                UserRole.ADMIN -> {
                    val vm: AdminViewModel = viewModel(factory = factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    val banner by vm.banner.collectAsStateWithLifecycle()
                    AdminDashboardScreen(
                        session = activeSession,
                        state = state,
                        banner = banner,
                        onDismissBanner = vm::clearBanner,
                        onSetPeriod = vm::setReportPeriod,
                        onAddBranch = vm::addBranch,
                        onToggleBranch = vm::toggleBranch,
                        onAddService = vm::addService,
                        onToggleService = vm::toggleService,
                        onAddCounter = vm::addCounter,
                        onToggleCounter = vm::toggleCounter,
                        onAddEmployee = vm::addEmployee,
                        onUpdatePolicy = vm::updatePolicy,
                        onUpdateComplaint = vm::updateComplaint,
                        buildExportText = vm::buildExportSummary,
                        onLogout = authVm::logout
                    )
                }
            }
        }
    }
}
