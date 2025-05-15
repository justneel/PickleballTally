package com.justneel.pickleballtally.chooseserver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperState
import com.justneel.pickleballtally.scorekeeper.Side
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChooseServerActivity : ComponentActivity() {
    val viewModel: ChooseServerViewModel by viewModels()
    val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback { }
    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(ambientObserver)
        installSplashScreen()
        setContent {
            PickleballTallyTheme {
                Scaffold(
                    timeText = {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.caption1.copy(color = MaterialTheme.colors.primary),
                        )
                    }
                ) {
                    ChooseServingSideUI()
                }
            }
        }
    }

    @Composable
    private fun ChooseServingSideUI() {
        ScalingLazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.choose_serving_side_title),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colors.onSurface,
                    style = MaterialTheme.typography.title3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }
            item {
                Button(
                    onClick = { viewModel.chooseServingSide(Side.OPPOSING) },
                    modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize)
                ) {
                    Text(
                        text = stringResource(R.string.opposing_side_selection),
                        color = MaterialTheme.colors.onPrimary,
                        style = MaterialTheme.typography.button,
                    )
                }
            }
            item {
                Button(
                    onClick = { viewModel.chooseServingSide(Side.LOCAL) },
                    modifier = Modifier.fillMaxWidth().size(ButtonDefaults.SmallButtonSize)
                ) {
                    Text(
                        text = stringResource(R.string.local_side_selection),
                        color = MaterialTheme.colors.onPrimary,
                        style = MaterialTheme.typography.button,
                    )
                }
            }

            item {
                IconButton(
                    onClick = { viewModel.openSettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "", tint = MaterialTheme.colors.primary)
                }
            }
        }
    }

}