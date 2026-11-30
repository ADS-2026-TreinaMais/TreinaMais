package com.pucgo.edu.treinamais.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cliente S3 para o Silo (fork mantido do MinIO), onde ficam as fotos de progresso.
 * O SDK io.minio é um cliente S3 genérico e segue compatível com o Silo.
 */
@Configuration
public class SiloConfig {

    /**
     * As credenciais são as mesmas dos containers (DOCKER_USER/DOCKER_PASSWORD).
     * A criação do cliente não abre conexão, então a aplicação sobe mesmo sem o Silo no ar.
     */
    @Bean
    public MinioClient s3Client(
            @Value("${silo.endpoint}") String endpoint,
            @Value("${silo.access-key}") String accessKey,
            @Value("${silo.secret-key}") String secretKey) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
