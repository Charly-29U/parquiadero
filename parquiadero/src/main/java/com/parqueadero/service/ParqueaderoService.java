package com.parqueadero.service;

import com.parqueadero.model.Ticket;
import com.parqueadero.model.Vehiculo;
import java.util.*;
import java.util.function.Consumer;

public class ParqueaderoService {
    private static final int MAX_CAPACIDAD = 60;
    private static final double PRECIO_POR_HORA = 3000.0; // Precio por hora en pesos
    
    private static ParqueaderoService instancia;
    
    private Map<String, Vehiculo> vehiculosPorPlaca;
    private Map<String, Vehiculo> vehiculosPorCodigo;
    private boolean[] lugares;
    private List<Consumer<String>> salidaListeners; // Listeners para notificar salidas
    
    private ParqueaderoService() {
        this.vehiculosPorPlaca = new HashMap<>();
        this.vehiculosPorCodigo = new HashMap<>();
        this.lugares = new boolean[MAX_CAPACIDAD];
        this.salidaListeners = new ArrayList<>();
    }
    
    public static ParqueaderoService getInstancia() {
        if (instancia == null) {
            instancia = new ParqueaderoService();
        }
        return instancia;
    }
    
    public boolean estaLleno() {
        return vehiculosPorPlaca.size() >= MAX_CAPACIDAD;
    }
    
    public int getCapacidadDisponible() {
        return MAX_CAPACIDAD - vehiculosPorPlaca.size();
    }
    
    public int getCapacidadTotal() {
        return MAX_CAPACIDAD;
    }
    
    public int getOcupacion() {
        return vehiculosPorPlaca.size();
    }
    
    public boolean registrarEntrada(String placa, String nombrePropietario) {
        if (estaLleno()) {
            return false;
        }
        
        if (vehiculosPorPlaca.containsKey(placa.toUpperCase())) {
            return false; // Ya existe un vehículo con esa placa
        }
        
        int lugar = asignarLugar();
        if (lugar == -1) {
            return false;
        }
        
        String codigoTicket = generarCodigoTicket();
        Vehiculo vehiculo = new Vehiculo(placa.toUpperCase(), nombrePropietario, lugar, codigoTicket);
        
        vehiculosPorPlaca.put(placa.toUpperCase(), vehiculo);
        vehiculosPorCodigo.put(codigoTicket, vehiculo);
        lugares[lugar] = true;
        
        return true;
    }
    
    public Ticket generarTicket(String codigoTicket) {
        Vehiculo vehiculo = vehiculosPorCodigo.get(codigoTicket);
        if (vehiculo == null) {
            return null;
        }
        
        double monto = calcularMonto(vehiculo);
        return new Ticket(vehiculo, monto);
    }
    
    public Ticket generarTicketPorPlaca(String placa) {
        Vehiculo vehiculo = vehiculosPorPlaca.get(placa.toUpperCase());
        if (vehiculo == null) {
            return null;
        }
        
        double monto = calcularMonto(vehiculo);
        return new Ticket(vehiculo, monto);
    }
    
    public boolean registrarSalida(String codigoTicket) {
        Vehiculo vehiculo = vehiculosPorCodigo.get(codigoTicket);
        if (vehiculo == null) {
            return false;
        }
        
        vehiculosPorPlaca.remove(vehiculo.getPlaca());
        vehiculosPorCodigo.remove(codigoTicket);
        lugares[vehiculo.getLugar()] = false;
        
        // Notificar a todos los listeners sobre la salida
        notificarSalida(codigoTicket);
        
        return true;
    }
    
    /**
     * Agrega un listener que será notificado cuando se registre una salida
     */
    public void agregarSalidaListener(Consumer<String> listener) {
        salidaListeners.add(listener);
    }
    
    /**
     * Remueve un listener de salida
     */
    public void removerSalidaListener(Consumer<String> listener) {
        salidaListeners.remove(listener);
    }
    
    /**
     * Notifica a todos los listeners sobre una salida registrada
     */
    private void notificarSalida(String codigoTicket) {
        for (Consumer<String> listener : salidaListeners) {
            listener.accept(codigoTicket);
        }
    }
    
    public Vehiculo buscarPorCodigo(String codigoTicket) {
        return vehiculosPorCodigo.get(codigoTicket);
    }
    
    public Vehiculo buscarPorPlaca(String placa) {
        return vehiculosPorPlaca.get(placa.toUpperCase());
    }
    
    public List<Vehiculo> getTodosLosVehiculos() {
        return new ArrayList<>(vehiculosPorPlaca.values());
    }
    
    private int asignarLugar() {
        for (int i = 0; i < lugares.length; i++) {
            if (!lugares[i]) {
                return i;
            }
        }
        return -1;
    }
    
    private String generarCodigoTicket() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
    
    public double calcularMonto(Vehiculo vehiculo) {
        long minutos = vehiculo.getMinutosEstacionado();
        if (minutos < 60) {
            return PRECIO_POR_HORA; // Mínimo una hora
        }
        long horas = (minutos + 59) / 60; // Redondear hacia arriba
        return horas * PRECIO_POR_HORA;
    }
    
    public double getPrecioPorHora() {
        return PRECIO_POR_HORA;
    }
}

