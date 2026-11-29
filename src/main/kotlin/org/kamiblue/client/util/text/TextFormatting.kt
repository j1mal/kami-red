package org.kamiblue.client.util.text

import org.kamiblue.client.util.compat.*

import net.minecraft.util.Formatting
import org.kamiblue.client.util.color.EnumTextColor

fun formatValue(value: String) = Formatting.GRAY format "[$value]"

fun formatValue(value: Any) = Formatting.GRAY format "[$value]"

fun formatValue(value: Int) = Formatting.GRAY format "($value)"

infix fun Formatting.format(value: Any) = "$this$value${Formatting.RESET}"

infix fun EnumTextColor.format(value: Any) = "$this$value${Formatting.RESET}"