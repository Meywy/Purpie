package dev.meywy.purpie.module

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
            val implPackage = "dev.meywy.purpie.module.impl"
            val classes = findClassesInPackage(implPackage)
            
            val discoveredCount = classes.count { className ->
                tryLoadModule(className)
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
    
    /**
     * Try to load and register a single module by class name
     * @return true if module was successfully loaded, false otherwise
     */
    private fun tryLoadModule(className: String): Boolean {
        return try {
            val clazz = Class.forName(className)
            
            when {
                !Module::class.java.isAssignableFrom(clazz) -> false
                Modifier.isAbstract(clazz.modifiers) -> false
                clazz == Module::class.java -> false
                else -> tryInstantiateModule(clazz)
            }
        } catch (e: ClassNotFoundException) {
            logger.debug("Class not found: $className")
            false
        } catch (e: Exception) {
            logger.warn("Failed to load module class: $className", e)
            false
        }
    }
    
    /**
     * Try to instantiate a module class using reflection
     * @return true if instantiation was successful, false otherwise
     */
    private fun tryInstantiateModule(clazz: Class<*>): Boolean {
        return try {
            val instance = clazz.getDeclaredConstructor().newInstance() as Module
            register(instance)
            logger.info("Discovered module: ${instance.name}")
            true
        } catch (e: Exception) {
            logger.warn("Failed to instantiate module class: ${clazz.name}", e)
            false
        }
    }
    
    // Fallback mechanism to manually load known modules
    private fun loadModulesFallback() {
        try {
            logger.info("Loading modules via fallback mechanism...")
            
            val modules = listOf<Module>(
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
        when {
            module.enabled -> {
                module.enabled = false
                module.onDisable()
            }
            else -> {
                module.enabled = true
                module.onEnable()
            }
        }
    }
}
