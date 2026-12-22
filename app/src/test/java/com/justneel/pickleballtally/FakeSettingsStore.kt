// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import androidx.datastore.core.DataStore
import com.justneel.pickleballtally.proto.TallySettings
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps settings in memory, so that tests don't share a file. */
class FakeSettingsStore(initial: TallySettings = DEFAULT_SETTINGS) : DataStore<TallySettings> {
    override val data = MutableStateFlow(initial)

    override suspend fun updateData(
        transform: suspend (t: TallySettings) -> TallySettings
    ): TallySettings = transform(data.value).also { data.value = it }
}
