package dev.meywy.purpie.module

import dev.meywy.purpie.module.impl.*
import dev.meywy.purpie.module.impl.dungeon.AutoKick
import net.minecraft.client.gui.GuiGraphics
import org.slf4j.LoggerFactory
import java.lang.reflect.Modifier

object ModuleManager {
    private val logger = LoggerFactory.getLogger("PurpieModuleManager")
    private val modules = mutableListOf<Module>()
    private val modulesByName = mutableMapOf<String, Module>()
    
    init {
        autoDiscoverModules()
    }
    
    // Auto-discovery using reflection with fallback mechanism
    private fun autoDiscoverModules() {
        logger.info("Auto-discovering modules...")
        
        try {
            // Get the classpath URL
            val classLoader = ModuleManager::class.java.classLoader
            val implPackage = "dev.meywy.purpie.module.impl"
            
            // Try to load classes from the impl package
            val classes = findClassesInPackage(implPackage)
            
            var discoveredCount = 0
            classes.forEach { className ->
                try {
                    val clazz = Class.forName(className)
                    
                    // Check if it's a concrete Module subclass
                    if (Module::class.java.isAssignableFrom(clazz) && 
                        !Modifier.isAbstract(clazz.modifiers) &&
                        clazz != Module::class.java) {
                        
                        // Try to instantiate with no-arg constructor
                        try {
                            val instance = clazz.getDeclaredConstructor().newInstance() as Module
                            register(instance)
                            logger.info("Discovered module: ${instance.name}")
                            discoveredCount++
                        } catch (e: Exception) {
                            logger.warn("Failed to instantiate module class: $className", e)
                        }
                    }
                } catch (e: ClassNotFoundException) {
                    logger.debug("Class not found: $className")
                } catch (e: Exception) {
                    logger.warn("Failed to load module class: $className", e)
                }
            }
            
            // If no modules were discovered, use fallback
            if (discoveredCount == 0) {
                logger.info("No modules discovered via reflection, using fallback mechanism...")
                loadModulesFallback()
            }
        } catch (e: Exception) {
            logger.warn("Failed to auto-discover modules, using fallback mechanism...", e)
            loadModulesFallback()
        }
    }
    
    // Fallback mechanism to manually load known modules
    private fun loadModulesFallback() {
        try {
            logger.info("Loading modules via fallback mechanism...")
            
            val modules = listOf(
                AutoKick()
            )
            
            modules.forEach { module ->
                try {
                    register(module)
                    logger.info("Loaded module via fallback: ${module.name}")
                } catch (e: Exception) {
                    logger.warn("Failed to load module via fallback: ${module::class.simpleName}", e)
                }
            }
        } catch (e: Exception) {
            logger.error("Fallback module loading failed", e)
        }
    }
    
    private fun findClassesInPackage(packageName: String): List<String> {
        val classes = mutableListOf<String>()
        val packagePath = packageName.replace(".", "/")
        
        try {
            val classLoader = ModuleManager::class.java.classLoader
            val resources = classLoader.getResources(packagePath)
            
            while (resources.hasMoreElements()) {
                val resource = resources.nextElement()
                val file = java.io.File(resource.toURI())
                
                if (file.isDirectory) {
                    file.listFiles()?.forEach { f ->
                        if (f.name.endsWith(".class")) {
                            val className = packageName + "." + f.name.removeSuffix(".class")
                            classes.add(className)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            logger.debug("Could not find classes in package: $packageName", e)
        }
        
        return classes
    }
    
    fun register(module: Module) {
        modules.add(module)
        modulesByName[module.name] = module
        logger.info("Registered module: ${module.name}")
    }
    
    fun onTick() {
        modules.forEach { module ->
            if (module.enabled) {
                try {
                    module.onTick()
                } catch (e: Exception) {
                    logger.error("Error in module ${module.name} tick", e)
                }
            }
        }
    }
    
    fun onRender(context: GuiGraphics, tickDelta: Float) {
        modules.forEach { module ->
            if (module.enabled) {
                try {
                    module.onRender(context, tickDelta)
                } catch (e: Exception) {
                    logger.error("Error in module ${module.name} render", e)
                }
            }
        }
    }
    
    fun getModule(name: String): Module? = modulesByName[name]
    
    fun getAllModules(): List<Module> = modules.toList()
    
    fun getModulesByCategory(category: Module.Category): List<Module> = 
        modules.filter { it.category == category }
    
    fun toggleModule(name: String) {
        val module = getModule(name) ?: return
        if (module.enabled) {
            module.enabled = false
            module.onDisable()
        } else {
            module.enabled = true
            module.onEnable()
        }
    }
}
