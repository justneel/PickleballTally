// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.google.android.wearable;

/** Stands in for the Wear OS system library, which exists only on watches. */
public class WearableSharedLib {
    public static int version() {
        return 1;
    }
}
