package ru.kirill98.twitch_led.manager;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.configuration.MinioConfiguration;

@Component
@Slf4j
public class MinioManager {

    private final MinioConfiguration configuration;

    private MinioClient minioClient;

    public MinioManager(MinioConfiguration configuration) {
        this.configuration = configuration;
    }

    @PostConstruct
    public void initManager() {
        minioClient = MinioClient.builder()
                .endpoint(configuration.getEndpoint())
                .credentials(configuration.getLogin(), configuration.getPassword())
                .build();
    }

    public String buildImageUrlByName(String imageName) throws Exception {
        return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket("images")
                .object(imageName)
                .expiry(3600)
                .build());
    }
}
