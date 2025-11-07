package com.parqueadero.util;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.awt.image.BufferedImage;

public class PlateOCR {
    
    private static Tesseract tesseract;
    
    static {
        try {
            tesseract = new Tesseract();
            // Configurar el idioma (inglés para mejor reconocimiento de números)
            tesseract.setLanguage("eng");
            // Configurar modo de página para mejorar reconocimiento de placas
            tesseract.setPageSegMode(7); // PSM_SINGLE_LINE
            // Permitir letras, números y guiones
            tesseract.setTessVariable("tessedit_char_whitelist", "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-");
            // Mejorar reconocimiento de números
            tesseract.setTessVariable("classify_bln_numeric_mode", "1");
            // Configurar para mejor precisión en números
            tesseract.setTessVariable("tessedit_create_boxfile", "0");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Reconoce el texto de una placa desde una imagen
     */
    public static String recognizePlate(BufferedImage image) {
        if (image == null || tesseract == null) {
            return null;
        }
        
        try {
            // Preprocesar la imagen para mejorar el reconocimiento
            BufferedImage processedImage = preprocessImage(image);
            
            String result = tesseract.doOCR(processedImage);
            
            // Limpiar y formatear el resultado
            if (result != null) {
                result = result.trim();
                // Eliminar espacios y caracteres especiales no deseados
                result = result.replaceAll("\\s+", "");
                result = result.toUpperCase();
                
                // Extraer todas las letras y números del resultado
                StringBuilder letras = new StringBuilder();
                StringBuilder numeros = new StringBuilder();
                
                for (char c : result.toCharArray()) {
                    if (Character.isLetter(c)) {
                        letras.append(c);
                    } else if (Character.isDigit(c)) {
                        numeros.append(c);
                    }
                }
                
                // Formatear como placa colombiana (ABC-123)
                // Si tenemos al menos 3 letras y 3 números, formatear
                if (letras.length() >= 3 && numeros.length() >= 3) {
                    return letras.substring(0, 3) + "-" + numeros.substring(0, 3);
                }
                // Si tenemos letras y números pero no en el formato esperado, intentar combinarlos
                else if (letras.length() > 0 && numeros.length() > 0) {
                    // Tomar las primeras 3 letras y primeros 3 números disponibles
                    String letrasStr = letras.length() >= 3 ? letras.substring(0, 3) : letras.toString();
                    String numerosStr = numeros.length() >= 3 ? numeros.substring(0, 3) : numeros.toString();
                    
                    // Rellenar con caracteres si faltan
                    while (letrasStr.length() < 3 && letras.length() > letrasStr.length()) {
                        letrasStr += letras.charAt(letrasStr.length());
                    }
                    while (numerosStr.length() < 3 && numeros.length() > numerosStr.length()) {
                        numerosStr += numeros.charAt(numerosStr.length());
                    }
                    
                    if (letrasStr.length() >= 1 && numerosStr.length() >= 1) {
                        return letrasStr.substring(0, Math.min(3, letrasStr.length())) + 
                               "-" + numerosStr.substring(0, Math.min(3, numerosStr.length()));
                    }
                }
                // Si solo tenemos números, devolverlos
                else if (numeros.length() > 0) {
                    return numeros.toString();
                }
                // Si solo tenemos letras, devolverlas
                else if (letras.length() > 0) {
                    return letras.toString();
                }
            }
            
            return result;
        } catch (TesseractException e) {
            e.printStackTrace();
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Preprocesa la imagen para mejorar el reconocimiento OCR
     */
    private static BufferedImage preprocessImage(BufferedImage image) {
        // Convertir a escala de grises
        BufferedImage gray = new BufferedImage(
            image.getWidth(),
            image.getHeight(),
            BufferedImage.TYPE_BYTE_GRAY
        );
        
        java.awt.Graphics2D g = gray.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        
        // Aplicar mejora de contraste y binarización para mejorar reconocimiento de dígitos
        BufferedImage enhanced = new BufferedImage(
            gray.getWidth(),
            gray.getHeight(),
            BufferedImage.TYPE_BYTE_BINARY
        );
        
        // Aplicar umbral adaptativo para mejorar el reconocimiento de números
        int threshold = 128;
        for (int y = 0; y < gray.getHeight(); y++) {
            for (int x = 0; x < gray.getWidth(); x++) {
                int rgb = gray.getRGB(x, y);
                int grayValue = (int)(((rgb >> 16) & 0xFF) * 0.299 + 
                                     ((rgb >> 8) & 0xFF) * 0.587 + 
                                     (rgb & 0xFF) * 0.114);
                int newRgb = (grayValue < threshold) ? 0x000000 : 0xFFFFFF;
                enhanced.setRGB(x, y, newRgb);
            }
        }
        
        return enhanced;
    }
    
    /**
     * Verifica si Tesseract está disponible
     */
    public static boolean isAvailable() {
        return tesseract != null;
    }
}


