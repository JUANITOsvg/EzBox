package com.boxco.ezbox.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavBackStackEntry

/** Ease-out fuerte: arranca rápido, la respuesta se ve enseguida. */
val EaseOutFuerte = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Curva de hoja tipo iOS para vistas que suben desde abajo. */
val EaseHoja = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

private typealias Escena = AnimatedContentTransitionScope<NavBackStackEntry>

private fun Escena.entrePestanias() =
    pestanias.any { it.activa(initialState.destination) } && pestanias.any { it.activa(targetState.destination) }

/*
 * La vista nueva entra encima y la anterior queda quieta debajo (no se funden las dos).
 * Al volver, la de arriba sale y la de abajo ya está ahí. Salir es más rápido que entrar.
 * Entre pestañas no hay animación: se cambia decenas de veces por día.
 */
internal val entrar: Escena.() -> EnterTransition = {
    if (entrePestanias()) EnterTransition.None
    else fadeIn(tween(220, easing = EaseOutFuerte)) + slideInHorizontally(tween(260, easing = EaseOutFuerte)) { it / 12 }
}

internal val quedarDebajo: Escena.() -> ExitTransition = {
    if (entrePestanias()) ExitTransition.None else ExitTransition.KeepUntilTransitionsFinished
}

internal val reaparecer: Escena.() -> EnterTransition = { EnterTransition.None }

internal val salir: Escena.() -> ExitTransition = {
    fadeOut(tween(160, easing = EaseOutFuerte)) + slideOutHorizontally(tween(200, easing = EaseOutFuerte)) { it / 16 }
}

/** Escáner: sube como una hoja sobre la vista de origen y baja al cerrarlo. */
internal val entrarEscaner: Escena.() -> EnterTransition = {
    fadeIn(tween(200, easing = EaseOutFuerte)) + slideInVertically(tween(320, easing = EaseHoja)) { it / 10 }
}

internal val salirEscaner: Escena.() -> ExitTransition = {
    fadeOut(tween(160, easing = EaseOutFuerte)) + slideOutVertically(tween(200, easing = EaseOutFuerte)) { it / 14 }
}
