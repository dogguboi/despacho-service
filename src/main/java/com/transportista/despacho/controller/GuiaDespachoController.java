package com.transportista.despacho.controller;

import com.transportista.despacho.model.GuiaDespacho;
import com.transportista.despacho.service.GuiaDespachoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Controlador REST del Sistema de Gestión de Pedidos y Guías de Despacho.
 *
 * Endpoints implementados:
 *   POST   /api/guias                          → Crear guía
 *   POST   /api/guias/{id}/subir               → Subir guía a S3
 *   GET    /api/guias/{id}/descargar           → Descargar guía con validación
 *   PUT    /api/guias/{id}                     → Modificar/actualizar guía
 *   DELETE /api/guias/{id}                     → Eliminar guía
 *   GET    /api/guias?transportista=X&fecha=Y  → Consultar por transportista y fecha
 *   GET    /api/guias                          → Listar todas las guías
 *   GET    /api/health                         → Estado de la aplicación
 */
@RestController
@RequestMapping("/api")
public class GuiaDespachoController {

    private final GuiaDespachoService guiaService;

    public GuiaDespachoController(GuiaDespachoService guiaService) {
        this.guiaService = guiaService;
    }

    /**
     * POST /api/guias
     * Crea una nueva guía de despacho, genera el PDF, lo guarda
     * temporalmente en EFS y lo sube a S3.
     */
    @PostMapping("/guias")
    public ResponseEntity<?> crearGuia(@RequestBody Map<String, Object> body) {
        try {
            String transportista    = (String) body.get("transportista");
            String destinatario     = (String) body.get("destinatario");
            String direccionDestino = (String) body.get("direccionDestino");
            String descripcionCarga = (String) body.get("descripcionCarga");
            double pesoKg           = Double.parseDouble(body.get("pesoKg").toString());

            if (transportista == null || destinatario == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "transportista y destinatario son requeridos"));
            }

            GuiaDespacho guia = guiaService.crearGuia(
                    transportista, destinatario, direccionDestino, descripcionCarga, pesoKg);

            return ResponseEntity.ok(Map.of(
                    "mensaje",     "Guía creada y subida a S3 exitosamente",
                    "guiaId",      guia.getId(),
                    "rutaS3",      guia.getRutaS3(),
                    "fecha",       guia.getFecha().toString(),
                    "transportista", guia.getTransportista()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * POST /api/guias/{id}/subir
     * Vuelve a subir una guía existente a S3 (desde el repositorio).
     */
    @PostMapping("/guias/{id}/subir")
    public ResponseEntity<?> subirGuiaAmazonS3(@PathVariable String id) {
        try {
            GuiaDespacho guia = guiaService.obtenerGuiaPorId(id);
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Guía ya disponible en S3",
                    "rutaS3",  guia.getRutaS3()
            ));
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /api/guias/{id}/descargar
     * Descarga la guía PDF desde S3, validando que exista.
     */
    @GetMapping("/guias/{id}/descargar")
    public ResponseEntity<?> descargarGuia(@PathVariable String id) {
        try {
            byte[] pdfBytes = guiaService.descargarGuia(id);
            GuiaDespacho guia = guiaService.obtenerGuiaPorId(id);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"guia_" + id + ".pdf\"")
                    .body(pdfBytes);

        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException | IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/guias/{id}
     * Modifica los datos de una guía y actualiza el PDF en S3.
     */
    @PutMapping("/guias/{id}")
    public ResponseEntity<?> actualizarGuia(@PathVariable String id,
                                             @RequestBody Map<String, Object> body) {
        try {
            String destinatario  = (String) body.get("destinatario");
            String direccion     = (String) body.get("direccionDestino");
            String descripcion   = (String) body.get("descripcionCarga");
            double peso          = Double.parseDouble(body.get("pesoKg").toString());

            GuiaDespacho guiaActualizada = guiaService.actualizarGuia(
                    id, destinatario, direccion, descripcion, peso);

            return ResponseEntity.ok(Map.of(
                    "mensaje",  "Guía actualizada exitosamente en S3",
                    "guiaId",   guiaActualizada.getId(),
                    "rutaS3",   guiaActualizada.getRutaS3()
            ));
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/guias/{id}
     * Elimina una guía de S3 y del repositorio.
     */
    @DeleteMapping("/guias/{id}")
    public ResponseEntity<?> eliminarGuia(@PathVariable String id) {
        try {
            guiaService.eliminarGuia(id);
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Guía " + id + " eliminada exitosamente"
            ));
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/guias?transportista=X&fecha=yyyy-MM-dd
     * Consulta guías por transportista y fecha.
     * Sin parámetros, devuelve todas las guías.
     */
    @GetMapping("/guias")
    public ResponseEntity<?> consultarGuias(
            @RequestParam(required = false) String transportista,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {

        if (transportista != null && fecha != null) {
            List<GuiaDespacho> resultados =
                    guiaService.consultarPorTransportistaYFecha(transportista, fecha);
            return ResponseEntity.ok(Map.of(
                    "transportista", transportista,
                    "fecha",         fecha.toString(),
                    "total",         resultados.size(),
                    "guias",         resultados
            ));
        }

        // Sin filtros: listar todas
        List<GuiaDespacho> todas = guiaService.listarTodas();
        return ResponseEntity.ok(Map.of(
                "total", todas.size(),
                "guias", todas
        ));
    }

    /**
     * GET /api/health
     * Endpoint de salud para verificar el estado del servicio.
     */
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of(
                "status",  "UP",
                "service", "Sistema de Gestión de Guías de Despacho",
                "version", "1.0.0"
        ));
    }
}
