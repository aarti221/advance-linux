package com.nexos.app.core.model

/**
 * PerformanceMode — user-selectable gaming performance profiles.
 * Each profile has a friendly label and a risk/reversibility description.
 */
enum class PerformanceMode(val label: String, val description: String) {
    Standard(
        label = "Standard",
        description = "Minimal changes. Normal Android behavior. Monitoring available where supported."
    ),
    Balanced(
        label = "Balanced",
        description = "Moderate, supported optimizations. Reasonable battery and thermal behavior."
    ),
    Performance(
        label = "Performance",
        description = "Prioritize supported performance settings. Monitor thermal conditions. May increase battery use and heat."
    ),
    Extreme(
        label = "Extreme",
        description = "Only verified, device-specific options. Never bypasses thermal protections. Requires explicit confirmation."
    ),
    Custom(
        label = "Custom",
        description = "Choose individual optimization features. Shows available, enabled, unsupported, or permission-required status."
    );
}
