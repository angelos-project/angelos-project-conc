/**
 * Copyright (c) 2025-2026 by Kristoffer Paulsson <kristoffer.paulsson@talenten.se>.
 *
 * This software is available under the terms of the MIT license. Parts are licensed
 * under different terms if stated. The legal terms are attached to the LICENSE file
 * and are made available on:
 *
 *      https://opensource.org/licenses/MIT
 *
 * SPDX-License-Identifier: MIT
 *
 * Contributors:
 *      Kristoffer Paulsson - initial implementation
 */
package org.angproj.conc

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.yield

/**
 * A coroutine steward that remains dormant until explicitly woken up, executing a specified action
 * once for each registered wake-up event. The steward ensures that all wake-up signals are faithfully
 * queued and processed in order, making it suitable for scenarios where every trigger must be handled.
 *
 * The [wakeUp] method signals the steward to perform its action. Each call increments an internal counter,
 * guaranteeing that no wake-up is lost, even if the steward is already active. The steward processes
 * each wake-up event sequentially, executing the action once per event.
 *
 * The underlying coroutine [job] can be used for lifecycle management, such as cancellation or monitoring.
 *
 * Typical use cases include event-driven systems where every external trigger must be processed,
 * such as task queues, notification handlers, or ordered event processing.
 */
public abstract class Steward<E>(obj: E, action: suspend E.(CoroutineScope) -> Unit) : Awakable<Int>() {
    private var counter = 0

    override val job: Job = CoroutineScope(Dispatchers.Default).async {
        while (isActive) {
            sleep()
            while(counter > 0) {
                counter--
                obj.action(this)
            }
            yield()
        }
    }

    init { job.start() }

    /**
     * Signals the steward to wake up and execute its action.
     *
     * Each call increments the internal wake-up counter. The steward will execute its action
     * once for each registered wake-up event, ensuring all events are processed in order.
     *
     * @return The current count of remaining wake-up events after this call.
     */
    override fun wakeUp(): Int {
        counter++
        if(mutex.isLocked)
            mutex.unlock()
        return counter
    }
}

public fun<E> attend(
    obj: E, action: suspend E.(CoroutineScope) -> Unit
): Steward<E> = object : Steward<E>(obj, action) {}
