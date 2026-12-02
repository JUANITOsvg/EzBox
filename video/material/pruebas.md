# Pruebas ejecutadas el 1/12/2026 (material para la escena de validación)

| Conjunto | Pasan | Omitidas | Fallas |
|---|---|---|---|
| App · unitarias y mediciones (dominio, contrato API, antirrebote, rendimiento) | 21 | 0 | 0 |
| App ↔ servidor real · `e2e.CircuitoCompletoTest` | 7 | 1 (P13: requiere `EZBOX_JWT_VIGENCIA=30s`) | 0 |
| App ↔ proxy que corta la red ↔ servidor · `e2e.SinConexionTest` | 5 | 0 | 0 |
| Servidor · integración con Testcontainers (Autenticación, Acceso API, Consistencia, Concurrencia) | 26 | 0 | 0 |
| **Total** | **59** | 1 | **0** |
