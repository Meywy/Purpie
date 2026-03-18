package dev.meywy.purpie.config

// Base settings interface (optional, for type safety)
interface ModuleSettings

// Crop Counter Settings
data class CropCounterSettings(
    var enabled: Boolean = true,
    var showCropsPerMinute: Boolean = true,
    var showCoinsPerHour: Boolean = true,
    var hudX: Int = 50,
    var hudY: Int = 50,
    var scale: Float = 1.0f,
    var textColor: Int = 0xFFFFFF,
    var showBackground: Boolean = true
) : ModuleSettings

// Item Cooldown Tracker Settings
data class ItemCooldownSettings(
    var enabled: Boolean = true,
    var showAbilityCooldowns: Boolean = true,
    var showToolDurability: Boolean = true,
    var barColor: Int = 0xFF0000,
    var warningColor: Int = 0xFFFF00,
    var barHeight: Int = 20,
    var barWidth: Int = 200,
    var opacity: Float = 0.8f,
    var hudX: Int = 100,
    var hudY: Int = 200
) : ModuleSettings

// Mining Progress Settings
data class MiningProgressSettings(
    var enabled: Boolean = true,
    var trackBlocksMined: Boolean = true,
    var trackOresFound: Boolean = true,
    var showBlocksPerSecond: Boolean = true,
    var primaryColor: Int = 0x00FF00,
    var warningColor: Int = 0xFF0000,
    var updateFrequency: Float = 1.0f,
    var hudX: Int = 10,
    var hudY: Int = 10,
    var showBorder: Boolean = true,
    var borderThickness: Int = 2
) : ModuleSettings

// Inventory Value Calculator Settings
data class InventoryValueSettings(
    var enabled: Boolean = true,
    var includeCursorItem: Boolean = true,
    var includeBackpackValue: Boolean = true,
    var lowValueColor: Int = 0xFF6B6B,
    var midValueColor: Int = 0xFFA500,
    var highValueColor: Int = 0x00FF00,
    var showTotalValue: Boolean = true,
    var showPerSlotValue: Boolean = false,
    var displayFormat: String = "COMPACT",
    var currencySymbol: String = "G",
    var minValueThreshold: Int = 1000,
    var scale: Float = 1.0f,
    var transparency: Float = 0.85f,
    var hudX: Int = 200,
    var hudY: Int = 50,
    var showBackground: Boolean = true
) : ModuleSettings
