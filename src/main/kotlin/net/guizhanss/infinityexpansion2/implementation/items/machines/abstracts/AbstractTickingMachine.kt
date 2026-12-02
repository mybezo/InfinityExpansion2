package net.guizhanss.infinityexpansion2.implementation.items.machines.abstracts

import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.items.settings.IntRangeSetting
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent
import io.github.thebusybiscuit.slimefun4.core.networks.energy.EnergyNetComponentType
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset
import net.guizhanss.guizhanlib.slimefun.machines.TickingMenuBlock
import net.guizhanss.infinityexpansion2.core.items.attributes.Compressible
import net.guizhanss.infinityexpansion2.core.items.attributes.CustomTickRateMachine
import net.guizhanss.infinityexpansion2.core.items.attributes.EnergyTickingConsumer
import net.guizhanss.infinityexpansion2.core.config.MachineTime
import net.guizhanss.infinityexpansion2.core.menu.MenuLayout
import net.guizhanss.infinityexpansion2.implementation.IEItems
import net.guizhanss.infinityexpansion2.utils.items.GuiItems
import net.guizhanss.infinityexpansion2.utils.SpeedHook
import org.bukkit.block.Block
import org.bukkit.inventory.ItemStack

/**
 * A ticking machine consumes energy every tick, and runs with a custom tick rate.
 */
abstract class AbstractTickingMachine(
    itemGroup: ItemGroup,
    itemStack: SlimefunItemStack,
    recipeType: RecipeType,
    recipe: Array<out ItemStack?>,
    val layout: MenuLayout,
    val defaultEnergyPerTick: Int,
    tickRate: Int = 1,
) : TickingMenuBlock(itemGroup, itemStack, recipeType, recipe), EnergyNetComponent, EnergyTickingConsumer,
    CustomTickRateMachine, Compressible {

    // should avoid accessing this directly, use getCustomTickRate() instead
    protected val tickRateSetting = IntRangeSetting(this, "tick-rate", 1, tickRate, 3600)

    // should avoid accessing this directly, use getEnergyConsumptionPerTick() instead
    protected val energyPerTickSetting = IntRangeSetting(this, "energy-per-tick", 1, defaultEnergyPerTick, 1_000_000_000)

    init {
        addItemSetting(tickRateSetting, energyPerTickSetting)
    }

    override var multiplier: Int = 1

    override var timeSource: SlimefunItem? = null

    /**
     * The item whose time settings are used: the original machine for compressed machines, otherwise itself.
     */
    protected val timeItem: AbstractTickingMachine get() = timeSource as? AbstractTickingMachine ?: this

    /**
     * The machine id used for `machine-time` in config.yml (compressed machines use the original id).
     */
    protected val timeId: String get() = timeItem.id.removePrefix(IEItems.prefix)

    /**
     * Whether the speed of machine-speed.yml of the Slimefun fork changes the speed of this machine.
     */
    open val supportsSpeed: Boolean get() = false

    /**
     * True: the speed shortens the time between two process calls (one output per call).
     * False: the speed shortens the interval between outputs, see [speedOperations].
     */
    protected open val speedByRate: Boolean get() = true

    /**
     * The id used for machine-speed.yml (compressed machines use the id of the original machine).
     */
    protected val speedId: String get() = timeItem.id

    /**
     * Apply the speed to an amount of operations, at least 1 (unchanged if the machine does not support the speed).
     */
    protected fun speedOperations(base: Int): Int =
        if (supportsSpeed) SpeedHook.ticks(speedId, base) else base

    private val processPeriod: Int
        get() = if (supportsSpeed && speedByRate) SpeedHook.ticks(speedId, getCustomTickRate()) else getCustomTickRate()

    /**
     * The energy of one process call with the speed: faster machines take more energy per call,
     * so the energy of one output stays the same.
     */
    protected fun speedEnergy(energy: Int, capacity: Int = 0): Int =
        if (supportsSpeed) SpeedHook.scaleEnergy(speedId, energy, capacity) else energy

    override fun getCustomTickRate(): Int =
        (timeSource as? AbstractTickingMachine)?.getCustomTickRate() ?: tickRateSetting.value

    /**
     * Convert real seconds to the amount of operations of this machine (affected by the tick rate), at least 1.
     */
    protected fun secondsToOperations(seconds: Double): Int =
        Math.round(seconds / (MachineTime.secondsPerTick * getCustomTickRate())).toInt().coerceAtLeast(1)

    override fun getEnergyConsumptionPerTick() = energyPerTickSetting.value

    override fun setup(preset: BlockMenuPreset) {
        layout.setupPreset(preset)
    }

    override fun getInputSlots() = layout.inputSlots

    override fun getOutputSlots() = layout.outputSlots

    override fun getCapacity() =
        (maxOf(getEnergyConsumptionPerTick(), speedEnergy(getEnergyConsumptionPerTick())).toLong() * 2)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    override fun getEnergyComponentType() = EnergyNetComponentType.CONSUMER

    override fun tick(b: Block, menu: BlockMenu) {
        val energy = speedEnergy(getEnergyConsumptionPerTick())
        if (getCharge(menu.location) < energy) {
            menu.setStatus {
                GuiItems.noPower(energy, getCharge(menu.location), capacity)
            }
        } else if (tickCount % processPeriod == 0 && process(b, menu)) {
            removeCharge(menu.location, energy)
        }
    }

    protected abstract fun process(b: Block, menu: BlockMenu): Boolean

    /**
     * For compressed machines that only run [units] of the combined machines,
     * consume the energy of these machines only.
     *
     * The process should return false after calling this, so the full energy is not consumed again.
     */
    protected fun consumePartialEnergy(menu: BlockMenu, units: Long) {
        val energy = speedEnergy(getEnergyConsumptionPerTick()).toLong() / multiplier * units
        removeCharge(menu.location, energy.coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
    }

    protected fun BlockMenu.setStatus(itemStack: () -> ItemStack) {
        if (hasViewer()) {
            replaceExistingItem(layout.statusSlot, itemStack())
        }
    }
}
