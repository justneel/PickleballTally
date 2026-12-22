// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import com.justneel.pickleballtally.proto.TallySettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object SettingsModule {
    private val Context.settingsDataStore: DataStore<TallySettings> by dataStore(
        fileName = "tallysetting.pb",
        serializer = SettingsSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { DEFAULT_SETTINGS },
    )

    @Provides
    fun provideSettings(@ApplicationContext context: Context) : DataStore<TallySettings>{
        return context.settingsDataStore
    }
}