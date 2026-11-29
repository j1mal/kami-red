package org.kamiblue.client.util

import org.kamiblue.client.util.compat.*

class TaskState(done: Boolean = false) {
    var done = done
        set(_) {
            field = true
        }
}