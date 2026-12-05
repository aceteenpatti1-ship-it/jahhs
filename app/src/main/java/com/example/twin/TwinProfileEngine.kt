package com.example.twin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.webkit.WebViewFeature
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class AppCategory(val label: String) {
    ALL("All Apps"),
    SOCIAL("Social & Chat"),
    TOOLS("Work & Tools"),
    CLONED("In Twin Profile")
}

data class DeviceProfileStatus(
    val managedUsersSupported: Boolean = false,
    val provisioningAllowed: Boolean = false,
    val isProfileOwner: Boolean = false,
    val hasSecondaryProfile: Boolean = false,
    val secondaryProfileCount: Int = 0,
    val isQuietModeEnabled: Boolean = false,
    val multiProfileWebSupported: Boolean = false,
    val primaryAppCount: Int = 0,
    val secondaryAppCount: Int = 0
)

data class InstalledAppInfo(
    val packageName: String,
    val componentName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val category: AppCategory,
    val isInSecondaryProfile: Boolean,
    val secondaryComponentName: String?,
    val matchingWebPresetUrl: String? = null
)

sealed interface WorkCloneActionResult {
    data object EnabledDirectly : WorkCloneActionResult
    data object OpenedStoreInTwinProfile : WorkCloneActionResult
    data object NeedsWorkProfileSetup : WorkCloneActionResult
    data class Error(val message: String) : WorkCloneActionResult
}

class TwinProfileEngine(private val context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val launcherApps =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager =
        appContext.getSystemService(Context.USER_SERVICE) as? UserManager
    private val devicePolicyManager =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private fun getAllProfiles(): List<UserHandle> {
        val launcherProfiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { launcherApps?.profiles }.getOrNull()
        } else {
            null
        }
        if (!launcherProfiles.isNullOrEmpty()) return launcherProfiles
        return runCatching { userManager?.userProfiles }.getOrNull().orEmpty()
    }

    fun getPrimaryUserHandle(): UserHandle = Process.myUserHandle()

    fun getSecondaryUserHandles(): List<UserHandle> {
        val primary = getPrimaryUserHandle()
        return getAllProfiles().filter { it != primary }
    }

    suspend fun inspectEnvironment(): DeviceProfileStatus = withContext(Dispatchers.IO) {
        val managedUsersSupported =
            packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        val provisioningAllowed = runCatching {
            devicePolicyManager?.isProvisioningAllowed(
                DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE
            ) ?: false
        }.getOrDefault(false)
        val isProfileOwner = runCatching {
            devicePolicyManager?.isProfileOwnerApp(appContext.packageName) ?: false
        }.getOrDefault(false)

        val secondaryHandles = getSecondaryUserHandles()
        val firstSecondary = secondaryHandles.firstOrNull()
        val isQuietMode = if (firstSecondary != null && userManager != null) {
            runCatching { userManager.isQuietModeEnabled(firstSecondary) }.getOrDefault(false)
        } else {
            false
        }

        val multiProfileWebSupported = runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        }.getOrDefault(false)

        val primaryActivities = runCatching {
            launcherApps?.getActivityList(null, getPrimaryUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        val secondaryActivities = if (firstSecondary != null) {
            runCatching {
                launcherApps?.getActivityList(null, firstSecondary).orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        DeviceProfileStatus(
            managedUsersSupported = managedUsersSupported,
            provisioningAllowed = provisioningAllowed,
            isProfileOwner = isProfileOwner,
            hasSecondaryProfile = secondaryHandles.isNotEmpty(),
            secondaryProfileCount = secondaryHandles.size,
            isQuietModeEnabled = isQuietMode,
            multiProfileWebSupported = multiProfileWebSupported,
            primaryAppCount = primaryActivities.size,
            secondaryAppCount = secondaryActivities.size
        )
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val primaryHandle = getPrimaryUserHandle()
        val secondaryHandle = getSecondaryUserHandles().firstOrNull()

        val secondaryActivitiesByPackage = if (secondaryHandle != null) {
            runCatching {
                launcherApps?.getActivityList(null, secondaryHandle).orEmpty()
                    .associateBy { it.componentName.packageName }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val primaryActivities: List<LauncherActivityInfo> = runCatching {
            launcherApps?.getActivityList(null, primaryHandle).orEmpty()
        }.getOrDefault(emptyList())

        val mappedFromLauncher = if (primaryActivities.isNotEmpty()) {
            primaryActivities
                .distinctBy { it.componentName.packageName }
                .filter { it.componentName.packageName != appContext.packageName }
                .map { info ->
                    val pkg = info.componentName.packageName
                    val appInfo = info.applicationInfo
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    val secondaryInfo = secondaryActivitiesByPackage[pkg]
                    val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg

                    InstalledAppInfo(
                        packageName = pkg,
                        componentName = info.componentName.flattenToString(),
                        appName = label,
                        isSystemApp = isSystem,
                        category = classifyApp(pkg, label, appInfo),
                        isInSecondaryProfile = secondaryInfo != null,
                        secondaryComponentName = secondaryInfo?.componentName?.flattenToString(),
                        matchingWebPresetUrl = WebClonePresets.findMatchingUrl(pkg, label)
                    )
                }
        } else {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            packageManager.queryIntentActivities(mainIntent, 0)
                .distinctBy { it.activityInfo.packageName }
                .filter { it.activityInfo.packageName != appContext.packageName }
                .map { resolveInfo ->
                    val pkg = resolveInfo.activityInfo.packageName
                    val appInfo = resolveInfo.activityInfo.applicationInfo
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    val label = resolveInfo.loadLabel(packageManager).toString()
                    val component = ComponentName(pkg, resolveInfo.activityInfo.name)
                    val secondaryInfo = secondaryActivitiesByPackage[pkg]

                    InstalledAppInfo(
                        packageName = pkg,
                        componentName = component.flattenToString(),
                        appName = label,
                        isSystemApp = isSystem,
                        category = classifyApp(pkg, label, appInfo),
                        isInSecondaryProfile = secondaryInfo != null,
                        secondaryComponentName = secondaryInfo?.componentName?.flattenToString(),
                        matchingWebPresetUrl = WebClonePresets.findMatchingUrl(pkg, label)
                    )
                }
        }

        // Include any secondary-only apps that aren't in primary list
        val primaryPackages = mappedFromLauncher.mapTo(HashSet()) { it.packageName }
        val secondaryOnly = secondaryActivitiesByPackage.values
            .filter { it.componentName.packageName !in primaryPackages }
            .filter { it.componentName.packageName != appContext.packageName }
            .map { info ->
                val pkg = info.componentName.packageName
                val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(
                    packageName = pkg,
                    componentName = info.componentName.flattenToString(),
                    appName = label,
                    isSystemApp = false,
                    category = AppCategory.CLONED,
                    isInSecondaryProfile = true,
                    secondaryComponentName = info.componentName.flattenToString(),
                    matchingWebPresetUrl = WebClonePresets.findMatchingUrl(pkg, label)
                )
            }

        (mappedFromLauncher + secondaryOnly).sortedWith(
            compareByDescending<InstalledAppInfo> { it.isInSecondaryProfile }
                .thenBy { it.isSystemApp }
                .thenBy { it.appName.lowercase() }
        )
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache[packageName]?.let { return@withContext it }
        val drawable: Drawable? = runCatching {
            val primaryHandle = getPrimaryUserHandle()
            val activityInfo = launcherApps?.getActivityList(packageName, primaryHandle)?.firstOrNull()
                ?: getSecondaryUserHandles().firstNotNullOfOrNull { handle ->
                    launcherApps?.getActivityList(packageName, handle)?.firstOrNull()
                }
            activityInfo?.getIcon(0) ?: packageManager.getApplicationIcon(packageName)
        }.getOrNull()

        drawable?.toBitmap()?.asImageBitmap()?.also { bitmap ->
            iconCache[packageName] = bitmap
        }
    }

    fun launchPrimaryApp(packageName: String): Result<Unit> = runCatching {
        val primaryHandle = getPrimaryUserHandle()
        val activityInfo = launcherApps?.getActivityList(packageName, primaryHandle)?.firstOrNull()
        if (activityInfo != null && launcherApps != null) {
            launcherApps.startMainActivity(activityInfo.componentName, primaryHandle, null, null)
            return@runCatching
        }
        val intent = packageManager.getLaunchIntentForPackage(packageName)
            ?: error("No launchable activity found for $packageName")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun launchTwinWorkApp(packageName: String): Result<Unit> = runCatching {
        val secondaryHandle = getSecondaryUserHandles().firstOrNull()
            ?: error("No Twin Work Profile is active on this device")
        val activityInfo = launcherApps?.getActivityList(packageName, secondaryHandle)?.firstOrNull()
            ?: error("App is not yet installed inside your Twin Work Profile")
        launcherApps?.startMainActivity(activityInfo.componentName, secondaryHandle, null, null)
            ?: error("LauncherApps unavailable")
    }

    fun createProvisionManagedProfileIntent(): Intent? {
        val allowed = runCatching {
            devicePolicyManager?.isProvisioningAllowed(
                DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE
            ) ?: false
        }.getOrDefault(false)
        if (!allowed) return null

        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                TwinDeviceAdminReceiver.getComponentName(appContext)
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false)
            }
        }
    }

    fun cloneAppIntoWorkProfile(packageName: String): WorkCloneActionResult {
        val secondaryHandle = getSecondaryUserHandles().firstOrNull()
            ?: return WorkCloneActionResult.NeedsWorkProfileSetup

        val dpm = devicePolicyManager
        val isProfileOwner = runCatching {
            dpm?.isProfileOwnerApp(appContext.packageName) ?: false
        }.getOrDefault(false)

        if (isProfileOwner && dpm != null) {
            val enabled = runCatching {
                dpm.enableSystemApp(
                    TwinDeviceAdminReceiver.getComponentName(appContext),
                    packageName
                )
                true
            }.getOrDefault(false)
            if (enabled) {
                val nowVisible = runCatching {
                    launcherApps?.getActivityList(packageName, secondaryHandle)?.isNotEmpty() == true
                }.getOrDefault(false)
                if (nowVisible) {
                    return WorkCloneActionResult.EnabledDirectly
                }
            }
        }

        // Open Google Play Store inside the Twin Work Profile so the user can install the 2nd instance directly
        val la = launcherApps
        val vendingInfo = runCatching {
            la?.getActivityList("com.android.vending", secondaryHandle)?.firstOrNull()
        }.getOrNull()

        if (vendingInfo != null && la != null) {
            val launched = runCatching {
                la.startMainActivity(vendingInfo.componentName, secondaryHandle, null, null)
                true
            }.getOrDefault(false)
            if (launched) return WorkCloneActionResult.OpenedStoreInTwinProfile
        }

        return runCatching {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(marketIntent)
            WorkCloneActionResult.OpenedStoreInTwinProfile
        }.getOrElse {
            WorkCloneActionResult.Error(it.localizedMessage ?: "Unable to open installer for Twin Profile")
        }
    }

    fun setWorkAppHidden(packageName: String, hidden: Boolean): Boolean {
        val dpm = devicePolicyManager ?: return false
        if (!dpm.isProfileOwnerApp(appContext.packageName)) return false
        return runCatching {
            dpm.setApplicationHidden(
                TwinDeviceAdminReceiver.getComponentName(appContext),
                packageName,
                hidden
            )
        }.getOrDefault(false)
    }

    fun toggleQuietMode(enable: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val secondaryHandle = getSecondaryUserHandles().firstOrNull() ?: return false
        return runCatching {
            userManager?.requestQuietModeEnabled(enable, secondaryHandle) ?: false
        }.getOrDefault(false)
    }

    fun openSystemAccountOrWorkSettings(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_SYNC_SETTINGS),
            Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                appContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun pinTwinShortcut(
        cloneId: Long,
        label: String,
        packageName: String
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) return false

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_CLONE_ID, cloneId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val iconBitmap = iconCache[packageName]?.let { null } // Use app icon drawable if available
        val drawable = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
        val iconCompat = if (drawable != null) {
            IconCompat.createWithBitmap(drawable.toBitmap(128))
        } else {
            IconCompat.createWithResource(appContext, R.mipmap.ic_launcher)
        }

        val shortcut = ShortcutInfoCompat.Builder(appContext, "twin_$cloneId")
            .setShortLabel(label.take(25))
            .setLongLabel(label)
            .setIcon(iconCompat)
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(appContext, shortcut, null)
    }

    private fun classifyApp(
        packageName: String,
        appName: String,
        appInfo: ApplicationInfo
    ): AppCategory {
        val lowerPkg = packageName.lowercase()
        val lowerName = appName.lowercase()
        if (
            lowerPkg.contains("whatsapp") ||
            lowerPkg.contains("instagram") ||
            lowerPkg.contains("facebook") ||
            lowerPkg.contains("orca") ||
            lowerPkg.contains("messenger") ||
            lowerPkg.contains("telegram") ||
            lowerPkg.contains("discord") ||
            lowerPkg.contains("snapchat") ||
            lowerPkg.contains("twitter") ||
            lowerPkg.contains("zhiliaoapp") ||
            lowerPkg.contains("viber") ||
            lowerPkg.contains("imo") ||
            lowerName.contains("chat") ||
            lowerName.contains("social")
        ) {
            return AppCategory.SOCIAL
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (appInfo.category == ApplicationInfo.CATEGORY_SOCIAL) return AppCategory.SOCIAL
            if (appInfo.category == ApplicationInfo.CATEGORY_PRODUCTIVITY) return AppCategory.TOOLS
        }
        return AppCategory.TOOLS
    }

    private fun Drawable.toBitmap(targetSize: Int = 96): Bitmap {
        if (this is BitmapDrawable && bitmap != null) {
            return if (bitmap.width <= targetSize && bitmap.height <= targetSize) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, targetSize, targetSize, true)
            }
        }
        val width = intrinsicWidth.takeIf { it > 0 } ?: targetSize
        val height = intrinsicHeight.takeIf { it > 0 } ?: targetSize
        val clampedW = width.coerceAtMost(targetSize)
        val clampedH = height.coerceAtMost(targetSize)
        val bitmap = Bitmap.createBitmap(clampedW, clampedH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bitmap
    }

    companion object {
        const val EXTRA_CLONE_ID = "extra_clone_id"
    }
}
