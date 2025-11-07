package com.parqueadero.controller;

import com.parqueadero.model.Ticket;
import com.parqueadero.model.Vehiculo;
import com.parqueadero.service.ParqueaderoService;
import com.parqueadero.util.CameraDialog;
import com.parqueadero.util.QRCodeGenerator;
import com.parqueadero.util.EmailService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.control.Separator;
import javafx.stage.Stage;
import javafx.stage.FileChooser;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import javafx.application.Platform;
import java.io.File;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import javafx.scene.image.Image;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public class EntradaController implements Initializable {
    
    @FXML
    private TextField txtPlaca;
    
    @FXML
    private TextField txtNombre;
    
    @FXML
    private TextField txtCorreo;
    
    @FXML
    private Button btnEscanearPlaca;
    
    @FXML
    private Button btnRegistrarEntrada;
    
    @FXML
    private Label lblCapacidad;
    
    @FXML
    private Label lblEstado;
    
    @FXML
    private VBox vboxQR;
    
    private ParqueaderoService parqueaderoService;
    private Ticket ticketActual;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        parqueaderoService = ParqueaderoService.getInstancia();
        actualizarCapacidad();
        btnEscanearPlaca.setOnAction(e -> escanearPlaca());
        btnRegistrarEntrada.setOnAction(e -> registrarEntrada());
        
        // Registrar listener para notificaciones de salida
        parqueaderoService.agregarSalidaListener(codigoTicket -> {
            Platform.runLater(() -> {
                // Si hay un ticket mostrado y corresponde al vehículo que salió, limpiarlo
                if (ticketActual != null && ticketActual.getCodigoTicket().equals(codigoTicket)) {
                    limpiarTicket();
                }
                actualizarCapacidad();
            });
        });
    }
    
    private void escanearPlaca() {
        // Abrir diálogo de cámara para escanear la placa
        CameraDialog cameraDialog = new CameraDialog("PLACA", (placa) -> {
            if (placa != null && !placa.isEmpty()) {
                // Limpiar y formatear la placa para asegurar que los dígitos se escriban
                String placaFormateada = placa.trim().toUpperCase();
                // Asegurar que se escriban los dígitos correctamente
                placaFormateada = placaFormateada.replaceAll("[^A-Z0-9\\-]", "");
                
                // Escribir la placa en el campo txtPlaca
                txtPlaca.setText(placaFormateada);
                // Dar foco al campo y seleccionar el texto para que sea visible
                txtPlaca.requestFocus();
                txtPlaca.selectAll();
                mostrarInfo("Placa escaneada: " + placaFormateada);
            }
        });
        
        cameraDialog.show();
    }
    
    private void registrarEntrada() {
        String placa = txtPlaca.getText().trim().toUpperCase();
        String nombre = txtNombre.getText().trim();
        String correo = txtCorreo != null ? txtCorreo.getText().trim() : "";
        
        if (placa.isEmpty() || nombre.isEmpty()) {
            mostrarError("Por favor complete todos los campos");
            return;
        }

        // Validar correo (opcional pero recomendado). Si viene, validar formato simple
        if (!correo.isEmpty() && !correo.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            mostrarError("Ingrese un correo válido");
            return;
        }
        
        if (parqueaderoService.estaLleno()) {
            mostrarError("El parqueadero está completo. No hay lugares disponibles.");
            return;
        }
        
        if (parqueaderoService.buscarPorPlaca(placa) != null) {
            mostrarError("Ya existe un vehículo con esta placa en el parqueadero");
            return;
        }
        
        boolean exito = parqueaderoService.registrarEntrada(placa, nombre);
        
        if (exito) {
            Vehiculo vehiculo = parqueaderoService.buscarPorPlaca(placa);
            ticketActual = parqueaderoService.generarTicket(vehiculo.getCodigoTicket());
            
            mostrarTicket();
            
            // Enviar correo si se proporcionó
            if (!correo.isEmpty()) {
                try {
                    // Generar imagen temporal del QR para adjuntar
                    ImageView qrView = QRCodeGenerator.generarQRCode(ticketActual.toJson(), 200, 200);
                    File tempQr = null;
                    if (qrView != null && qrView.getImage() != null) {
                        java.awt.image.BufferedImage bi = javafx.embed.swing.SwingFXUtils.fromFXImage(qrView.getImage(), null);
                        tempQr = File.createTempFile("ticket_qr_", ".png");
                        javax.imageio.ImageIO.write(bi, "png", tempQr);
                    }
                    boolean enviado = EmailService.sendTicketEmail(correo, ticketActual, tempQr);
                    if (tempQr != null) tempQr.delete();
                    if (enviado) {
                        mostrarInfo("Ticket enviado al correo: " + correo);
                    } else {
                        mostrarError("No se pudo enviar el correo. Verifique configuración SMTP.");
                    }
                } catch (Exception ex) {
                    mostrarError("Error enviando correo: " + ex.getMessage());
                }
            }
            actualizarCapacidad();
            
            txtPlaca.clear();
            txtNombre.clear();
            if (txtCorreo != null) txtCorreo.clear();
        } else {
            mostrarError("No se pudo registrar la entrada");
        }
    }
    
    private HBox botonesBoxRef; // Referencia para poder eliminar los botones después
    
    private void mostrarTicket() {
        if (ticketActual == null) {
            System.err.println("ERROR: ticketActual es null");
            return;
        }
        
        if (vboxQR == null) {
            System.err.println("ERROR: vboxQR es null");
            return;
        }
        
        System.out.println("DEBUG: Mostrando ticket, código: " + ticketActual.getCodigoTicket());
        vboxQR.getChildren().clear();
        
        // Generar QR con los datos del ticket
        String datosQR = ticketActual.toJson();
        ImageView qrCode = QRCodeGenerator.generarQRCode(datosQR, 200, 200);
        
            Label lblTitulo = new Label("TICKET DE ENTRADA");
            lblTitulo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
            
        // Destacar el código del ticket
        Label lblCodigoTitulo = new Label("CÓDIGO DE TICKET:");
        lblCodigoTitulo.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        
        Label lblCodigo = new Label(ticketActual.getCodigoTicket());
        lblCodigo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0066cc;");
        
            Label lblPlaca = new Label("Placa: " + ticketActual.getPlaca());
            Label lblNombre = new Label("Propietario: " + ticketActual.getNombrePropietario());
            Label lblLugar = new Label("Lugar: " + ticketActual.getLugar());
            Label lblFecha = new Label("Fecha: " + ticketActual.getFechaEntrada()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            
        // Separador antes de los botones para hacerlos más visibles
        Separator separador = new Separator();
        separador.setPadding(new Insets(10, 0, 10, 0));
        
        // Botones de impresión y descarga - SIEMPRE VISIBLES
        botonesBoxRef = new HBox(15);
        botonesBoxRef.setAlignment(Pos.CENTER);
        botonesBoxRef.setPadding(new Insets(15, 0, 15, 0));
        botonesBoxRef.setStyle("-fx-background-color: transparent;");
        botonesBoxRef.setVisible(true);
        botonesBoxRef.setManaged(true);
        
            Button btnImprimir = new Button("Imprimir Ticket");
        btnImprimir.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-pref-width: 200px; -fx-pref-height: 45px; " +
                             "-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-background-radius: 5px; " +
                             "-fx-border-color: #45a049; -fx-border-width: 2px; -fx-border-radius: 5px;");
            btnImprimir.setOnAction(e -> imprimirTicket());
        btnImprimir.setVisible(true);
        btnImprimir.setManaged(true);
        
        Button btnDescargarPDF = new Button("Descargar PDF");
        btnDescargarPDF.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-pref-width: 200px; -fx-pref-height: 45px; " +
                                 "-fx-background-color: #2196F3; -fx-text-fill: white; -fx-background-radius: 5px; " +
                                 "-fx-border-color: #1976D2; -fx-border-width: 2px; -fx-border-radius: 5px;");
        btnDescargarPDF.setOnAction(e -> descargarPDF());
        btnDescargarPDF.setVisible(true);
        btnDescargarPDF.setManaged(true);
        
        botonesBoxRef.getChildren().addAll(btnImprimir, btnDescargarPDF);
        
        // Limpiar y agregar todos los elementos directamente al VBox
        vboxQR.getChildren().clear();
        
        // Agregar elementos uno por uno para asegurar que se agreguen
        vboxQR.getChildren().add(lblTitulo);
        if (qrCode != null) {
            vboxQR.getChildren().add(qrCode);
        }
        vboxQR.getChildren().add(lblCodigoTitulo);
        vboxQR.getChildren().add(lblCodigo);
        vboxQR.getChildren().add(lblPlaca);
        vboxQR.getChildren().add(lblNombre);
        vboxQR.getChildren().add(lblLugar);
        vboxQR.getChildren().add(lblFecha);
        // Separador antes de los botones
        vboxQR.getChildren().add(separador);
        // IMPORTANTE: Los botones SIEMPRE se agregan al final
        vboxQR.getChildren().add(botonesBoxRef);
        
        // Asegurar que el VBox sea visible y tenga el tamaño correcto
        vboxQR.setVisible(true);
        vboxQR.setManaged(true);
        vboxQR.setSpacing(10);
        
        // Verificar que los botones se agregaron
        System.out.println("DEBUG: Elementos en vboxQR: " + vboxQR.getChildren().size());
        System.out.println("DEBUG: Botones agregados: " + botonesBoxRef.getChildren().size());
        System.out.println("DEBUG: vboxQR visible: " + vboxQR.isVisible());
        System.out.println("DEBUG: vboxQR managed: " + vboxQR.isManaged());
        
        // Forzar actualización del layout
        Platform.runLater(() -> {
            vboxQR.requestLayout();
            vboxQR.getParent().requestLayout();
        });
            
            mostrarInfo("Entrada registrada exitosamente. Lugar: " + ticketActual.getLugar());
    }
    
    /**
     * Elimina los botones después de usar la opción de imprimir o descargar
     */
    private void eliminarBotones() {
        if (botonesBoxRef != null && vboxQR.getChildren().contains(botonesBoxRef)) {
            vboxQR.getChildren().remove(botonesBoxRef);
            botonesBoxRef = null;
        }
    }
    
    private void imprimirTicket() {
        if (ticketActual == null) {
            return;
        }
        
        try {
            PrinterJob printerJob = PrinterJob.createPrinterJob();
            if (printerJob != null) {
                // Crear contenido del ticket para imprimir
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
                        eliminarBotones();
                    } else {
                        mostrarError("Error al imprimir el ticket");
                    }
                }
                printStage.close();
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
        contenido.append("CÓDIGO DE TICKET: ").append(ticketActual.getCodigoTicket()).append("\n");
        contenido.append("================================\n\n");
        contenido.append("Placa: ").append(ticketActual.getPlaca()).append("\n");
        contenido.append("Propietario: ").append(ticketActual.getNombrePropietario()).append("\n");
        contenido.append("Lugar: ").append(ticketActual.getLugar()).append("\n");
        contenido.append("Fecha Entrada: ").append(
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n\n");
        contenido.append("================================\n");
        contenido.append("IMPORTANTE: Guarde este código\n");
        contenido.append("Escaneé el código QR al salir\n");
        contenido.append("================================\n");
        return contenido.toString();
    }
    
    /**
     * Descarga el ticket como PDF
     */
    private void descargarPDF() {
        if (ticketActual == null) {
            return;
        }
        
        try {
            // Mostrar diálogo para guardar el archivo
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar Ticket como PDF");
            fileChooser.setInitialFileName("Ticket_" + ticketActual.getCodigoTicket() + ".pdf");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf")
            );
            
            File file = fileChooser.showSaveDialog(null);
            if (file == null) {
                return; // Usuario canceló
            }
            
            // Crear el PDF
            generarPDF(file);
            
            mostrarInfo("Ticket descargado exitosamente en: " + file.getAbsolutePath());
            eliminarBotones();
        } catch (Exception e) {
            mostrarError("Error al descargar el PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Genera el PDF del ticket
     */
    private void generarPDF(File file) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            
            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                // Configurar fuentes
                PDType1Font fontTitulo = PDType1Font.HELVETICA_BOLD;
                PDType1Font fontNormal = PDType1Font.HELVETICA;
                PDType1Font fontCodigo = PDType1Font.HELVETICA_BOLD;
                
                float pageWidth = page.getMediaBox().getWidth();
                float startY = page.getMediaBox().getHeight() - 50;
                float currentY = startY;
                float margin = 50;
                float lineHeight = 20;
                
                // Título
                String titulo = "PARQUEADERO TICKET";
                contentStream.beginText();
                contentStream.setFont(fontTitulo, 20);
                // Calcular ancho aproximado del texto (aproximadamente 0.6 del tamaño de fuente por carácter)
                float titleWidth = titulo.length() * 20 * 0.6f;
                contentStream.newLineAtOffset((pageWidth - titleWidth) / 2, currentY);
                contentStream.showText(titulo);
                contentStream.endText();
                currentY -= 40;
                
                // Línea separadora
                contentStream.moveTo(margin, currentY);
                contentStream.lineTo(pageWidth - margin, currentY);
                contentStream.stroke();
                currentY -= 30;
                
                // Código del ticket (destacado)
                contentStream.beginText();
                contentStream.setFont(fontNormal, 14);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("CÓDIGO DE TICKET:");
                contentStream.endText();
                currentY -= 25;
                
                contentStream.beginText();
                contentStream.setFont(fontCodigo, 18);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText(ticketActual.getCodigoTicket());
                contentStream.endText();
                currentY -= 40;
                
                // Línea separadora
                contentStream.moveTo(margin, currentY);
                contentStream.lineTo(pageWidth - margin, currentY);
                contentStream.stroke();
                currentY -= 30;
                
                // Información del vehículo
                contentStream.beginText();
                contentStream.setFont(fontNormal, 12);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("Placa: " + ticketActual.getPlaca());
                contentStream.endText();
                currentY -= lineHeight;
                
                contentStream.beginText();
                contentStream.setFont(fontNormal, 12);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("Propietario: " + ticketActual.getNombrePropietario());
                contentStream.endText();
                currentY -= lineHeight;
                
                contentStream.beginText();
                contentStream.setFont(fontNormal, 12);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("Lugar: " + ticketActual.getLugar());
                contentStream.endText();
                currentY -= lineHeight;
                
                contentStream.beginText();
                contentStream.setFont(fontNormal, 12);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("Fecha Entrada: " + 
                    ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
                contentStream.endText();
                currentY -= 40;
                
                // Línea separadora
                contentStream.moveTo(margin, currentY);
                contentStream.lineTo(pageWidth - margin, currentY);
                contentStream.stroke();
                currentY -= 30;
                
                // Mensaje importante
                contentStream.beginText();
                contentStream.setFont(fontNormal, 11);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("IMPORTANTE: Guarde este código");
                contentStream.endText();
                currentY -= lineHeight;
                
                contentStream.beginText();
                contentStream.setFont(fontNormal, 11);
                contentStream.newLineAtOffset(margin, currentY);
                contentStream.showText("Escanee el código QR al salir");
                contentStream.endText();
                currentY -= 30;
                
                // Línea separadora final
                contentStream.moveTo(margin, currentY);
                contentStream.lineTo(pageWidth - margin, currentY);
                contentStream.stroke();
                
                // Intentar agregar el código QR si está disponible
                try {
                    ImageView qrCodeView = QRCodeGenerator.generarQRCode(ticketActual.toJson(), 150, 150);
                    if (qrCodeView != null) {
                        Image qrImage = qrCodeView.getImage();
                        BufferedImage bufferedImage = SwingFXUtils.fromFXImage(qrImage, null);
                        if (bufferedImage != null) {
                            // Guardar imagen temporalmente
                            File tempImage = File.createTempFile("qr_code", ".png");
                            ImageIO.write(bufferedImage, "png", tempImage);
                            
                            // Agregar imagen al PDF
                            PDImageXObject pdImage = PDImageXObject.createFromFile(tempImage.getAbsolutePath(), document);
                            float imageSize = 100;
                            float imageX = (pageWidth - imageSize) / 2;
                            float imageY = currentY - 120;
                            contentStream.drawImage(pdImage, imageX, imageY, imageSize, imageSize);
                            
                            // Eliminar archivo temporal
                            tempImage.delete();
                        }
                    }
                } catch (Exception e) {
                    // Si no se puede agregar el QR, continuar sin él
                    System.err.println("No se pudo agregar el QR al PDF: " + e.getMessage());
                }
            }
            
            // Guardar el documento
            document.save(file);
        }
    }
    
    private void actualizarCapacidad() {
        int ocupacion = parqueaderoService.getOcupacion();
        int capacidad = parqueaderoService.getCapacidadTotal();
        int disponible = parqueaderoService.getCapacidadDisponible();
        
        lblCapacidad.setText(String.format("Capacidad: %d/%d (Disponibles: %d)", 
                ocupacion, capacidad, disponible));
        
        if (parqueaderoService.estaLleno()) {
            lblEstado.setText("ESTADO: COMPLETO");
            lblEstado.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Parqueadero Completo");
            alert.setHeaderText(null);
            alert.setContentText("¡ATENCIÓN! El parqueadero está completo. No hay lugares disponibles.");
            alert.showAndWait();
        } else {
            lblEstado.setText("ESTADO: DISPONIBLE");
            lblEstado.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
        }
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
     * Limpia el ticket mostrado en la pantalla
     */
    private void limpiarTicket() {
        vboxQR.getChildren().clear();
        ticketActual = null;
    }
}

