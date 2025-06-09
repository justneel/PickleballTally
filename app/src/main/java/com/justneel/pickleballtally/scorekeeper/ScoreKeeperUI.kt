package com.justneel.pickleballtally.scorekeeper

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.CurvedDirection
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedModifier
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.foundation.background
import androidx.wear.compose.foundation.curvedColumn
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.foundation.padding
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.curvedText
import androidx.wear.compose.material.dialog.Alert
import com.justneel.pickleballtally.HeartRateModel
import com.justneel.pickleballtally.HeartRateZoneUI
import com.justneel.pickleballtally.Navigator
import com.justneel.pickleballtally.R
import com.justneel.pickleballtally.proto.Input
import com.justneel.pickleballtally.proto.TallySettings
import com.justneel.pickleballtally.ui.theme.PickleballTallyTheme
import com.justneel.pickleballtally.ui.theme.errorContainerDark
import com.justneel.pickleballtally.ui.theme.onTertiaryDark
import com.justneel.pickleballtally.ui.theme.tertiaryContainerDark
import com.justneel.pickleballtally.ui.theme.tertiaryDark
import kotlinx.coroutines.delay
import kotlin.math.abs

class ScoreKeeperUI(
    val viewModel: ScoreKeeperViewModel,
    val heartRateModel: HeartRateModel,
    val navigator: Navigator
) {
    @Composable
    fun Render() {
        val state by viewModel.uiState.collectAsState()
        val settings by viewModel.settings.collectAsState(TallySettings.getDefaultInstance())
        val ignoredInputCount by viewModel.ignoredInputCount.collectAsState()

        PickleballTallyTheme {
            Scaffold(
                timeText = {
                    if (settings.showTime) {
                        TimeText(
                            timeTextStyle = MaterialTheme.typography.body1.copy(color = MaterialTheme.colors.primary),
                        )
                    }
                }
            ) {
                if (state.showResetConfirmation) {
                    ResetConfirmation()
                } else {
                    UI(state, settings)
                }

                if (settings.showHeartRate) {
                    val heartState by heartRateModel.heartRateState.collectAsState()
                    HeartRateZoneUI(heartState, dimMode = state.dimMode)
                }

                val textStyle =
                    CurvedTextStyle(MaterialTheme.typography.caption1.copy(color = onTertiaryDark))
                val actionText = stringResource(
                    when (state.lastAction) {
                        Action.Start -> R.string.action_start
                        Action.SameServer -> R.string.action_same_server
                        Action.ChangeServer -> R.string.action_change_server
                        Action.SideOut -> R.string.action_side_out
                    }
                )

                ShowForTime(key = "action-${state.count}", time = 10000) {
                    CurvedLayout(
                        anchor = 90f,
                        angularDirection = CurvedDirection.Angular.Reversed,
                        modifier = Modifier.alpha(0.7f)
                    ) {
                        curvedRow(
                            modifier = CurvedModifier.background(tertiaryDark, cap = StrokeCap.Round).padding(2.dp)
                        ) {
                            curvedText(
                                text = actionText,
                                style = textStyle,
                                modifier = CurvedModifier.padding(angular = 4.dp)
                            )
                        }
                    }
                }

                if (ignoredInputCount > 0) {
                    ShowForTime(
                        key = "ignore-$ignoredInputCount",
                        time = 3000,
                        modifier = Modifier.rotate(-30f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.7f),
                        ) {
                            Chip(
                                onClick = {},
                                colors = ChipDefaults.primaryChipColors(backgroundColor = errorContainerDark),
                                label = {
                                    Text(
                                        text = stringResource(R.string.ignored_input),
                                        style = MaterialTheme.typography.display3
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ShowForTime(
        modifier: Modifier = Modifier,
        key: Any,
        time: Long,
        content: @Composable () -> Unit
    ) {
        var showItem by remember(key) { mutableStateOf(false) }
        LaunchedEffect(key) {
            showItem = true
            delay(time)
            showItem = false
        }

        AnimatedVisibility(
            visible = showItem,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = modifier
        ) {
            content()
        }
    }

    @Composable
    private fun UI(state: ScoreKeeperState, settings: TallySettings) {
        val draggableState = rememberDraggableState { }
        val vertDraggableState = rememberDraggableState { }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        if (abs(velocity) > MIN_VELOCITY_FOR_SWIPE) {
                            if (velocity > 0) {
                                viewModel.processInput(Input.SWIPE_FROM_LEFT)
                            } else {
                                viewModel.processInput(Input.SWIPE_FROM_RIGHT)
                            }
                        }
                    },
                )
                .draggable(
                    state = vertDraggableState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (abs(velocity) > MIN_VELOCITY_FOR_SWIPE) {
                            if (velocity > 0) {
                                viewModel.processInput(Input.SWIPE_FROM_TOP)
                            } else {
                                viewModel.processInput(Input.SWIPE_FROM_BOTTOM)
                            }
                        }
                    }
                )

        ) {
            CourtUI(state, settings)
        }
    }

    @Composable
    private fun CourtUI(state: ScoreKeeperState, settings: TallySettings) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Opposing side
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .combinedClickable(
                        onClick = { viewModel.processInput(Input.SINGLE_TAP_TOP) },
                        onDoubleClick = { viewModel.processInput(Input.DOUBLE_TAP_TOP) },
                        onLongClick = { viewModel.processInput(Input.LONG_PRESS_SCREEN) }
                    )
            ) {
                // Positions are flipped on this side
                PlayerBox(
                    state = state,
                    side = Side.OPPOSING,
                    position = PlayerPosition.Right,
                    modifier = Modifier.weight(1f)
                )
                PlayerSeparater()
                PlayerBox(
                    state = state,
                    side = Side.OPPOSING,
                    position = PlayerPosition.Left,
                    modifier = Modifier.weight(1f),
                )
            }
            ScoreBox(
                state,
                modifier = Modifier.combinedClickable(
                    onClick = { },
                    onLongClick = { viewModel.processInput(Input.LONG_PRESS_SCREEN) }
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .combinedClickable(
                        onClick = { viewModel.processInput(Input.SINGLE_TAP_BOTTOM) },
                        onDoubleClick = { viewModel.processInput(Input.DOUBLE_TAP_BOTTOM) },
                        onLongClick = { viewModel.processInput(Input.LONG_PRESS_SCREEN) }
                    )
            ) {
                PlayerBox(
                    state = state,
                    side = Side.LOCAL,
                    position = PlayerPosition.Left,
                    modifier = Modifier.weight(1f),
                )
                PlayerSeparater()
                PlayerBox(
                    state = state,
                    side = Side.LOCAL,
                    position = PlayerPosition.Right,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    @Composable
    private fun PlayerSeparater(modifier: Modifier = Modifier) {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .width(2.dp)
                .background(MaterialTheme.colors.onSurface.copy(alpha = .6f))
        )
    }

    @Composable
    private fun ScoreBox(state: ScoreKeeperState, modifier: Modifier = Modifier) {
        Text(
            text = "${state.servingPoints} - ${state.receivingPoints} - ${state.serverCount}",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colors.onPrimary,
            style = MaterialTheme.typography.display1,
            modifier = modifier
                .fillMaxWidth()
                .background(MaterialTheme.colors.primary)
                .padding(vertical = 2.dp)
        )
    }

    private fun isServer(
        state: ScoreKeeperState,
        side: Side,
        position: PlayerPosition
    ): Boolean {
        return state.servingSide == side && state.serverPosition == position
    }

    @Composable
    private fun PlayerBox(
        modifier: Modifier = Modifier,
        state: ScoreKeeperState,
        side: Side,
        position: PlayerPosition,
    ) {
        val isServer = isServer(state, side, position)

        var boxModifier = modifier
            .fillMaxHeight()

        if (isServer) {
            val infiniteTransition = rememberInfiniteTransition()
            if (state.dimMode) {
                boxModifier = boxModifier.background(tertiaryContainerDark)
            } else {
                val bgColor by infiniteTransition.animateColor(
                    initialValue = MaterialTheme.colors.surface,
                    targetValue = tertiaryContainerDark,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
                boxModifier = boxModifier.background(bgColor)
            }
        }

        val alignment =
            if (side == Side.OPPOSING && position == PlayerPosition.Right) {
                Alignment.BottomEnd
            } else if (side == Side.OPPOSING && position == PlayerPosition.Left) {
                Alignment.BottomStart
            } else if (side == Side.LOCAL && position == PlayerPosition.Right) {
                Alignment.TopStart
            } else if (side == Side.LOCAL && position == PlayerPosition.Left) {
                Alignment.TopEnd
            } else {
                throw IllegalArgumentException()
            }
        Box(
            contentAlignment = alignment,
            modifier = boxModifier.padding(8.dp)
        ) {
            if (isServer) {
                PickleBall(
                    modifier = Modifier
                        .width(48.dp)
                        .height(48.dp)
                )
            }
        }
    }

    @Composable
    private fun PickleBall(modifier: Modifier = Modifier) {
        Image(
            painter = painterResource(R.drawable.pickball_ball),
            contentDescription = "",
            modifier = modifier
        )
    }

    companion object {
        private val MIN_VELOCITY_FOR_SWIPE = 1000.0
    }

    @Composable
    private fun ResetConfirmation() {
        Alert(
            title = {
                Text(
                    text = stringResource(R.string.new_game_confirmation),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            negativeButton = {
                Button(
                    colors = ButtonDefaults.secondaryButtonColors(),
                    onClick = {
                        viewModel.onResetConfirmation(false)
                    }) {
                    Text(stringResource(R.string.btn_decline))
                }
            },
            positiveButton = {
                Button(onClick = {
                    navigator.newGame()
                }) { Text(stringResource(R.string.btn_confirm)) }
            }
        ) { }

    }
}
