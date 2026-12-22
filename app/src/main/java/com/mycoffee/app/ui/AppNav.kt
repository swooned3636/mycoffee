package com.mycoffee.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Blender
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Save
import com.mycoffee.app.ui.data.DataScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mycoffee.app.ui.beans.BeanDetailScreen
import com.mycoffee.app.ui.beans.BeanEditScreen
import com.mycoffee.app.ui.brews.BrewDetailScreen
import com.mycoffee.app.ui.brews.BrewEditScreen
import com.mycoffee.app.ui.brews.ProfileCompareScreen
import com.mycoffee.app.ui.equipment.EquipmentEditScreen
import com.mycoffee.app.ui.equipment.EquipmentListScreen
import com.mycoffee.app.ui.home.HomeScreen
import com.mycoffee.app.ui.theme.Brand

private object Routes {
    const val HOME = "home"
    const val EQUIPMENT = "equipment"
    const val DATA = "data"
    const val BEAN_DETAIL = "bean/{id}"
    const val BEAN_EDIT = "bean_edit?id={id}"
    const val BREW_DETAIL = "brew/{id}"
    const val BREW_EDIT = "brew_edit?id={id}&copyFrom={copyFrom}&beanId={beanId}"
    const val PROFILE_COMPARE = "profile_compare"
    const val EQUIPMENT_EDIT = "equipment_edit?id={id}"

    fun beanDetail(id: Long) = "bean/$id"
    fun beanEdit(id: Long? = null) = "bean_edit?id=${id ?: -1}"
    fun brewDetail(id: Long) = "brew/$id"
    fun brewEdit(id: Long? = null, copyFrom: Long? = null, beanId: Long? = null) =
        "brew_edit?id=${id ?: -1}&copyFrom=${copyFrom ?: -1}&beanId=${beanId ?: -1}"
    fun equipmentEdit(id: Long? = null) = "equipment_edit?id=${id ?: -1}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Accueil", Icons.Outlined.Home),
    Tab(Routes.EQUIPMENT, "Matériel", Icons.Outlined.Blender),
    Tab(Routes.DATA, "Données", Icons.Outlined.Save),
)

private fun longArg(name: String) = navArgument(name) { type = NavType.LongType; defaultValue = -1L }

/** -1 means "absent" in nav arguments. */
private fun NavBackStackEntry.optLong(name: String): Long? =
    arguments?.getLong(name)?.takeIf { it >= 0 }

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Brand.Background,
        bottomBar = {
            if (tabs.any { it.route == current }) {
                NavigationBar(containerColor = Brand.Card) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Terracotta,
                                selectedTextColor = Brand.Terracotta,
                                indicatorColor = Brand.Terracotta.copy(alpha = 0.12f),
                                unselectedIconColor = Brand.Label,
                                unselectedTextColor = Brand.Label,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenBean = { nav.navigate(Routes.beanDetail(it)) },
                    onEditBean = { nav.navigate(Routes.beanEdit(it)) },
                    onNewBean = { nav.navigate(Routes.beanEdit()) },
                    onOpenBrew = { nav.navigate(Routes.brewDetail(it)) },
                    onNewBrew = { nav.navigate(Routes.brewEdit(beanId = it)) },
                    onCopyBrew = { nav.navigate(Routes.brewEdit(copyFrom = it)) },
                    onCompareProfiles = { nav.navigate(Routes.PROFILE_COMPARE) },
                )
            }
            composable(Routes.PROFILE_COMPARE) { ProfileCompareScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BEAN_DETAIL, listOf(longArg("id"))) { entry ->
                val id = entry.optLong("id") ?: return@composable
                BeanDetailScreen(
                    id = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.beanEdit(id)) },
                    onOpenBrew = { nav.navigate(Routes.brewDetail(it)) },
                    onNewBrew = { nav.navigate(Routes.brewEdit(beanId = id)) },
                    onCopyBrew = { nav.navigate(Routes.brewEdit(copyFrom = it)) },
                )
            }
            composable(Routes.BEAN_EDIT, listOf(longArg("id"))) { entry ->
                BeanEditScreen(id = entry.optLong("id"), onDone = { nav.popBackStack() })
            }
            composable(Routes.BREW_DETAIL, listOf(longArg("id"))) { entry ->
                val id = entry.optLong("id") ?: return@composable
                BrewDetailScreen(
                    id = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.brewEdit(id = id)) },
                    onCopy = { nav.navigate(Routes.brewEdit(copyFrom = id)) },
                    onOpenBean = { nav.navigate(Routes.beanDetail(it)) },
                )
            }
            composable(Routes.BREW_EDIT, listOf(longArg("id"), longArg("copyFrom"), longArg("beanId"))) { entry ->
                BrewEditScreen(
                    id = entry.optLong("id"),
                    copyFrom = entry.optLong("copyFrom"),
                    beanId = entry.optLong("beanId"),
                    onDone = { nav.popBackStack() },
                )
            }
            composable(Routes.EQUIPMENT) {
                EquipmentListScreen(
                    onOpen = { nav.navigate(Routes.equipmentEdit(it)) },
                    onNew = { nav.navigate(Routes.equipmentEdit()) },
                )
            }
            composable(Routes.EQUIPMENT_EDIT, listOf(longArg("id"))) { entry ->
                EquipmentEditScreen(id = entry.optLong("id"), onDone = { nav.popBackStack() })
            }
            composable(Routes.DATA) { DataScreen() }
        }
    }
}
