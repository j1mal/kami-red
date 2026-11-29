package org.kamiblue.client.plugin.api

import org.kamiblue.client.util.compat.*

import org.kamiblue.commons.interfaces.Nameable

interface IPluginClass : Nameable {
    val pluginMain: Plugin
}