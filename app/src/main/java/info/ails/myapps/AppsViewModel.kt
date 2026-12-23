package info.ails.myapps

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SortKey { NAME, DATE }

// Pure function: easy to unit test
fun filterAndSort(
    all: List<AppInfo>,
    hideSystem: Boolean,
    sortKey: SortKey,
    ascending: Boolean
): List<AppInfo> {
    val filtered = all.filter {
        !hideSystem || (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0
    }
    val comparator: Comparator<AppInfo> = when (sortKey) {
        SortKey.NAME -> Comparator { a, b ->
            String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name)
        }
        SortKey.DATE -> compareBy { it.lastUpdate }
    }
    return filtered.sortedWith(if (ascending) comparator else comparator.reversed())
}

class AppsViewModel(application: Application) : AndroidViewModel(application) {

    private var allApps: List<AppInfo> = emptyList()
    private var hideSystem = true
    private var sortKey = SortKey.NAME
    private var ascending = true

    private val _apps = MutableLiveData<List<AppInfo>>()
    val apps: LiveData<List<AppInfo>> = _apps

    private val _loading = MutableLiveData(true)
    val loading: LiveData<Boolean> = _loading

    init {
        viewModelScope.launch {
            val pm = getApplication<Application>().packageManager
            allApps = withContext(Dispatchers.Default) { queryInstalledApps(pm) }
            _loading.value = false
            publish()
        }
    }

    fun sortBy(key: SortKey) {
        if (key == sortKey) ascending = !ascending else { sortKey = key; ascending = true }
        publish()
    }

    fun toggleSystem() {
        hideSystem = !hideSystem
        publish()
    }

    private fun publish() {
        _apps.value = filterAndSort(allApps, hideSystem, sortKey, ascending)
    }

    private fun queryInstalledApps(pm: PackageManager): List<AppInfo> {
        val installerLabels = HashMap<String, String>()

        fun installerLabel(pkg: String?): String {
            if (pkg == null) return "Unknown"
            return installerLabels.getOrPut(pkg) {
                try {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                        .loadLabel(pm).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    pkg // installer is gone: show its package name instead of dropping the app
                }
            }
        }

        return pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            .mapNotNull { pi ->
                val ai = pi.applicationInfo ?: return@mapNotNull null
                val installerPkg = try {
                    pm.getInstallSourceInfo(pi.packageName).installingPackageName
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
                AppInfo(
                    name = ai.loadLabel(pm).toString(),
                    lastUpdate = pi.lastUpdateTime,
                    firstInstallTime = pi.firstInstallTime,
                    installer = installerLabel(installerPkg),
                    flags = ai.flags
                )
            }
    }
}