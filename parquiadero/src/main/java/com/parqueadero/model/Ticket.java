package com.parqueadero.model;

import java.time.LocalDateTime;

public class Ticket {
    private String codigoTicket;
    private String placa;
    private String nombrePropietario;
    private LocalDateTime fechaEntrada;
    private int lugar;
    private double montoPagar;
    private long horasEstacionado;
    
    public Ticket() {
    }
    
    public Ticket(Vehiculo vehiculo, double montoPagar) {
        this.codigoTicket = vehiculo.getCodigoTicket();
        this.placa = vehiculo.getPlaca();
        this.nombrePropietario = vehiculo.getNombrePropietario();
        this.fechaEntrada = vehiculo.getFechaEntrada();
        this.lugar = vehiculo.getLugar();
        this.montoPagar = montoPagar;
        this.horasEstacionado = vehiculo.getHorasEstacionado();
    }
    
    public String getCodigoTicket() {
        return codigoTicket;
    }
    
    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
    }
    
    public String getPlaca() {
        return placa;
    }
    
    public void setPlaca(String placa) {
        this.placa = placa;
    }
    
    public String getNombrePropietario() {
        return nombrePropietario;
    }
    
    public void setNombrePropietario(String nombrePropietario) {
        this.nombrePropietario = nombrePropietario;
    }
    
    public LocalDateTime getFechaEntrada() {
        return fechaEntrada;
    }
    
    public void setFechaEntrada(LocalDateTime fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }
    
    public int getLugar() {
        return lugar;
    }
    
    public void setLugar(int lugar) {
        this.lugar = lugar;
    }
    
    public double getMontoPagar() {
        return montoPagar;
    }
    
    public void setMontoPagar(double montoPagar) {
        this.montoPagar = montoPagar;
    }
    
    public long getHorasEstacionado() {
        return horasEstacionado;
    }
    
    public void setHorasEstacionado(long horasEstacionado) {
        this.horasEstacionado = horasEstacionado;
    }
    
    public String toJson() {
        return String.format(
            "{\"codigoTicket\":\"%s\",\"placa\":\"%s\",\"nombrePropietario\":\"%s\",\"lugar\":%d,\"montoPagar\":%.2f}",
            codigoTicket, placa, nombrePropietario, lugar, montoPagar
        );
    }
}






