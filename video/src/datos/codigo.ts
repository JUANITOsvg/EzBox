// Fragmentos copiados del repositorio (app/EzBox). Solo se partieron líneas largas y se marcan con «…» las partes omitidas.

export const VIEWMODEL = `class CantidadViewModel(…) : ViewModel() {

    private val form = MutableStateFlow(Formulario())

    val ui: StateFlow<CantidadUiState> = combine(
        consultarStock.observarArticulo(articuloId),
        form,
        connectivity.isOnline,
    ) { articulo, f, online ->
        CantidadUiState(tipo, false, articulo, f.cantidad,
            f.guardando, f.error, online)
    }.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5_000), CantidadUiState(tipo))`;

export const CASO_DE_USO = `/**
 * RF02 / RF04. Regla del egreso: se bloquea un egreso mayor al stock que
 * conoce el dispositivo (último confirmado + pendientes). Se guarda SIEMPRE
 * primero en Room como PENDIENTE.
 */
class RegistrarMovimiento(…) {
    …
        if (tipo == TipoMovimiento.EGRESO && cantidad > stock.stockMostrado) {
            return@withLock ResultadoRegistro.StockInsuficiente(
                disponible = stock.stockMostrado,
                ultimaSincronizacion = sync.ultimaSincronizacion(),
            )
        }
        val movimiento = Movimiento(
            id = generarId(),
            …
            estado = EstadoSync.PENDIENTE,
        )
        movimientos.guardar(movimiento)`;

export const ENTIDAD = `@Entity(
    tableName = "movimientos",
    indices = [Index("articuloId"), Index("estado"), Index("usuarioId"),
               Index("fechaDispositivo")],
)
data class MovimientoEntity(
    @PrimaryKey val id: String,
    val articuloId: Long,
    val usuarioId: Long,
    val usuarioNombre: String,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val dispositivoId: String,
    val fechaDispositivo: Long,
    val fechaServidor: Long?,
    val estado: EstadoSync,
    val motivoRechazo: String?,
    val requiereRevision: Boolean,
)`;

export const SINCRONIZACION = `private val conRed = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()

/** Se llama después de cada registro y al iniciar sesión.
 *  Se ejecuta apenas haya red. */
fun sincronizarAhora() {
    val trabajo = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(conRed)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10,
            TimeUnit.SECONDS)
        .build()
    workManager.enqueueUniqueWork(TRABAJO_INMEDIATO,
        ExistingWorkPolicy.APPEND_OR_REPLACE, trabajo)
}`;

export const IDEMPOTENCIA = `// Camino rápido para reenvíos: no bloquea la fila del artículo.
repo.revisionDe(id)?.let {
    return ResultadoDto(id, Estado.DUPLICADO, requiereRevision = it)
}
…
/** false si el UUID ya existe (otro envío concurrente lo registró primero). */
fun insertar(…): Boolean = jdbc.update(
    """INSERT INTO movimiento (id, articulo_id, usuario_id, tipo, cantidad, …)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT (id) DO NOTHING""",
    …
) == 1`;

export const ATOMICO = `/**
 * Operación atómica: suma o resta en la propia sentencia, sin leer el valor
 * en la aplicación. Bloquea la fila del artículo hasta el fin de la transacción,
 * por lo que dos lotes simultáneos sobre el mismo artículo se serializan
 * y ninguno sobrescribe al otro.
 */
fun aplicarAlStock(articuloId: Long, delta: Int): Int? = jdbc.queryForList(
    "UPDATE articulo SET stock_actual = stock_actual + ?,
       actualizado_en = clock_timestamp()
     WHERE id = ? RETURNING stock_actual",
    Int::class.java, delta, articuloId,
).firstOrNull()
…
val requiereRevision = tipo == "EGRESO" && nuevoStock < 0`;

export const TOKEN = `/** El usuario se toma del token (claim sub), nunca del contenido
 *  de la solicitud. */
@PostMapping("/movimientos")
fun recibirLote(@AuthenticationPrincipal jwt: Jwt,
                @Valid @RequestBody lote: LoteRequest): LoteResponse =
    service.procesarLote(jwt.subject.toLong(), lote)

…
/**
 * Seguridad: todas las rutas salvo POST /auth/login exigen un JWT válido (HS256).
 * Si falta, está vencido o fue alterado, Spring Security responde 401
 * sin ejecutar la acción.
 */
…
.exceptionHandling {
    it.authenticationEntryPoint(BearerTokenAuthenticationEntryPoint())
}`;
