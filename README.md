# CDA Scooters — Gestión de Centro de Diagnóstico Automotor

Aplicación de escritorio JavaFX para gestionar clientes, vehículos, citas y tarifas del CDA Scooters (Colombia).

---

## Requisitos

| Herramienta | Versión mínima |
|-------------|----------------|
| Java JDK    | 17+            |
| Maven       | 3.8+           |
| MySQL       | 8.0+           |

---

## 1. Configurar la base de datos

```sql
-- En MySQL Workbench o cualquier cliente MySQL:
source sql/schema.sql
```

Esto crea la BD `cda_scooters` con todas las tablas y tarifas de ejemplo.

---

## 2. Configurar la conexión

Edita el archivo `src/main/resources/db.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/cda_scooters?useSSL=false&serverTimezone=America/Bogota&allowPublicKeyRetrieval=true
db.user=root
db.password=TU_CONTRASEÑA
```

---

## 3. Compilar y ejecutar

```bash
# Compilar
mvn clean compile

# Ejecutar con JavaFX Maven Plugin
mvn javafx:run
```

---

## 4. Primer uso

1. Al abrir la app, haz clic en **"¿No tienes cuenta? Regístrate"**.
2. El **primer usuario registrado** se convierte automáticamente en **ADMINISTRADOR**.
3. Los usuarios siguientes serán **OPERADOR** (se puede cambiar desde el módulo Usuarios).

---

## Estructura del proyecto

```
src/main/java/com/cda/app/
├── Main.java
├── model/       POJOs: Rol, Usuario, Cliente, Vehiculo, Tarifa, Cita
├── dao/         JDBC: ClienteDAO, VehiculoDAO, CitaDAO, TarifaDAO, UsuarioDAO
├── controller/  FXML controllers: Login, Main, Dashboard, Ingreso, Calendario, Tarifas, Usuarios
├── service/     AuthService, TarifaService
└── util/        DBConnection, SessionManager, Validators

src/main/resources/com/cda/app/view/
├── styles.css
├── login.fxml
├── main.fxml        (sidebar + área de contenido)
├── dashboard.fxml
├── ingreso.fxml     (wizard 3 pasos)
├── calendario.fxml
├── tarifas.fxml
└── usuarios.fxml
```

---

## Módulos

| Módulo      | Admin | Operador | Descripción |
|-------------|-------|----------|-------------|
| Dashboard   | ✅    | ✅       | Métricas del día + gráfico de barras |
| Ingreso     | ✅    | ✅       | Wizard 3 pasos: cliente → vehículo → cita |
| Calendario  | ✅    | ✅       | Lista de citas con filtros y cambio de estado |
| Tarifas     | ✅ CRUD | ✅ solo lectura | Costos por tipo y rango de modelo |
| Usuarios    | ✅    | ❌       | CRUD de usuarios y roles |

---

## Tipos de vehículo

`moto` · `particular` · `publico` · `carga_ligera`

## Estados de cita

`agendada` → `en_proceso` → `completada` / `cancelada`

---

## Colores / Tema

- Fondo oscuro: `#1a1a1a`
- Acento principal (logo Scooters): `#F3A800`
- Acento secundario (danger): `#e63946`

---

## Patrones de Diseño Implementados

### 1. Singleton
**Qué es:** Garantiza que una clase tenga una única instancia en toda la aplicación.

| Clase | Archivo | Descripción |
|-------|---------|-------------|
| `SessionManager` | `util/SessionManager.java` | Una sola sesión de usuario compartida entre todos los controladores |
| `DBConnection` | `util/DBConnection.java` | Una sola conexión a la base de datos MySQL reutilizada en toda la app |
| `DAOFactory` | `dao/DAOFactory.java` | Una sola instancia de la fábrica de DAOs |

---

### 2. Strategy
**Qué es:** Define una familia de algoritmos intercambiables. El cliente usa la interfaz sin saber qué implementación concreta se ejecuta.

| Clase | Archivo | Descripción |
|-------|---------|-------------|
| `NotificacionStrategy` *(interfaz)* | `service/NotificacionStrategy.java` | Contrato común para cualquier canal de notificación |
| `EmailNotificacionStrategy` | `service/EmailNotificacionStrategy.java` | Implementación concreta: envío por correo SMTP |
| `WhatsAppNotificacionStrategy` | `service/WhatsAppNotificacionStrategy.java` | Implementación concreta: envío por WhatsApp (UltraMsg) |

**Dónde se usa:** En `RecordatorioService.procesarTodos()`. Para agregar un nuevo canal (SMS, push, etc.) solo se crea una nueva clase que implemente `NotificacionStrategy`, sin tocar el código existente.

---

### 3. Builder
**Qué es:** Construye objetos complejos paso a paso con código legible, evitando constructores con muchos parámetros.

| Clase | Archivo | Descripción |
|-------|---------|-------------|
| `RecordatorioLog.Builder` | `model/RecordatorioLog.java` | Construye instancias de `RecordatorioLog` con encadenamiento de métodos |

**Ejemplo de uso en** `RecordatorioService.guardarLog()`:
```java
RecordatorioLog log = new RecordatorioLog.Builder()
    .tipo(tipo)
    .vehiculoId(vidId)
    .clienteId(clienteId)
    .mesAnio(mes)
    .emailEnviado(email)
    .whatsappEnviado(wa)
    .enviadoEn(LocalDateTime.now())
    .build();
```

---

### 4. Factory Method
**Qué es:** Centraliza la creación de objetos relacionados, desacoplando el código cliente de las clases concretas.

| Clase | Archivo | Descripción |
|-------|---------|-------------|
| `DAOFactory` | `dao/DAOFactory.java` | Fábrica centralizada para todos los DAOs del sistema |

**Métodos disponibles:**
```java
DAOFactory.getInstance().getVehiculoDAO()
DAOFactory.getInstance().getCitaDAO()
DAOFactory.getInstance().getClienteDAO()
DAOFactory.getInstance().getRecordatorioLogDAO()
DAOFactory.getInstance().getTarifaDAO()
DAOFactory.getInstance().getUsuarioDAO()
```

---

### 5. Facade
**Qué es:** Proporciona una interfaz simplificada a un subsistema complejo.

| Clase | Archivo | Descripción |
|-------|---------|-------------|
| `RecordatorioService` | `service/RecordatorioService.java` | Fachada que coordina DAOs, estrategias de notificación y lógica de deduplicación mensual |

**Cómo funciona:** `RecordatoriosController` solo llama `service.procesarTodos()`. Internamente la fachada consulta la BD, verifica duplicados, construye mensajes HTML/texto, ejecuta las estrategias de envío y guarda los logs — todo transparente para el controlador.

---

### 6. MVC (Model-View-Controller)
**Qué es:** Separa la lógica de negocio, la interfaz de usuario y la coordinación entre ambas.

| Capa | Paquete | Tecnología |
|------|---------|------------|
| **Model** | `com.cda.app.model` | POJOs Java (`Vehiculo`, `Cita`, `Cliente`, etc.) |
| **View** | `resources/com/cda/app/view/*.fxml` | FXML + CSS |
| **Controller** | `com.cda.app.controller` | JavaFX Controllers |
| **DAO** | `com.cda.app.dao` | Acceso a datos MySQL |

---

### 7. DAO (Data Access Object)
**Qué es:** Abstrae todo el acceso a la base de datos detrás de métodos con nombres de negocio.

| Clase | Archivo |
|-------|---------|
| `VehiculoDAO` | `dao/VehiculoDAO.java` |
| `CitaDAO` | `dao/CitaDAO.java` |
| `ClienteDAO` | `dao/ClienteDAO.java` |
| `TarifaDAO` | `dao/TarifaDAO.java` |
| `UsuarioDAO` | `dao/UsuarioDAO.java` |
| `RecordatorioLogDAO` | `dao/RecordatorioLogDAO.java` |
