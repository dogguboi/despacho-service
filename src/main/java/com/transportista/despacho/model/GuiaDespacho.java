package com.transportista.despacho.model;

import java.time.LocalDate;

public class GuiaDespacho {

    private String id;
    private String transportista;
    private LocalDate fecha;
    private String destinatario;
    private String direccionDestino;
    private String descripcionCarga;
    private double pesoKg;
    private String estado; // PENDIENTE, EN_TRANSITO, ENTREGADO
    private String rutaS3;     // ruta en S3: /yyyyMMdd/transportistaX/guia123.pdf
    private String rutaEfs;    // ruta temporal en EFS: /app/efs/guia123.pdf

    public GuiaDespacho() {}

    public GuiaDespacho(String id, String transportista, LocalDate fecha,
                        String destinatario, String direccionDestino,
                        String descripcionCarga, double pesoKg) {
        this.id = id;
        this.transportista = transportista;
        this.fecha = fecha;
        this.destinatario = destinatario;
        this.direccionDestino = direccionDestino;
        this.descripcionCarga = descripcionCarga;
        this.pesoKg = pesoKg;
        this.estado = "PENDIENTE";
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTransportista() { return transportista; }
    public void setTransportista(String transportista) { this.transportista = transportista; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public String getDestinatario() { return destinatario; }
    public void setDestinatario(String destinatario) { this.destinatario = destinatario; }

    public String getDireccionDestino() { return direccionDestino; }
    public void setDireccionDestino(String direccionDestino) { this.direccionDestino = direccionDestino; }

    public String getDescripcionCarga() { return descripcionCarga; }
    public void setDescripcionCarga(String descripcionCarga) { this.descripcionCarga = descripcionCarga; }

    public double getPesoKg() { return pesoKg; }
    public void setPesoKg(double pesoKg) { this.pesoKg = pesoKg; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getRutaS3() { return rutaS3; }
    public void setRutaS3(String rutaS3) { this.rutaS3 = rutaS3; }

    public String getRutaEfs() { return rutaEfs; }
    public void setRutaEfs(String rutaEfs) { this.rutaEfs = rutaEfs; }
}
