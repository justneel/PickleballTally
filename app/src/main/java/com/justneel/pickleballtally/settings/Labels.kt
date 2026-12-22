// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally.settings

import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.Input


val INPUT_TO_STRING = buildMap {
    put(Input.SWIPE_FROM_TOP, R.string.input_swipe_from_top)
    put(Input.SWIPE_FROM_BOTTOM, R.string.input_swipe_from_bottom)
    put(Input.SWIPE_FROM_LEFT, R.string.input_swipe_from_left)
    put(Input.SWIPE_FROM_RIGHT, R.string.input_swipe_from_right)

    put(Input.SINGLE_TAP_TOP, R.string.input_single_tap_top)
    put(Input.DOUBLE_TAP_TOP, R.string.input_double_tap_top)
//    put(Input.LONG_PRESS_TOP, R.string.input_long_press_top)

    put(Input.SINGLE_TAP_BOTTOM, R.string.input_single_tap_bottom)
    put(Input.DOUBLE_TAP_BOTTOM, R.string.input_double_tap_bottom)
//    put(Input.LONG_PRESS_BOTTOM, R.string.input_long_press_bottom)

    put(Input.LONG_PRESS_SCREEN, R.string.input_long_press_screen)
}

val SETTING_CONTROL_STRING = buildMap {
    put(ControlsWithInputs.Undo, R.string.control_undo)
    put(ControlsWithInputs.ResetGame, R.string.control_reset_game)
    put(ControlsWithInputs.OpposingSideScore, R.string.control_opposing_side_score)
    put(ControlsWithInputs.LocalSideScore, R.string.control_local_side_score)
}