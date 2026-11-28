# Plan: fotos en Azure Blob Storage

Diseño: `docs/superpowers/specs/2026-11-24-fotos-en-azure-blob-storage-design.md`.
Rama: `feature/fotos-azure-storage` desde `entrega6`.

## Tareas

1. **Depósito local.** `DepositoDeFotos` (interfaz) y `DepositoLocal` con la lógica de archivos
   que hoy está en `FotosService`. `FotosService` valida y le delega. `SubidasConfig` toma el
   directorio de `DepositoLocal` y solo existe en modo local. `FotosServiceTest` sigue en verde
   sin cambiar sus aserciones.
2. **Depósito Azure.** Dependencia `com.azure:azure-storage-blob:12.30.0` en el front.
   `DepositoAzure` con `@ConditionalOnProperty(donatrack.fotos.deposito=azure)`; crea el
   contenedor público si no existe. `DepositoAzureTest` con `BlobContainerClient` simulado.
3. **Configuración.** Propiedades nuevas en `application.properties`; `FOTOS_DEPOSITO=local` por
   defecto, así los tests y el e2e no cambian.
4. **Docker.** Servicio `azurite` en `docker-compose.yml`, variables del front, sin el volumen
   `front-subidas`. `.env.example` y README.
5. **Verificación.** `mvn verify` del front con JDK 21; levantar Azurite + front y probar una
   subida real contra el emulador.
6. **PR** contra `entrega6`, merge con el CI en verde.
