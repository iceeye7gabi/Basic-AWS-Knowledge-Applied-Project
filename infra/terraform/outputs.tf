output "load_balancer_url" {
  description = "HTTP URL for the demo (ALB forwards to ECS)."
  value       = "http://${aws_lb.main.dns_name}"
}

output "ecr_repository_url" {
  description = "Push your Spring Boot image here after mvn package + docker build."
  value       = aws_ecr_repository.app.repository_url
}

output "rds_address" {
  description = "PostgreSQL hostname inside the VPC (also injected into the task)."
  value       = aws_db_instance.postgres.address
}

output "db_master_password" {
  description = "Generated master password for user demo (store in a password manager)."
  value       = random_password.db.result
  sensitive   = true
}
