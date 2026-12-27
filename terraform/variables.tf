variable "namespace" {
  description = "Kubernetes namespace"
  default     = "sfa"
}

variable "postgres_password" {
  description = "PostgreSQL admin password"
  type        = string
  default     = ""
  sensitive   = true
}

variable "keycloak_admin_password" {
  description = "Keycloak admin password"
  type        = string
  default     = ""
  sensitive   = true
}

variable "demo_user_password" {
  description = "Password for the local demo Keycloak user"
  type        = string
  default     = ""
  sensitive   = true
}

variable "keycloak_port" {
  description = "Keycloak external port"
  default     = 8080
}

variable "backend_port" {
  description = "Backend service port"
  default     = 8081
}

variable "catalog_port" {
  description = "Catalog service port"
  default     = 8082
}

variable "gateway_port" {
  description = "Gateway service port"
  default     = 8080
}