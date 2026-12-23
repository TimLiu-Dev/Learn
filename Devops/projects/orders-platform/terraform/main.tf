# Costs real money while it exists. Destroy it the same day.

locals {
  name = "orders-lab"
  azs  = ["us-east-1a", "us-east-1b"]
}

module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "~> 6.0"

  name               = local.name
  cidr               = "10.20.0.0/16"
  azs                = local.azs
  private_subnets    = ["10.20.0.0/19", "10.20.32.0/19"]
  public_subnets     = ["10.20.96.0/22", "10.20.100.0/22"]
  database_subnets   = ["10.20.110.0/24", "10.20.111.0/24"]
  enable_nat_gateway = true
  single_nat_gateway = true # cheaper; production would use one per zone
}

module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "~> 21.0"

  name                                     = local.name
  kubernetes_version                       = "1.36"
  vpc_id                                   = module.vpc.vpc_id
  subnet_ids                               = module.vpc.private_subnets
  endpoint_public_access                   = true # so your laptop can reach it
  enable_cluster_creator_admin_permissions = true

  addons = {
    vpc-cni    = { before_compute = true }
    kube-proxy = {}
    coredns    = {}
  }

  eks_managed_node_groups = {
    default = {
      instance_types = ["t3.large"]
      min_size       = 2
      max_size       = 3
      desired_size   = 2
    }
  }
}
