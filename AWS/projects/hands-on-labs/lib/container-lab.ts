import * as cdk from "aws-cdk-lib";
import * as ec2 from "aws-cdk-lib/aws-ec2";
import * as ecs from "aws-cdk-lib/aws-ecs";
import * as elbv2 from "aws-cdk-lib/aws-elasticloadbalancingv2";
import * as logs from "aws-cdk-lib/aws-logs";
import { Construct } from "constructs";

/** One Fargate task behind an ALB. Pass -c tag=does-not-exist to practise a failed deployment. */
export class ContainerLab extends cdk.Stack {
  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    // Tasks sit in public subnets only to avoid paying for a NAT Gateway in a lab.
    const vpc = new ec2.Vpc(this, "Vpc", {
      maxAzs: 2,
      natGateways: 0,
      subnetConfiguration: [{ name: "public", subnetType: ec2.SubnetType.PUBLIC, cidrMask: 24 }]
    });

    const cluster = new ecs.Cluster(this, "Cluster", { vpc });
    const taskDefinition = new ecs.FargateTaskDefinition(this, "Task", { cpu: 256, memoryLimitMiB: 512 });
    taskDefinition.addContainer("web", {
      image: ecs.ContainerImage.fromRegistry(`public.ecr.aws/nginx/nginx:${this.node.tryGetContext("tag") ?? "stable"}`),
      portMappings: [{ containerPort: 80 }],
      logging: ecs.LogDrivers.awsLogs({ streamPrefix: "web", logRetention: logs.RetentionDays.ONE_DAY })
    });

    const service = new ecs.FargateService(this, "Service", {
      cluster,
      taskDefinition,
      desiredCount: 1,
      minHealthyPercent: 100,
      assignPublicIp: true,
      circuitBreaker: { rollback: true }
    });

    const alb = new elbv2.ApplicationLoadBalancer(this, "Alb", { vpc, internetFacing: true });
    alb.addListener("Http", { port: 80 }).addTargets("Web", {
      port: 80,
      targets: [service],
      deregistrationDelay: cdk.Duration.seconds(10),
      healthCheck: {
        path: "/",
        interval: cdk.Duration.seconds(10),
        healthyThresholdCount: 2
      }
    });

    new cdk.CfnOutput(this, "Url", { value: `http://${alb.loadBalancerDnsName}` });
  }
}
