package com.safewalk.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

@Configuration
public class AwsClientConfig {

    private final AwsProperties awsProperties;

    public AwsClientConfig(AwsProperties awsProperties) {
        this.awsProperties = awsProperties;
    }

    private AwsCredentialsProvider credentialsProvider() {
        if (awsProperties.hasCustomEndpoint()) {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"));
        }
        return DefaultCredentialsProvider.create();
    }

    @Bean
    public SchedulerClient schedulerClient() {
        var builder = SchedulerClient.builder()
                .region(Region.of(awsProperties.getRegion()))
                .credentialsProvider(credentialsProvider());
        if (awsProperties.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(awsProperties.getEndpoint()));
        }
        return builder.build();
    }

    @Bean
    public S3Presigner s3Presigner() {
        var builder = S3Presigner.builder()
                .region(Region.of(awsProperties.getRegion()))
                .credentialsProvider(credentialsProvider());
        if (awsProperties.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(awsProperties.getEndpoint()));
            builder.serviceConfiguration(S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build());
        }
        return builder.build();
    }

    @Bean
    public SesClient sesClient() {
        var builder = SesClient.builder()
                .region(Region.of(awsProperties.getRegion()))
                .credentialsProvider(credentialsProvider());
        if (awsProperties.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(awsProperties.getEndpoint()));
        }
        return builder.build();
    }

    @Bean
    public SqsClient sqsClient() {
        var builder = SqsClient.builder()
                .region(Region.of(awsProperties.getRegion()))
                .credentialsProvider(credentialsProvider());
        if (awsProperties.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(awsProperties.getEndpoint()));
        }
        return builder.build();
    }
}
