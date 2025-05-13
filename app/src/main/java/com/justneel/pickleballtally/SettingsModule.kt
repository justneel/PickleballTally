package com.justneel.pickleballtally

import android.content.Context
import androidx.datastore.core.DataStore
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
        fileName = "tally_settings.pb",
        serializer = SettingsSerializer
    )

    @Provides
    fun provideSettings(@ApplicationContext context: Context) : DataStore<TallySettings>{
        return context.settingsDataStore
    }
}