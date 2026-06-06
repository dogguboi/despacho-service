package com.transportista.despacho.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio S3: sube, actualiza, descarga y elimina guías en AWS S3.
 * Las guías se organizan en: /{yyyyMMdd}/{transportista}/guia_{id}.pdf
 */
@Service
public class S3Service {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    public S3Service(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    /**
     * Construye la clave S3 con la estructura requerida:
     * /{fecha}/{transportista}/guia_{id}.pdf
     */
    public String construirClaveS3(String guiaId, String transportista, LocalDate fecha) {
        String fechaStr = fecha.format(DateTimeFormatter.BASIC_ISO_DATE);
        return fechaStr + "/" + transportista + "/guia_" + guiaId + ".pdf";
    }

    /**
     * Sube una guía a S3 desde un arreglo de bytes.
     * @return clave S3 del objeto subido
     */
    public String subirGuia(String guiaId, String transportista,
                            LocalDate fecha, byte[] contenido) {
        String claveS3 = construirClaveS3(guiaId, transportista, fecha);

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(claveS3)
                .contentType("application/pdf")
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(contenido));
        return claveS3;
    }

    /**
     * Descarga una guía desde S3.
     * @return bytes del archivo descargado
     */
    public byte[] descargarGuia(String claveS3) throws IOException {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(claveS3)
                .build();

        ResponseInputStream<GetObjectResponse> response = s3Client.getObject(request);
        return response.readAllBytes();
    }

    /**
     * Actualiza (sobreescribe) una guía existente en S3.
     */
    public String actualizarGuia(String guiaId, String transportista,
                                 LocalDate fecha, byte[] nuevoContenido) {
        // S3 usa put idempotente, sobreescribe el objeto existente
        return subirGuia(guiaId, transportista, fecha, nuevoContenido);
    }

    /**
     * Elimina una guía específica de S3.
     */
    public void eliminarGuia(String claveS3) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(claveS3)
                .build();
        s3Client.deleteObject(request);
    }

    /**
     * Consulta el historial de guías por transportista y fecha.
     * Filtra por prefijo: /{fecha}/{transportista}/
     */
    public List<String> consultarGuiasPorTransportistaYFecha(String transportista, LocalDate fecha) {
        String prefijo = fecha.format(DateTimeFormatter.BASIC_ISO_DATE) + "/" + transportista + "/";

        ListObjectsV2Request request = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(prefijo)
                .build();

        ListObjectsV2Response response = s3Client.listObjectsV2(request);

        return response.contents().stream()
                .map(S3Object::key)
                .collect(Collectors.toList());
    }

    /**
     * Verifica si un objeto existe en S3 (para validación de permisos/descarga).
     */
    public boolean existeEnS3(String claveS3) {
        try {
            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(claveS3)
                    .build();
            s3Client.headObject(request);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        }
    }
}
