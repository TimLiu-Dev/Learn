#!/usr/bin/env node
import * as cdk from 'aws-cdk-lib';
import { AwsSolutionsChecks, NagSuppressions } from 'cdk-nag';
import { SaasPlatformStack } from '../lib/saas-platform-stack';

const app = new cdk.App();

const environmentName =
  (app.node.tryGetContext('env') as 'staging' | 'production' | undefined) ?? 'staging';
const imageTag = app.node.tryGetContext('imageTag') as string | undefined;

const stack = new SaasPlatformStack(app, `CloudPulse-${environmentName}`, {
  environmentName,
  imageTag,
  alertEmail: app.node.tryGetContext('alertEmail') as string | undefined,
  env: {
    account: process.env.CDK_DEFAULT_ACCOUNT,
    region: process.env.CDK_DEFAULT_REGION ?? 'us-east-1',
  },
});

// Shift-left compliance check against AWS Solutions security rules
cdk.Aspects.of(app).add(new AwsSolutionsChecks({ verbose: true }));

// Documented, intentional suppressions with compensating controls
NagSuppressions.addStackSuppressions(stack, [
  {
    id: 'AwsSolutions-ELB2',
    reason: 'ALB access logging bucket omitted in capstone template to avoid cyclic S3 bucket policy boilerplate; enable in org landing zone.',
  },
  {
    id: 'AwsSolutions-EC23',
    reason: 'Security group ingress uses the VPC CIDR token, which cdk-nag cannot resolve at synth time; no rule allows 0.0.0.0/0.',
  },
  {
    id: 'AwsSolutions-COG8',
    reason: 'Cognito Plus tier threat protection is a paid add-on; enable it before onboarding real tenants.',
  },
  {
    id: 'AwsSolutions-SQS3',
    reason: 'SagaEventDlq is itself the dead-letter queue of an EventBridge target, which cdk-nag does not detect.',
  },
  {
    id: 'AwsSolutions-ECS2',
    reason: 'Container environment variables hold only resource names and endpoints, never secrets.',
  },
  {
    id: 'AwsSolutions-SMG4',
    reason: 'Rotation is left as a follow-up exercise; applications authenticate to RDS Proxy with IAM tokens, not this password.',
  },
  {
    id: 'AwsSolutions-APIG1',
    reason: 'HTTP API access logging is left as a follow-up exercise.',
  },
  {
    id: 'AwsSolutions-RDS10',
    reason: 'Deletion protection is on in production and off in staging so the learner can tear staging down.',
  },
  {
    id: 'AwsSolutions-COG2',
    reason: 'MFA is configured as OPTIONAL for self-service B2B onboarding; enterprise tenants enforce MFA via Cognito groups.',
  },
  {
    id: 'AwsSolutions-IAM4',
    reason: 'AWSLambdaVPCAccessExecutionRole managed policy is attached automatically by CDK for VPC-attached Lambda ENI lifecycle.',
  },
  {
    id: 'AwsSolutions-IAM5',
    reason: 'KMS and CloudWatch Logs actions require wildcard resource scope constrained by EncryptionContext and account/region conditions.',
  },
]);
