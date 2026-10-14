package com.alexchavarin.motus

import androidx.compose.runtime.Composable

/** Large-screen training uses the same polished dashboard as the phone, reflowed to three columns. */
@Composable
fun WideGymScreen(
    minutes: Int, sport: MotusSport, onSport: (MotusSport) -> Unit,
    onMinutes: (Int) -> Unit, error: String,
    onBack: () -> Unit, onNext: () -> Unit, onWeather: () -> Unit,
    onMyRoutine: () -> Unit = {}
) {
    MotusTrainingDashboard(minutes, sport, onSport, onMinutes, error,
        onBack, onNext, onWeather, onMyRoutine, tablet = true)
}
