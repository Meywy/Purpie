package dev.meywy.purpie.command

/**
 * Abstract base class for all Purpie commands.
 * All command implementations should extend this class.
 */
abstract class BaseCommand(val name: String) {
    /**
     * Build the command structure using CommandNodeBuilder.
     * This is called during command registration.
     */
    abstract fun CommandNodeBuilder.build()
}
