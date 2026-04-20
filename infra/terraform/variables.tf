variable "aws_region" {
  description = "Region to deploy into (pick two AZs automatically)."
  type        = string
  default     = "eu-central-1"
}

variable "project_name" {
  description = "Short name prefix for resources (letters, numbers, hyphen)."
  type        = string
  default     = "cloud-foundations-demo"

  validation {
    condition     = can(regex("^[a-z][a-z0-9-]{1,28}$", var.project_name))
    error_message = "Use a lowercase DNS-like name (2-29 chars), e.g. cloud-foundations-demo."
  }
}

variable "vpc_cidr" {
  description = "IPv4 CIDR for the demo VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "db_instance_class" {
  description = "RDS instance size (cost driver). db.t4g.micro is typical for learning."
  type        = string
  default     = "db.t4g.micro"
}

variable "db_backup_retention_days" {
  description = "RDS backup retention."
  type        = number
  default     = 1
}

variable "container_image" {
  description = "Image URI for the ECS task. Use public ECR/nginx for a green stack, then switch to your ECR image for the Spring Boot app."
  type        = string
  default     = "public.ecr.aws/docker/library/nginx:alpine"
}

variable "container_port" {
  description = "Container listen port (80 for nginx demo; 8080 for this Spring Boot Dockerfile)."
  type        = number
  default     = 80
}

variable "health_check_path" {
  description = "ALB target group health check path (/ for nginx; /actuator/health for Spring Boot)."
  type        = string
  default     = "/"
}
