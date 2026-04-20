locals {
  # Application Load Balancer names are capped at 32 characters.
  alb_name = substr("${var.project_name}-alb", 0, 32)
}
