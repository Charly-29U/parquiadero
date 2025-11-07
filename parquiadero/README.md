# Sistema de Parqueadero - Aplicación JavaFX

Aplicación de gestión de parqueadero desarrollada en JavaFX que permite registrar la entrada y salida de vehículos, generar tickets con código QR, calcular el costo según el tiempo de estacionamiento y gestionar la capacidad del parqueadero.

## Características

- ✅ **Registro de Entrada**: Escaneo simulado de placa con cámara frontal, registro de nombre del propietario
- ✅ **Generación de Tickets**: Código QR único para cada vehículo
- ✅ **Cálculo de Tarifas**: Cálculo automático según las horas estacionadas (precio por hora: $3,000)
- ✅ **Registro de Salida**: Escaneo de código QR para buscar información del vehículo
- ✅ **Información Detallada**: Muestra lugar, placa, nombre, monto a pagar
- ✅ **Impresión de Tickets**: Funcionalidad para imprimir tickets de entrada y salida
- ✅ **Control de Capacidad**: Máximo de 60 vehículos con aviso cuando está completo
- ✅ **Gestión de Lugares**: Asignación automática de lugares disponibles

## Requisitos

- Java JDK 17 o superior
- Maven 3.6 o superior
- Sistema operativo: Windows, Linux o macOS

## Instalación y Ejecución

### 1. Compilar el proyecto

```bash
mvn clean compile
```

### 2. Ejecutar la aplicación

```bash
mvn javafx:run
```

O compilar y ejecutar manualmente:

```bash
mvn clean package
java --module-path <ruta-javafx-lib> --add-modules javafx.controls,javafx.fxml -cp target/parqueadero-app-1.0-SNAPSHOT.jar com.parqueadero.App
```

## Estructura del Proyecto

```
parquiadero/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── parqueadero/
│   │   │           ├── App.java                    # Clase principal
│   │   │           ├── controller/                 # Controladores JavaFX
│   │   │           │   ├── MainController.java
│   │   │           │   ├── EntradaController.java
│   │   │           │   └── SalidaController.java
│   │   │           ├── model/                      # Modelos de datos
│   │   │           │   ├── Vehiculo.java
│   │   │           │   └── Ticket.java
│   │   │           ├── service/                    # Lógica de negocio
│   │   │           │   └── ParqueaderoService.java
│   │   │           └── util/                       # Utilidades
│   │   │               └── QRCodeGenerator.java
│   │   └── resources/
│   │       └── com/
│   │           └── parqueadero/
│   │               └── view/                        # Vistas FXML
│   │                   ├── main.fxml
│   │                   ├── entrada.fxml
│   │                   └── salida.fxml
├── pom.xml                                          # Configuración Maven
└── README.md
```

## Uso de la Aplicación

### Pantalla Principal

Al iniciar la aplicación, verás dos opciones:
- **Registro de Entrada**: Para registrar vehículos que ingresan al parqueadero
- **Registro de Salida**: Para registrar vehículos que salen del parqueadero

### Registro de Entrada

1. Haz clic en "Escanear Placa" para simular el escaneo (en producción usaría la cámara frontal)
2. Ingresa el nombre del propietario
3. Haz clic en "Registrar Entrada"
4. Se generará un ticket con código QR que muestra:
   - Código del ticket
   - Placa del vehículo
   - Nombre del propietario
   - Lugar asignado
   - Fecha y hora de entrada
5. Puedes imprimir el ticket haciendo clic en "Imprimir Ticket"

### Registro de Salida

1. Ingresa el código del ticket (o usa "Escanear QR" para simular el escaneo)
2. Haz clic en "Buscar"
3. Se mostrará la información del vehículo:
   - Placa
   - Nombre del propietario
   - Lugar donde está estacionado
   - Horas estacionadas
   - Monto a pagar
4. Haz clic en "Registrar Salida y Pagar" para completar la salida
5. Puedes imprimir el ticket de salida antes de registrar

## Configuración

### Precio por Hora

El precio por hora se puede modificar en `ParqueaderoService.java`:

```java
private static final double PRECIO_POR_HORA = 3000.0; // Modificar aquí
```

### Capacidad Máxima

La capacidad máxima del parqueadero se puede modificar en `ParqueaderoService.java`:

```java
private static final int MAX_CAPACIDAD = 60; // Modificar aquí
```

## Notas sobre la Simulación

- **Escaneo de Placa**: Actualmente genera placas aleatorias simuladas. En producción, se integraría con la cámara frontal del dispositivo.
- **Escaneo de QR**: Actualmente requiere ingresar el código manualmente. En producción, se usaría la cámara frontal para escanear el código QR del ticket.

## Tecnologías Utilizadas

- **JavaFX 21**: Framework para la interfaz gráfica
- **ZXing**: Biblioteca para generación de códigos QR
- **Maven**: Gestión de dependencias y construcción del proyecto
- **Jackson**: Para serialización JSON (preparado para futuras funcionalidades)

## Licencia

Este proyecto es de código abierto y está disponible para uso educativo y comercial.

## Autor

Sistema desarrollado para gestión de parqueaderos.






