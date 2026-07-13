output "keycloak_url" {
  description = "Keycloak URL"
  value       = "http://localhost:${var.keycloak_port}"
}

output "gateway_url" {
  description = "API Gateway URL"
  value       = "http://localhost:${var.gateway_port}"
}

output "backend_url" {
  description = "Backend direct URL"
  value       = "http://localhost:${var.backend_port}"
}

output "catalog_url" {
  description = "Catalog direct URL"
  value       = "http://localhost:${var.catalog_port}"
}

output "test_user" {
  description = "Test user credentials"
  value = {
    username = "testuser"
    password = "CHANGE_ME_TEST_PASSWORD"
  }
  sensitive = true
}

output "port_forward_commands" {
  description = "Commands to access services locally"
  value = {
    keycloak = "kubectl -n ${var.namespace} port-forward svc/keycloak ${var.keycloak_port}:8080"
    gateway  = "kubectl -n ${var.namespace} port-forward svc/gateway-service ${var.gateway_port}:8080"
    backend  = "kubectl -n ${var.namespace} port-forward svc/sfa-backend ${var.backend_port}:8081"
    catalog  = "kubectl -n ${var.namespace} port-forward svc/catalog-service ${var.catalog_port}:8082"
  }
}