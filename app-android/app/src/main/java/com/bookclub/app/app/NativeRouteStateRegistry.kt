package com.bookclub.app.app

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import java.util.IdentityHashMap
import java.util.UUID

/** Native navigation infrastructure only: no feature data, commands, or serialized route tokens. */
internal class NativeRouteStateRegistry {
    private class Owner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private val owners = mutableMapOf<String, Owner>()
    private val routeIDs = IdentityHashMap<AppRoute, String>()

    fun screenID(tab: AppTab, route: AppRoute?): String = route?.let(::key) ?: rootKey(tab)

    fun owner(tab: AppTab, route: AppRoute?): ViewModelStoreOwner {
        val key = screenID(tab, route)
        return owners.getOrPut(key, ::Owner)
    }

    fun retain(tab: AppTab, routes: List<AppRoute>) {
        val retained = routes.mapTo(mutableSetOf(rootKey(tab)), ::key)
        owners.keys.filterNot(retained::contains).forEach { owners.remove(it)?.viewModelStore?.clear() }
        routeIDs.entries.removeAll { it.value !in retained }
    }

    fun clear() {
        owners.values.forEach { it.viewModelStore.clear() }
        owners.clear()
        routeIDs.clear()
    }

    private fun key(route: AppRoute): String = routeIDs.getOrPut(route) { UUID.randomUUID().toString() }
    private fun rootKey(tab: AppTab) = "root.${tab.name}"
}
