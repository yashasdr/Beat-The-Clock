package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// --- ViewModel ---

data class PomodoroState(
    val selectedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
)

class PomodoroViewModel : ViewModel() {
    private val _state = MutableStateFlow(PomodoroState())
    val state = _state.asStateFlow()
    
    private var timerJob: Job? = null
    
    fun setMinutes(minutes: Int) {
        if (!_state.value.isRunning) {
            _state.value = _state.value.copy(
                selectedMinutes = minutes,
                remainingSeconds = minutes * 60
            )
        }
    }
    
    fun toggleTimer() {
        val currentState = _state.value
        if (currentState.isRunning) {
            pause()
        } else {
            start()
        }
    }
    
    private fun start() {
        if (_state.value.remainingSeconds > 0) {
            _state.value = _state.value.copy(isRunning = true)
            timerJob = viewModelScope.launch {
                while (_state.value.remainingSeconds > 0) {
                    delay(1000)
                    _state.value = _state.value.copy(
                        remainingSeconds = _state.value.remainingSeconds - 1
                    )
                }
                _state.value = _state.value.copy(isRunning = false)
            }
        }
    }
    
    private fun pause() {
        _state.value = _state.value.copy(isRunning = false)
        timerJob?.cancel()
    }
    
    fun reset() {
        pause()
        _state.value = _state.value.copy(
            remainingSeconds = _state.value.selectedMinutes * 60
        )
    }
}

// --- Activity ---

class MainActivity : ComponentActivity() {
    private val viewModel: PomodoroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                PomodoroScreen(viewModel)
            }
        }
    }
}

// --- UI ---

@Composable
fun PomodoroScreen(viewModel: PomodoroViewModel) {
    val state by viewModel.state.collectAsState()
    
    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60
    val timeString = String.format("%02d:%02d", minutes, seconds)
    
    val progress = if (state.selectedMinutes > 0) {
        state.remainingSeconds.toFloat() / (state.selectedMinutes * 60).toFloat()
    } else {
        0f
    }
    
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1000),
        label = "progress"
    )
    
    val accentColor = Color(0xFFE2F163)
    val bgColor = Color(0xFF0F0F0F)
    val trackColor = Color(0xFF2A2A2A)
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = bgColor
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(48.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ACCOUNTABILITY",
                    color = Color.White,
                    letterSpacing = 8.sp,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(300.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeString,
                            color = Color.White,
                            fontSize = 72.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.testTag("timer_text")
                        )
                        if (!state.isRunning && state.remainingSeconds != state.selectedMinutes * 60) {
                            Text(
                                text = "PAUSED",
                                color = Color.Gray,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 4.sp
                            )
                        }
                    }
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.reset() },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(trackColor)
                            .testTag("reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Timer",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .clickable { viewModel.toggleTimer() }
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.isRunning) "Pause Timer" else "Start Timer",
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                
                if (!state.isRunning) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "FOCUS TIME",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Slider(
                            value = state.selectedMinutes.toFloat(),
                            onValueChange = { viewModel.setMinutes(it.toInt()) },
                            valueRange = 1f..60f,
                            steps = 59,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = trackColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .testTag("time_slider")
                        )
                        Text(
                            text = "${state.selectedMinutes} min",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(104.dp))
                }
            }
        }
    }
}

