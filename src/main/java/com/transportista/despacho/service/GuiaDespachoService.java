package com.transportista.despacho.service;

import com.transportista.despacho.model.GuiaDespacho;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Servicio principal de Guías de Despacho.
 * Orquesta la lógica de negocio entre EFS y S3.
 */
@Service
public class GuiaDespachoService {

    private final EfsService efsService;
    private final S3Service s3Service;
    private final PdfGeneratorService pdfGeneratorService;

    // Repositorio en memoria (en producción usar base de datos)
    private final Map<String, GuiaDespacho> repositorio = new ConcurrentHashMap<>();

    public GuiaDespachoService(EfsService efsService,
                               S3Service s3Service,
                               PdfGeneratorService pdfGeneratorService) {
        this.efsService = efsService;
        this.s3Service = s3Service;
        this.pdfGeneratorService = pdfGeneratorService;
    }

    /**
     * Crea una nueva guía de despacho, la guarda en EFS y la sube a S3.
     */
    public GuiaDespacho crearGuia(String transportista, String destinatario,
                                  String direccionDestino, String descripcionCarga,
                                  double pesoKg) throws IOException {

        String id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LocalDate fecha = LocalDate.now();

        GuiaDespacho guia = new GuiaDespacho(id, transportista, fecha,
                destinatario, direccionDestino, descripcionCarga, pesoKg);

        // 1. Generar PDF de la guía
        byte[] pdfBytes = pdfGeneratorService.generarPdf(guia);

        // 2. Guardar temporalmente en EFS
        String rutaEfs = efsService.guardarGuiaEnEfs(id, transportista, fecha, pdfBytes);
        guia.setRutaEfs(rutaEfs);

        // 3. Subir a S3 desde EFS
        String claveS3 = s3Service.subirGuia(id, transportista, fecha, pdfBytes);
        guia.setRutaS3(claveS3);

        // 4. Limpiar EFS (archivo temporal ya subido a S3)
        efsService.eliminarGuiaDeEfs(rutaEfs);

        repositorio.put(id, guia);
        return guia;
    }

    /**
     * Descarga una guía desde S3, validando que exista.
     */
    public byte[] descargarGuia(String guiaId) throws IOException {
        GuiaDespacho guia = obtenerGuiaPorId(guiaId);

        if (!s3Service.existeEnS3(guia.getRutaS3())) {
            throw new IllegalStateException("La guía " + guiaId + " no se encuentra en S3.");
        }

        return s3Service.descargarGuia(guia.getRutaS3());
    }

    /**
     * Modifica los datos de una guía existente y actualiza el PDF en S3.
     */
    public GuiaDespacho actualizarGuia(String guiaId, String nuevoDestinatario,
                                       String nuevaDireccion, String nuevaDescripcion,
                                       double nuevoPeso) throws IOException {

        GuiaDespacho guia = obtenerGuiaPorId(guiaId);
        guia.setDestinatario(nuevoDestinatario);
        guia.setDireccionDestino(nuevaDireccion);
        guia.setDescripcionCarga(nuevaDescripcion);
        guia.setPesoKg(nuevoPeso);

        // Regenerar PDF con datos actualizados
        byte[] pdfActualizado = pdfGeneratorService.generarPdf(guia);

        // Guardar temporalmente en EFS
        String rutaEfsTemporal = efsService.guardarGuiaEnEfs(
                guiaId, guia.getTransportista(), guia.getFecha(), pdfActualizado);

        // Actualizar en S3
        String nuevaClaveS3 = s3Service.actualizarGuia(
                guiaId, guia.getTransportista(), guia.getFecha(), pdfActualizado);
        guia.setRutaS3(nuevaClaveS3);

        // Limpiar EFS
        efsService.eliminarGuiaDeEfs(rutaEfsTemporal);

        repositorio.put(guiaId, guia);
        return guia;
    }

    /**
     * Elimina una guía de S3 y del repositorio.
     */
    public void eliminarGuia(String guiaId) {
        GuiaDespacho guia = obtenerGuiaPorId(guiaId);
        s3Service.eliminarGuia(guia.getRutaS3());
        repositorio.remove(guiaId);
    }

    /**
     * Consulta guías por transportista y fecha.
     */
    public List<GuiaDespacho> consultarPorTransportistaYFecha(String transportista, LocalDate fecha) {
        return repositorio.values().stream()
                .filter(g -> g.getTransportista().equalsIgnoreCase(transportista)
                          && g.getFecha().equals(fecha))
                .collect(Collectors.toList());
    }

    /**
     * Obtiene todas las guías registradas.
     */
    public List<GuiaDespacho> listarTodas() {
        return new ArrayList<>(repositorio.values());
    }

    /**
     * Obtiene una guía por ID o lanza excepción.
     */
    public GuiaDespacho obtenerGuiaPorId(String guiaId) {
        GuiaDespacho guia = repositorio.get(guiaId);
        if (guia == null) {
            throw new NoSuchElementException("Guía no encontrada: " + guiaId);
        }
        return guia;
    }
}
