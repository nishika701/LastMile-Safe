package com.safewalk.backend.service;

import com.safewalk.backend.config.AwsProperties;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

@Service
public class S3PresignService {

    private static final Duration PRESIGN_DURATION = Duration.ofMinutes(5);

    private final S3Presigner s3Presigner;
    private final AwsProperties awsProperties;

    public S3PresignService(S3Presigner s3Presigner, AwsProperties awsProperties) {
        this.s3Presigner = s3Presigner;
        this.awsProperties = awsProperties;
    }

    public PresignResult createUploadUrl(UUID sessionId, String fileName, String contentType) {
        String safeFileName = sanitizeFileName(fileName);
        String objectKey = "sessions/" + sessionId + "/" + UUID.randomUUID() + "-" + safeFileName;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(awsProperties.getS3Bucket())
                .key(objectKey)
                .contentType(contentType != null && !contentType.isBlank() ? contentType : "application/octet-stream")
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(PRESIGN_DURATION)
                .putObjectRequest(putObjectRequest)
                .build();

        String uploadUrl = s3Presigner.presignPutObject(presignRequest).url().toString();
        return new PresignResult(uploadUrl, objectKey, (int) PRESIGN_DURATION.toSeconds());
    }

    public String createDownloadUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(awsProperties.getS3Bucket())
                .key(objectKey)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(getObjectRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "checkpoint.jpg";
        }
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public record PresignResult(String uploadUrl, String objectKey, int expiresInSeconds) {}
}
