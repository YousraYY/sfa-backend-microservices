# ============================================
# NAMESPACE & SECRETS
# ============================================

resource "kubernetes_namespace" "sfa" {
  metadata {
    name = var.namespace
  }
}

resource "kubernetes_secret" "db_credentials" {
  metadata {
    name      = "db-credentials"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }

  data = {
    username = "postgres"
    password = var.postgres_password
  }
}

resource "kubernetes_secret" "keycloak_credentials" {
  metadata {
    name      = "keycloak-credentials"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }

  data = {
    admin-username = "admin"
    admin-password = var.keycloak_admin_password
  }
}

# ============================================
# POSTGRESQL
# ============================================

resource "kubernetes_deployment" "postgres" {
  metadata {
    name      = "postgres"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "postgres" }
  }

  spec {
    replicas = 1
    selector {
      match_labels = { app = "postgres" }
    }
    template {
      metadata {
        labels = { app = "postgres" }
      }
      spec {
        container {
          name  = "postgres"
          image = "postgres:15"
          port {
            container_port = 5432
          }
          env {
            name  = "POSTGRES_USER"
            value = "postgres"
          }
          env {
            name = "POSTGRES_PASSWORD"
            value_from {
              secret_key_ref {
                name = kubernetes_secret.db_credentials.metadata[0].name
                key  = "password"
              }
            }
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "postgres" {
  metadata {
    name      = "postgres"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "postgres" }
    port {
      port        = 5432
      target_port = 5432
    }
  }
}

resource "null_resource" "create_databases" {
  depends_on = [kubernetes_deployment.postgres]

  provisioner "local-exec" {
    command = <<-EOT
      kubectl -n ${var.namespace} wait --for=condition=ready pod -l app=postgres --timeout=120s
      $pg = (kubectl -n ${var.namespace} get pods -l app=postgres -o jsonpath='{.items[0].metadata.name}')
      kubectl -n ${var.namespace} exec $pg -- psql -U postgres -c "CREATE DATABASE sfa_db;" 2>$null
      kubectl -n ${var.namespace} exec $pg -- psql -U postgres -c "CREATE DATABASE catalog_db;" 2>$null
      Write-Host "Databases created"
    EOT
    interpreter = ["PowerShell", "-Command"]
  }
}

# ============================================
# KAFKA
# ============================================

resource "kubernetes_deployment" "kafka" {
  metadata {
    name      = "kafka"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "kafka" }
  }
  spec {
    replicas = 1
    selector {
      match_labels = { app = "kafka" }
    }
    template {
      metadata {
        labels = { app = "kafka" }
      }
      spec {
        container {
          name  = "kafka"
          image = "apache/kafka:3.7.0"
          port {
            container_port = 9092
          }
          env {
            name  = "KAFKA_NODE_ID"
            value = "1"
          }
          env {
            name  = "KAFKA_PROCESS_ROLES"
            value = "broker,controller"
          }
          env {
            name  = "KAFKA_LISTENERS"
            value = "PLAINTEXT://:9092,CONTROLLER://:9093"
          }
          env {
            name  = "KAFKA_ADVERTISED_LISTENERS"
            value = "PLAINTEXT://kafka-service:9092"
          }
          env {
            name  = "KAFKA_CONTROLLER_LISTENER_NAMES"
            value = "CONTROLLER"
          }
          env {
            name  = "KAFKA_LISTENER_SECURITY_PROTOCOL_MAP"
            value = "CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT"
          }
          env {
            name  = "KAFKA_CONTROLLER_QUORUM_VOTERS"
            value = "1@localhost:9093"
          }
          env {
            name  = "KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR"
            value = "1"
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "kafka" {
  metadata {
    name      = "kafka-service"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "kafka" }
    port {
      port        = 9092
      target_port = 9092
    }
  }
}

# ============================================
# KEYCLOAK
# ============================================

resource "kubernetes_deployment" "keycloak" {
  metadata {
    name      = "keycloak"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "keycloak" }
  }
  spec {
    replicas = 1
    selector {
      match_labels = { app = "keycloak" }
    }
    template {
      metadata {
        labels = { app = "keycloak" }
      }
      spec {
        container {
          name  = "keycloak"
          image = "quay.io/keycloak/keycloak:25.0"
          args  = ["start-dev"]
          port {
            container_port = 8080
          }
          env {
            name  = "KEYCLOAK_ADMIN"
            value = "admin"
          }
          env {
            name = "KEYCLOAK_ADMIN_PASSWORD"
            value_from {
              secret_key_ref {
                name = kubernetes_secret.keycloak_credentials.metadata[0].name
                key  = "admin-password"
              }
            }
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "keycloak" {
  metadata {
    name      = "keycloak"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "keycloak" }
    port {
      port        = 8080
      target_port = 8080
    }
  }
}

# ============================================
# SFA BACKEND
# ============================================

resource "kubernetes_deployment" "sfa_backend" {
  metadata {
    name      = "sfa-backend"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "sfa-backend" }
  }
  spec {
    replicas = 1
    selector {
      match_labels = { app = "sfa-backend" }
    }
    template {
      metadata {
        labels = { app = "sfa-backend" }
      }
      spec {
        container {
          name  = "sfa-backend"
          image = "sfa-backend:latest"
          image_pull_policy = "IfNotPresent"
          port {
            container_port = 8081
          }
          env {
            name  = "SPRING_DATASOURCE_URL"
            value = "jdbc:postgresql://postgres:5432/sfa_db"
          }
          env {
            name = "SPRING_DATASOURCE_PASSWORD"
            value_from {
              secret_key_ref {
                name = kubernetes_secret.db_credentials.metadata[0].name
                key  = "password"
              }
            }
          }
          env {
            name  = "SPRING_KAFKA_BOOTSTRAP_SERVERS"
            value = "kafka-service:9092"
          }
          env {
            name  = "KEYCLOAK_TOKEN_URL"
            value = "http://keycloak:8080/realms/sfa-realm/protocol/openid-connect/token"
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "sfa_backend" {
  metadata {
    name      = "sfa-backend"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "sfa-backend" }
    port {
      port        = 8081
      target_port = 8081
    }
  }
}

# ============================================
# CATALOG SERVICE
# ============================================

resource "kubernetes_deployment" "catalog" {
  metadata {
    name      = "catalog-service"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "catalog-service" }
  }
  spec {
    replicas = 1
    selector {
      match_labels = { app = "catalog-service" }
    }
    template {
      metadata {
        labels = { app = "catalog-service" }
      }
      spec {
        container {
          name  = "catalog-service"
          image = "catalog-service:latest"
          image_pull_policy = "IfNotPresent"
          port {
            container_port = 8082
          }
          env {
            name  = "SPRING_DATASOURCE_URL"
            value = "jdbc:postgresql://postgres:5432/catalog_db"
          }
          env {
            name = "SPRING_DATASOURCE_PASSWORD"
            value_from {
              secret_key_ref {
                name = kubernetes_secret.db_credentials.metadata[0].name
                key  = "password"
              }
            }
          }
          env {
            name  = "SPRING_KAFKA_BOOTSTRAP_SERVERS"
            value = "kafka-service:9092"
          }
          env {
            name  = "SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI"
            value = "http://keycloak:8080/realms/sfa-realm"
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "catalog" {
  metadata {
    name      = "catalog-service"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "catalog-service" }
    port {
      port        = 8082
      target_port = 8082
    }
  }
}

# ============================================
# GATEWAY SERVICE
# ============================================

resource "kubernetes_deployment" "gateway" {
  metadata {
    name      = "gateway-service"
    namespace = kubernetes_namespace.sfa.metadata[0].name
    labels    = { app = "gateway-service" }
  }
  spec {
    replicas = 1
    selector {
      match_labels = { app = "gateway-service" }
    }
    template {
      metadata {
        labels = { app = "gateway-service" }
      }
      spec {
        container {
          name  = "gateway-service"
          image = "gateway-service:latest"
          image_pull_policy = "IfNotPresent"
          port {
            container_port = 8080
          }
          env {
            name  = "SERVICES_CATALOG_URI"
            value = "http://catalog-service:8082"
          }
          env {
            name  = "SERVICES_SFA_BACKEND_URI"
            value = "http://sfa-backend:8081"
          }
          env {
            name  = "SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI"
            value = "http://keycloak:8080/realms/sfa-realm"
          }
        }
      }
    }
  }
}

resource "kubernetes_service" "gateway" {
  metadata {
    name      = "gateway-service"
    namespace = kubernetes_namespace.sfa.metadata[0].name
  }
  spec {
    selector = { app = "gateway-service" }
    port {
      port        = 8080
      target_port = 8080
    }
  }
}


# ============================================
# PORT-FORWARD HELPER
# ============================================

resource "local_file" "port_forward_script" {
  depends_on = [
    kubernetes_deployment.gateway,
    kubernetes_deployment.sfa_backend,
    kubernetes_deployment.catalog,
    kubernetes_deployment.keycloak
  ]

  filename = "${path.module}/port-forward.ps1"
  content  = <<-EOT
# Auto-generated by Terraform
Write-Host "Starting port-forwards..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "kubectl -n ${var.namespace} port-forward svc/keycloak 8080:8080"
Start-Sleep -Seconds 2
Start-Process powershell -ArgumentList "-NoExit", "-Command", "kubectl -n ${var.namespace} port-forward svc/gateway-service 8081:8080"
Start-Sleep -Seconds 2
Start-Process powershell -ArgumentList "-NoExit", "-Command", "kubectl -n ${var.namespace} port-forward svc/sfa-backend 8082:8081"
Start-Sleep -Seconds 2
Start-Process powershell -ArgumentList "-NoExit", "-Command", "kubectl -n ${var.namespace} port-forward svc/catalog-service 8083:8082"
Write-Host "`nAll port-forwards started!" -ForegroundColor Green
Write-Host "Keycloak: http://localhost:8080"
Write-Host "Gateway:  http://localhost:8081"
Write-Host "Backend:  http://localhost:8082"
Write-Host "Catalog:  http://localhost:8083"
EOT
}