import * as path from "node:path";
import * as cdk from "aws-cdk-lib";
import * as cloudwatch from "aws-cdk-lib/aws-cloudwatch";
import * as dynamodb from "aws-cdk-lib/aws-dynamodb";
import * as lambda from "aws-cdk-lib/aws-lambda";
import { SqsEventSource } from "aws-cdk-lib/aws-lambda-event-sources";
import * as logs from "aws-cdk-lib/aws-logs";
import * as sqs from "aws-cdk-lib/aws-sqs";
import { Construct } from "constructs";

/** SQS -> Python Lambda -> DynamoDB, with a DLQ and an alarm. Costs nothing while idle. */
export class EventsLab extends cdk.Stack {
  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    const table = new dynamodb.TableV2(this, "Orders", {
      partitionKey: { name: "orderId", type: dynamodb.AttributeType.STRING },
      removalPolicy: cdk.RemovalPolicy.DESTROY // Lab only: production tables should be retained
    });

    const dlq = new sqs.Queue(this, "Dlq", { retentionPeriod: cdk.Duration.days(14) });
    const queue = new sqs.Queue(this, "Queue", {
      visibilityTimeout: cdk.Duration.seconds(60), // 6x the function timeout
      deadLetterQueue: { queue: dlq, maxReceiveCount: 3 }
    });

    const worker = new lambda.Function(this, "Worker", {
      runtime: lambda.Runtime.PYTHON_3_13,
      architecture: lambda.Architecture.ARM_64,
      handler: "order_worker.handler",
      code: lambda.Code.fromAsset(path.join(__dirname, "../lambda"), { exclude: ["test_*", "__pycache__"] }),
      timeout: cdk.Duration.seconds(10),
      environment: { TABLE_NAME: table.tableName },
      logGroup: new logs.LogGroup(this, "WorkerLogs", {
        retention: logs.RetentionDays.ONE_WEEK,
        removalPolicy: cdk.RemovalPolicy.DESTROY
      })
    });
    worker.addEventSource(new SqsEventSource(queue, { batchSize: 10, reportBatchItemFailures: true }));
    table.grant(worker, "dynamodb:PutItem"); // Least privilege: the worker never reads or deletes

    new cloudwatch.Alarm(this, "DlqNotEmpty", {
      metric: dlq.metricApproximateNumberOfMessagesVisible({ period: cdk.Duration.minutes(1) }),
      threshold: 1,
      evaluationPeriods: 1,
      comparisonOperator: cloudwatch.ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD,
      treatMissingData: cloudwatch.TreatMissingData.NOT_BREACHING
    });

    new cdk.CfnOutput(this, "QueueUrl", { value: queue.queueUrl });
    new cdk.CfnOutput(this, "DlqUrl", { value: dlq.queueUrl });
    new cdk.CfnOutput(this, "DlqArn", { value: dlq.queueArn });
    new cdk.CfnOutput(this, "TableName", { value: table.tableName });
    new cdk.CfnOutput(this, "LogGroup", { value: worker.logGroup.logGroupName });
  }
}
