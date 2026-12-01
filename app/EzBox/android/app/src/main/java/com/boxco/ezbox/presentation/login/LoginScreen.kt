package com.boxco.ezbox.presentation.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boxco.ezbox.presentation.EzBoxViewModelFactory
import com.boxco.ezbox.presentation.components.BotonPrimario
import com.boxco.ezbox.presentation.components.CampoEz
import com.boxco.ezbox.presentation.theme.EzColor

/** Vista "Acceso". Inicio de sesión contra el servidor; solo perfil operario. */
@Composable
fun LoginScreen(vm: LoginViewModel = viewModel(factory = EzBoxViewModelFactory.Factory)) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var verPassword by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(120.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = EzColor.Ciruela)) { append("EzBox") }
                    withStyle(SpanStyle(color = EzColor.Verde)) { append(".") }
                },
                fontSize = 46.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.5).sp,
            )
            Text("Inventario simple", color = EzColor.TextoSuave, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(36.dp))
            Text(
                "Inventario y logística, siempre en movimiento.",
                color = EzColor.TextoSuave,
                textAlign = TextAlign.Center,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 40.dp),
            )
        }

        Spacer(Modifier.height(96.dp))
        Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall)
        Text("Ingresá tus credenciales", color = EzColor.TextoSuave)

        Spacer(Modifier.height(24.dp))
        Text("Correo electrónico", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        CampoEz(
            valor = ui.email,
            onCambio = vm::onEmail,
            placeholder = "nombre@empresa.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )

        Spacer(Modifier.height(18.dp))
        Text("Contraseña", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        CampoEz(
            valor = ui.password,
            onCambio = vm::onPassword,
            placeholder = "••••••",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            visualTransformation = if (verPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                IconButton(onClick = { verPassword = !verPassword }) {
                    Icon(
                        if (verPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (verPassword) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = EzColor.TextoSuave,
                    )
                }
            },
        )

        ui.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = EzColor.Rojo, fontSize = 14.sp)
        }

        Spacer(Modifier.height(24.dp))
        BotonPrimario(
            texto = "Ingresar como operario",
            onClick = vm::ingresar,
            habilitado = ui.email.isNotBlank() && ui.password.isNotBlank(),
            cargando = ui.cargando,
        )
        Spacer(Modifier.height(32.dp))
    }
}
