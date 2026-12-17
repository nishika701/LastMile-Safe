package com.safewalk.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "safewalk.aws")
public class AwsProperties {

    private String mode = "localstack";
    private String region = "us-east-1";
    private String endpoint = "";
    private String sqsQueueName = "safewalk-escalation-queue";
    private String s3Bucket = "safewalk-checkpoint-photos";
    private String sesFromEmail = "alerts@wintersafewalk.local";
    private boolean schedulerEnabled = false;
    private String schedulerRoleArn = "";
    private String sqsQueueArn = "";

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getSqsQueueName() { return sqsQueueName; }
    public void setSqsQueueName(String sqsQueueName) { this.sqsQueueName = sqsQueueName; }

    public String getS3Bucket() { return s3Bucket; }
    public void setS3Bucket(String s3Bucket) { this.s3Bucket = s3Bucket; }

    public String getSesFromEmail() { return sesFromEmail; }
    public void setSesFromEmail(String sesFromEmail) { this.sesFromEmail = sesFromEmail; }

    public boolean isSchedulerEnabled() { return schedulerEnabled; }
    public void setSchedulerEnabled(boolean schedulerEnabled) { this.schedulerEnabled = schedulerEnabled; }

    public String getSchedulerRoleArn() { return schedulerRoleArn; }
    public void setSchedulerRoleArn(String schedulerRoleArn) { this.schedulerRoleArn = schedulerRoleArn; }

    public String getSqsQueueArn() { return sqsQueueArn; }
    public void setSqsQueueArn(String sqsQueueArn) { this.sqsQueueArn = sqsQueueArn; }

    public boolean hasCustomEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }
}
