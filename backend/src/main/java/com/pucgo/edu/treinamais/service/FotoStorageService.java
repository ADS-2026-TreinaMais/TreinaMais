package com.pucgo.edu.treinamais.service;

import com.pucgo.edu.treinamais.exception.ExternalApiException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Collection;

/**
 * Acesso ao Silo (armazenamento S3, fork mantido do MinIO), onde ficam os arquivos das fotos de progresso.
 * O bucket é privado: as imagens só saem pelo backend, depois da checagem de permissão.
 */
@Service
public class FotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(FotoStorageService.class);

    private final MinioClient s3Client;
    private final String bucket;
    private volatile boolean bucketVerificado = false;

    public FotoStorageService(MinioClient s3Client, @Value("${silo.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    /** Tenta criar o bucket na subida; se o Silo estiver fora do ar, tenta de novo no primeiro upload. */
    @EventListener(ApplicationReadyEvent.class)
    public void inicializarBucket() {
        try {
            garantirBucket();
        } catch (Exception e) {
            log.warn("Silo indisponível na inicialização (bucket '{}'): {}", bucket, e.getMessage());
        }
    }

    private synchronized void garantirBucket() throws Exception {
        if (bucketVerificado) {
            return;
        }
        if (!s3Client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            s3Client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("Bucket '{}' criado no Silo", bucket);
        }
        bucketVerificado = true;
    }

    public void enviar(String key, InputStream conteudo, long tamanho, String contentType) {
        try {
            garantirBucket();
            s3Client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(conteudo, tamanho, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new ExternalApiException("Falha ao armazenar a foto no Silo", e);
        }
    }

    /** Abre o objeto para leitura. Quem chama é responsável por fechar o stream. */
    public ObjetoArmazenado abrir(String key) {
        try {
            GetObjectResponse resposta = s3Client.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .build());
            String contentType = resposta.headers().get("Content-Type");
            String contentLength = resposta.headers().get("Content-Length");
            long tamanho = contentLength != null ? Long.parseLong(contentLength) : -1L;
            return new ObjetoArmazenado(resposta, contentType, tamanho);
        } catch (Exception e) {
            throw new ExternalApiException("Falha ao ler a foto no Silo", e);
        }
    }

    /** Remove os objetos, sem interromper em caso de falha (apenas registra no log). */
    public void removerSilenciosamente(Collection<String> keys) {
        for (String key : keys) {
            if (key == null) {
                continue;
            }
            try {
                s3Client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
            } catch (Exception e) {
                log.warn("Não foi possível remover o objeto '{}' do Silo: {}", key, e.getMessage());
            }
        }
    }

    public record ObjetoArmazenado(InputStream conteudo, String contentType, long tamanho) {
    }
}
