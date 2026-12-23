output "configure_kubectl" {
  value = "aws eks update-kubeconfig --name ${module.eks.cluster_name} --region us-east-1"
}

output "db_identifier" {
  value = aws_db_instance.orders.identifier
}
