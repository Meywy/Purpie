# Purpie Module System - Setup Complete

## What Was Created

### Core Module System

1. **Module.kt** - Base class for all modules
   - Defines module properties (name, description, category)
   - Handles enable/disable lifecycle
   - Provides onTick() and onRender() hooks
   - Supports categories: RENDER, COMBAT, MOVEMENT, MISC

2. **ModuleManager.kt** - Central module registry
   - Manages all registered modules
   - Handles tick and render events for active modules
   - Provides module lookup and filtering

### Example Modules

3. **ExampleHudModule.kt** - Example HUD display module
   - Shows "Example HUD Active!" text on screen
   - Demonstrates how to create a visual HUD element
   - Located at position (100, 100) by default

4. **TimerModule.kt** - 5-second repeating timer
   - Displays a countdown timer that resets every 5 seconds
   - Shows remaining time in green text
   - Located at position (100, 150) by default

### HUD System

5. **HudElement.kt** - Base class for draggable HUD elements
   - Supports drag-and-drop repositioning
   - Defines render method for custom drawing
   - Tracks position and size

6. **HudManager.kt** - Manages all HUD elements
   - Renders all active HUD elements
   - Handles drag-and-drop in edit mode
   - Shows green borders around elements in edit mode

### GUI

7. **ModuleMenuScreen.kt** - Main configuration GUI
   - Shows all modules with ON/OFF toggles
   - "HUD Edit Mode" button to enable dragging HUD elements
   - Green borders appear around HUD elements in edit mode
   - Doesn't pause the game

### Integration

8. **InGameHudMixin.java** - Hooks into game rendering
   - Injects into InGameHud.render() to draw HUD elements

9. **MinecraftClientMixin.java** - Hooks into game tick
   - Injects into MinecraftClient.tick() to update modules

10. **PurpieClient.kt** - Client initialization
    - Initializes the module manager
    - Registers `/purpie` command to open the menu

## How to Use

### Opening the Menu
Type `/purpie` in chat to open the module menu.

### Enabling Modules
1. Open the menu with `/purpie`
2. Click on any module button to toggle it ON/OFF
3. Green [ON] means enabled, Red [OFF] means disabled

### Editing HUD Positions
1. Open the menu with `/purpie`
2. Click "HUD Edit Mode: OFF" to enable edit mode
3. Green borders will appear around HUD elements
4. Click and drag any HUD element to reposition it
5. Click "HUD Edit Mode: ON" again to disable edit mode, or close the menu

### Adding New Modules

To create a new module:

```kotlin
package dev.meywy.purpie.module.impl

import dev.meywy.purpie.module.Module

class MyCustomModule : Module(
    name = "My Module",
    description = "Does something cool",
    category = Category.MISC
) {
    override fun onEnable() {
        // Called when module is enabled
    }

    override fun onDisable() {
        // Called when module is disabled
    }

    override fun onTick() {
        // Called every game tick while enabled
    }
}
```

Then register it in **ModuleManager.kt**:
```kotlin
init {
    register(ExampleHudModule())
    register(TimerModule())
    register(MyCustomModule()) // Add this line
}
```

### Adding HUD Modules

For modules that display on-screen:

```kotlin
class MyHudModule : Module(
    name = "My HUD",
    description = "Shows info on screen",
    category = Category.RENDER
) {
    private val hudElement = object : HudElement(100f, 200f, 150f, 30f) {
        override fun render(context: DrawContext, tickDelta: Float) {
            val mc = MinecraftClient.getInstance()
            // Draw your HUD here
            context.drawText(
                mc.textRenderer,
                "My Text",
                x.toInt() + 5,
                y.toInt() + 5,
                0xFFFFFF,
                true
            )
        }
    }

    override fun onEnable() {
        HudManager.addElement(hudElement)
    }

    override fun onDisable() {
        HudManager.removeElement(hudElement)
    }
}
```

## Project Structure

```
src/client/kotlin/dev/meywy/purpie/
├── module/
│   ├── Module.kt
│   ├── ModuleManager.kt
│   └── impl/
│       ├── ExampleHudModule.kt
│       └── TimerModule.kt
├── ui/
│   ├── hud/
│   │   ├── HudElement.kt
│   │   └── HudManager.kt
│   └── screen/
│       └── ModuleMenuScreen.kt
└── PurpieClient.kt

src/client/java/dev/meywy/purpie/mixin/client/
├── InGameHudMixin.java
└── MinecraftClientMixin.java
```

## Notes

- The module system is initialized on client startup
- HUD elements can be dragged and repositioned in edit mode
- Module states are not persisted (reset on restart)
- The menu doesn't pause the game for convenience
- All rendering happens after the main HUD rendering

