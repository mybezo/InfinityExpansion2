package net.guizhanss.infinityexpansion2.utils

import io.github.thebusybiscuit.slimefun4.implementation.Slimefun
import net.guizhanss.infinityexpansion2.InfinityExpansion2
import net.guizhanss.infinityexpansion2.implementation.items.machines.abstracts.AbstractTickingMachine
import java.lang.reflect.Method
import java.util.logging.Level

/**
 * Connects the machines to the machine speed service of the Slimefun fork (machine-speed.yml and
 * `/sf tick speed`). It is looked up with reflection because InfinityExpansion2 is compiled against the plain
 * Slimefun API: on a Slimefun without that service every function returns the value it was given.
 *
 * Only durations and energy are scaled, the items of the machines are never touched.
 */
object SpeedHook {

    private const val SLIMEFUN = "io.github.thebusybiscuit.slimefun4.implementation.Slimefun"

    @Volatile
    private var unavailable = false

    @Volatile
    private var service: Any? = null
    private var getTicks: Method? = null
    private var getSpeed: Method? = null
    private var getMultiplier: Method? = null
    private var registerMachine: Method? = null
    private var set: Method? = null

    private fun service(): Any? {
        if (unavailable) return null
        service?.let { return it }
        return try {
            val found = Class.forName(SLIMEFUN).getMethod("getMachineSpeedService").invoke(null) ?: return null
            val type = found.javaClass
            getTicks = type.getMethod("getTicks", String::class.java, Int::class.javaPrimitiveType)
            getSpeed = type.getMethod("getSpeed", String::class.java)
            getMultiplier = type.getMethod("getMultiplier", String::class.java)
            registerMachine = type.getMethod("registerMachine", String::class.java)
            set = type.getMethod("set", String::class.java, Double::class.javaPrimitiveType)
            service = found
            found
        } catch (e: NoSuchMethodException) {
            // a Slimefun without the machine speed service
            unavailable = true
            null
        } catch (e: ClassNotFoundException) {
            unavailable = true
            null
        } catch (e: ReflectiveOperationException) {
            // Slimefun is not ready yet, try again later
            null
        } catch (e: RuntimeException) {
            null
        }
    }

    private fun disable(t: Throwable) {
        unavailable = true
        service = null
        InfinityExpansion2.log(Level.WARNING, "The machine speed service failed, disabling it: {0}", t.toString())
    }

    /** Registers a machine so that it appears in machine-speed.yml. */
    fun register(id: String) {
        val s = service() ?: return
        try {
            registerMachine!!.invoke(s, id)
        } catch (e: Exception) {
            disable(e)
        }
    }

    /**
     * The duration after the speed multiplier and the automatic factor, at least 1
     * (or [baseTicks] if the speed is not changed).
     */
    fun ticks(id: String, baseTicks: Int): Int {
        val s = service() ?: return baseTicks
        if (baseTicks <= 0) return baseTicks
        return try {
            getTicks!!.invoke(s, id, baseTicks) as Int
        } catch (e: Exception) {
            disable(e)
            baseTicks
        }
    }

    /** The multiplier of a machine in machine-speed.yml, 1 if it is not changed. */
    fun multiplier(id: String): Double {
        val s = service() ?: return 1.0
        return try {
            getMultiplier!!.invoke(s, id) as Double
        } catch (e: Exception) {
            disable(e)
            1.0
        }
    }

    /** Sets (and saves) the multiplier of a machine in machine-speed.yml. */
    fun setMultiplier(id: String, multiplier: Double): Boolean {
        val s = service() ?: return false
        return try {
            set!!.invoke(s, id, multiplier) as Boolean
        } catch (e: Exception) {
            disable(e)
            false
        }
    }

    /**
     * Scales the energy taken per tick so that the total energy of an operation stays the same when the
     * operation is faster or slower. [capacity] is the highest amount a machine can hold (ignored if 0 or less).
     */
    fun scaleEnergy(id: String, energy: Int, capacity: Int): Int {
        val s = service() ?: return energy
        if (energy <= 0) return energy
        val speed = try {
            (getSpeed!!.invoke(s, id) as Double).takeIf { it > 0 } ?: 1.0
        } catch (e: Exception) {
            disable(e)
            1.0
        }
        if (speed == 1.0) return energy
        var scaled = Math.round(energy * speed).coerceAtLeast(1L)
        if (capacity > 0) scaled = minOf(scaled, capacity.toLong())
        return minOf(scaled, Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Registers every machine which supports the speed in machine-speed.yml. Compressed machines are not listed,
     * they use the speed of their original machine.
     */
    fun registerMachines() {
        for (item in Slimefun.getRegistry().allSlimefunItems) {
            if (item is AbstractTickingMachine && item.supportsSpeed && item.timeSource == null) {
                register(item.id)
            }
        }
    }
}
