#!/bin/bash
set -e

echo "Initializing LocalStack resources for Winter Safe-Walk..."

# Create SQS escalation queue
awslocal sqs create-queue --queue-name safewalk-escalation-queue

# Create S3 bucket for checkpoint photos with CORS for direct browser PUT uploads
awslocal s3 mb s3://safewalk-checkpoint-photos || true
awslocal s3api put-bucket-cors --bucket safewalk-checkpoint-photos --cors-configuration '{
  "CORSRules": [
    {
      "AllowedHeaders": ["*"],
      "AllowedMethods": ["GET", "PUT", "POST", "HEAD"],
      "AllowedOrigins": ["*"],
      "ExposeHeaders": ["ETag"],
      "MaxAgeSeconds": 3000
    }
  ]
}'

# Verify sender identity in SES (local mock)
awslocal ses verify-email-identity --email-address alerts@wintersafewalk.local || true
awslocal ses verify-email-identity --email-address guardian@wintersafewalk.local || true

echo "LocalStack initialization complete."
