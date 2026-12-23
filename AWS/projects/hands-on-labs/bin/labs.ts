import * as cdk from "aws-cdk-lib";
import { NetworkLab } from "../lib/network-lab";
import { ContainerLab } from "../lib/container-lab";
import { EventsLab } from "../lib/events-lab";

const app = new cdk.App();
const env = {
  account: process.env.CDK_DEFAULT_ACCOUNT,
  region: process.env.CDK_DEFAULT_REGION
};

// Each stack stands alone, so you deploy and destroy one lab at a time.
new NetworkLab(app, "Lab-Network", { env });
new ContainerLab(app, "Lab-Container", { env });
new EventsLab(app, "Lab-Events", { env });

// Lets you find anything you forgot to delete: filter by this tag in Cost Explorer or Tag Editor.
cdk.Tags.of(app).add("project", "aws-course-labs");
