package com.nexos.app.navigation

object Route {
    const val Home = "home"
    const val Library = "library"
    const val GameDetails = "game_details/{packageName}"
    const val Settings = "settings"
    const val ShizukuSetup = "shizuku_setup"
    const val PerformanceProfiles = "performance_profiles"
    const val LandscapeDashboard = "landscape_dashboard"
    const val OverlaySettings = "overlay_settings"
    const val DeviceScan = "device_scan"
    const val PermissionManager = "permission_manager"
    const val Optimizer = "optimizer"
    const val Performance = "performance"
    const val LandscapeDashboard = "landscape_dashboard"
    const val Overlay = "overlay"
    const val OverlaySettings = "overlay_settings"
    const val Updates = "updates"

    fun asRoute(path: String): String = path
}
