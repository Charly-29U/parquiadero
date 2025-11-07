package com.parqueadero.controller;

import com.parqueadero.model.Ticket;
import com.parqueadero.model.Vehiculo;
import com.parqueadero.service.ParqueaderoService;
import com.parqueadero.util.CameraDialog;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import javafx.application.Platform;

public class SalidaController implements Initializable {
    
    @FXML
    private TextField txtCodigoQR;
    
    @FXML
    private Button btnEscanearQR;
    
    @FXML
    private Button btnBuscar;
    
    @FXML
    private Button btnRegistrarSalida;
    
    @FXML
    private VBox vboxInfo;
    
    @FXML
    private Label lblCapacidad;
    
    private ParqueaderoService parqueaderoService;
    private Ticket ticketActual;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        parqueaderoService = ParqueaderoService.getInstancia();
        actualizarCapacidad();
        
        btnEscanearQR.setOnAction(e -> escanearQR());
        btnBuscar.setOnAction(e -> buscarPorCodigo());
        btnRegistrarSalida.setOnAction(e -> registrarSalida());
        
        // Registrar listener para notificaciones de salida
        parqueaderoService.agregarSalidaListener(codigoTicket -> {
            Platform.runLater(() -> {
                // Si hay un ticket mostrado y corresponde al vehículo que salió, limpiarlo
                if (ticketActual != null && ticketActual.getCodigoTicket().equals(codigoTicket)) {
                    limpiarInformacion();
                }
                actualizarCapacidad();
            });
        });
    }
    
    private void escanearQR() {
        // Abrir diálogo de cámara para escanear el código QR
        CameraDialog cameraDialog = new CameraDialog("QR", (codigoQR) -> {
            if (codigoQR != null && !codigoQR.isEmpty()) {
                // Extraer solo el código del ticket del JSON escaneado
                String codigoTicket = extraerCodigoDelQR(codigoQR);
                
                // Solo escribir el código del ticket en el campo
                txtCodigoQR.setText(codigoTicket);
                // Dar foco al campo y seleccionar el texto
                txtCodigoQR.requestFocus();
                txtCodigoQR.selectAll();
            }
        });
        
        cameraDialog.show();
    }
    
    /**
     * Extrae el código del ticket del JSON escaneado del QR
     */
    private String extraerCodigoDelQR(String qrData) {
        if (qrData == null || qrData.isEmpty()) {
            return "";
        }
        
        String codigo = qrData.trim();
        
        // Si es un JSON, intentar extraer el código del ticket
        if (codigo.contains("\"codigoTicket\"")) {
            try {
                // Buscar el campo codigoTicket en el JSON
                // Formato esperado: {"codigoTicket":"ABC123",...}
                String patron = "\"codigoTicket\":\"";
                int inicio = codigo.indexOf(patron);
                if (inicio >= 0) {
                    inicio += patron.length();
                    int fin = codigo.indexOf("\"", inicio);
                    if (fin > inicio) {
                        String codigoExtraido = codigo.substring(inicio, fin);
                        // Validar que el código extraído no esté vacío
                        if (!codigoExtraido.isEmpty()) {
                            return codigoExtraido;
                        }
                    }
                }
            } catch (Exception e) {
                // Si falla el parseo, continuar con otros métodos
                e.printStackTrace();
            }
        }
        
        // Si no es JSON o no se pudo extraer, verificar si es solo el código
        // Los códigos de ticket suelen ser de 8 caracteres (UUID cortado)
        if (codigo.length() <= 15 && !codigo.contains("{") && !codigo.contains("}")) {
            // Probablemente es solo el código
            return codigo;
        }
        
        // Si tiene formato JSON pero no se pudo extraer, intentar método alternativo
        if (codigo.startsWith("{") && codigo.contains("codigoTicket")) {
            // Buscar el valor después de "codigoTicket"
            String[] partes = codigo.split("codigoTicket");
            if (partes.length > 1) {
                String resto = partes[1];
                // Buscar el valor entre comillas
                int inicioComilla = resto.indexOf("\"");
                if (inicioComilla >= 0) {
                    int finComilla = resto.indexOf("\"", inicioComilla + 1);
                    if (finComilla > inicioComilla + 1) {
                        String posibleCodigo = resto.substring(inicioComilla + 1, finComilla);
                        if (posibleCodigo.length() > 0 && posibleCodigo.length() <= 15) {
                            return posibleCodigo;
                        }
                    }
                }
            }
        }
        
        // Si no se puede extraer, devolver vacío para que el usuario lo ingrese manualmente
        return "";
    }
    
    private void buscarPorCodigo() {
        String codigo = txtCodigoQR.getText().trim();
        
        if (codigo.isEmpty()) {
            mostrarError("Por favor ingrese el código del ticket");
            return;
        }
        
        Vehiculo vehiculo = parqueaderoService.buscarPorCodigo(codigo);
        
        if (vehiculo == null) {
            mostrarError("No se encontró un vehículo con ese código");
            vboxInfo.getChildren().clear();
            return;
        }
        
        ticketActual = parqueaderoService.generarTicket(codigo);
        mostrarInformacionVehiculo();
    }
    
    private void mostrarInformacionVehiculo() {
        if (ticketActual == null) {
            return;
        }
        
        vboxInfo.getChildren().clear();
        
        Label lblTitulo = new Label("INFORMACIÓN DEL VEHÍCULO");
        lblTitulo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        
        Label lblPlaca = new Label("Placa: " + ticketActual.getPlaca());
        lblPlaca.setStyle("-fx-font-size: 14px;");
        
        Label lblNombre = new Label("Propietario: " + ticketActual.getNombrePropietario());
        lblNombre.setStyle("-fx-font-size: 14px;");
        
        Label lblLugar = new Label("Lugar: " + ticketActual.getLugar());
        lblLugar.setStyle("-fx-font-size: 14px;");
        
        Label lblHoras = new Label("Horas Estacionado: " + ticketActual.getHorasEstacionado());
        lblHoras.setStyle("-fx-font-size: 14px;");
        
        Label lblMonto = new Label("Monto a Pagar: $" + String.format("%.2f", ticketActual.getMontoPagar()));
        lblMonto.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: red;");
        
        Label lblFechaEntrada = new Label("Fecha Entrada: " + 
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        lblFechaEntrada.setStyle("-fx-font-size: 12px;");
        
        Button btnImprimir = new Button("Imprimir Ticket");
        btnImprimir.setOnAction(e -> imprimirTicket());
        
        vboxInfo.getChildren().addAll(lblTitulo, lblPlaca, lblNombre, lblLugar, 
                lblHoras, lblMonto, lblFechaEntrada, btnImprimir);
    }
    
    private void registrarSalida() {
        if (ticketActual == null) {
            mostrarError("Por favor busque el vehículo primero");
            return;
        }
        
        boolean exito = parqueaderoService.registrarSalida(ticketActual.getCodigoTicket());
        
        if (exito) {
            mostrarInfo(String.format("Salida registrada exitosamente. Total a pagar: $%.2f", 
                    ticketActual.getMontoPagar()));
            
            limpiarInformacion();
            actualizarCapacidad();
        } else {
            mostrarError("No se pudo registrar la salida");
        }
    }
    
    private void imprimirTicket() {
        if (ticketActual == null) {
            return;
        }
        
        try {
            PrinterJob printerJob = PrinterJob.createPrinterJob();
            if (printerJob != null) {
                TextArea ticketContent = new TextArea();
                ticketContent.setText(obtenerContenidoTicket());
                ticketContent.setWrapText(true);
                ticketContent.setEditable(false);
                
                Stage printStage = new Stage();
                Scene scene = new Scene(ticketContent, 400, 600);
                printStage.setScene(scene);
                
                boolean mostrarDialogo = printerJob.showPrintDialog(printStage.getOwner());
                if (mostrarDialogo) {
                    boolean impreso = printerJob.printPage(ticketContent);
                    if (impreso) {
                        printerJob.endJob();
                        mostrarInfo("Ticket impreso exitosamente");
                    } else {
                        mostrarError("Error al imprimir el ticket");
                    }
                }
            } else {
                mostrarError("No se encontró una impresora disponible");
            }
        } catch (Exception e) {
            mostrarError("Error al imprimir: " + e.getMessage());
        }
    }
    
    private String obtenerContenidoTicket() {
        StringBuilder contenido = new StringBuilder();
        contenido.append("================================\n");
        contenido.append("     PARQUEADERO TICKET        \n");
        contenido.append("================================\n\n");
        contenido.append("Código: ").append(ticketActual.getCodigoTicket()).append("\n");
        contenido.append("Placa: ").append(ticketActual.getPlaca()).append("\n");
        contenido.append("Propietario: ").append(ticketActual.getNombrePropietario()).append("\n");
        contenido.append("Lugar: ").append(ticketActual.getLugar()).append("\n");
        contenido.append("Horas Estacionado: ").append(ticketActual.getHorasEstacionado()).append("\n");
        contenido.append("Fecha Entrada: ").append(
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n");
        contenido.append("Fecha Salida: ").append(
                java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n\n");
        contenido.append("TOTAL A PAGAR: $").append(String.format("%.2f", ticketActual.getMontoPagar())).append("\n");
        contenido.append("================================\n");
        return contenido.toString();
    }
    
    private void actualizarCapacidad() {
        int ocupacion = parqueaderoService.getOcupacion();
        int capacidad = parqueaderoService.getCapacidadTotal();
        int disponible = parqueaderoService.getCapacidadDisponible();
        
        lblCapacidad.setText(String.format("Capacidad: %d/%d (Disponibles: %d)", 
                ocupacion, capacidad, disponible));
    }
    
    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
    
    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Información");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
    
    /**
     * Limpia la información del vehículo mostrada en la pantalla
     */
    private void limpiarInformacion() {
        vboxInfo.getChildren().clear();
        txtCodigoQR.clear();
        ticketActual = null;
    }
}

