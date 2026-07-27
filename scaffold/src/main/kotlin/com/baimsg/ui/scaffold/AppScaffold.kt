package com.baimsg.scaffold

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.baimsg.ui.composable.themed.Scaffold
import com.baimsg.ui.compositionlocal.LocalBottomNavigationBarsPadding
import com.baimsg.ui.compositionlocal.LocalDrawerState
import com.baimsg.ui.compositionlocal.LocalNavigationBarType
import com.baimsg.ui.ktx.layout.Empty
import com.baimsg.ui.navigation.NavigationBarType
import com.baimsg.ui.navigation.NavigationKey
import com.baimsg.ui.theme.DexforgeTheme
import com.baimsg.ui.theme.overlay
import kotlinx.coroutines.launch

/**
 * App 的根 Scaffold
 *
 * 该组件只负责组织主题、抽屉、底部栏和内容插槽；导航栏类型、持久 UI 的共享元素作用域、
 * 预测返回状态等动画决策都由 [AppScaffoldState] 提供，避免 Scaffold 自己再推导一套状态
 */
@Composable
public fun AppScaffold(
    scaffoldState: AppScaffoldState,
    currentNavigationKey: NavigationKey?,
    drawerContent: @Composable (isModal: Boolean) -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val navigationBarType = scaffoldState.navigationBarType
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(navigationBarType) {
        if (navigationBarType == NavigationBarType.NavigationDrawer) {
            drawerState.snapTo(DrawerValue.Closed)
        }
    }

    CompositionLocalProvider(
        LocalNavigationBarType provides navigationBarType,
        LocalDrawerState provides drawerState,
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = { drawerContent(true) },
            gesturesEnabled = false,
            scrimColor = DexforgeTheme.colorScheme.overlay
        ) {
            Row(
                modifier = modifier
                    .fillMaxSize()
                    .background(DexforgeTheme.colorScheme.background0),
                verticalAlignment = Alignment.CenterVertically
            ) {
                scaffoldState.PersistentNavigationDrawer(
                    visible = scaffoldState.canShowDrawer(currentNavigationKey),
                ) {
                    drawerContent(false)
                }
                Scaffold(
                    bottomBar = bottomBar,
                    contentWindowInsets = WindowInsets.Empty,
                    modifier = Modifier,
                ) { bottomNavigationBarsPadding ->
                    CompositionLocalProvider(LocalBottomNavigationBarsPadding provides bottomNavigationBarsPadding) {
                        content()
                    }
                }
            }

        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = drawerState.targetValue == DrawerValue.Open,
        onBackCompleted = {
            scope.launch {
                drawerState.close()
            }
        },
    )

}
