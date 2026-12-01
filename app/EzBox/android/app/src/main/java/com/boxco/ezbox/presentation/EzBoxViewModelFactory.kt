package com.boxco.ezbox.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.boxco.ezbox.EzBoxApp
import com.boxco.ezbox.di.AppContainer
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.presentation.cantidad.CantidadViewModel
import com.boxco.ezbox.presentation.escaner.EscanerViewModel
import com.boxco.ezbox.presentation.escaner.ModoEscaner
import com.boxco.ezbox.presentation.historial.DetalleMovimientoViewModel
import com.boxco.ezbox.presentation.historial.HistorialViewModel
import com.boxco.ezbox.presentation.inicio.InicioViewModel
import com.boxco.ezbox.presentation.inventario.FichaArticuloViewModel
import com.boxco.ezbox.presentation.inventario.InventarioViewModel
import com.boxco.ezbox.presentation.login.LoginViewModel

/** Uso en Compose: `val vm: InicioViewModel = viewModel(factory = EzBoxViewModelFactory.Factory)`. */
object EzBoxViewModelFactory {

    /** ViewModels sin argumentos de navegación. */
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(c().iniciarSesion) }
        initializer {
            val c = c()
            SesionViewModel(c.authRepository, c.movimientoRepository, c.syncRepository, c.connectivity, c.sincronizarMovimientos, c.cerrarSesion)
        }
        initializer { val c = c(); InicioViewModel(c.authRepository, c.consultarHistorial, c.connectivity, c.cerrarSesion, c.clock) }
        initializer { val c = c(); HistorialViewModel(c.consultarHistorial, c.connectivity, c.sincronizarMovimientos) }
        initializer { val c = c(); InventarioViewModel(c.consultarStock, c.syncRepository) }
    }

    fun escaner(modo: ModoEscaner) = viewModelFactory {
        initializer { EscanerViewModel(c().consultarStock, modo) }
    }

    fun cantidad(articuloId: Long, tipo: TipoMovimiento) = viewModelFactory {
        initializer { val c = c(); CantidadViewModel(articuloId, tipo, c.consultarStock, c.registrarMovimiento, c.connectivity) }
    }

    fun ficha(articuloId: Long) = viewModelFactory {
        initializer {
            val c = c()
            FichaArticuloViewModel(articuloId, c.consultarStock, c.consultarHistorial, c.syncRepository, c.connectivity)
        }
    }

    fun detalle(movimientoId: String) = viewModelFactory {
        initializer { DetalleMovimientoViewModel(c().consultarHistorial, movimientoId) }
    }

    private fun CreationExtras.c(): AppContainer =
        (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EzBoxApp).container
}
