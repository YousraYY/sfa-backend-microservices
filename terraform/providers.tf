terraform {
  required_providers {
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.30"
    }
    keycloak = {
      source  = "mrparkers/keycloak"
      version = "~> 4.4"
    }
    postgresql = {
      source  = "cyrilgdn/postgresql"
      version = "~> 1.22"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }
}

# Kubernetes provider — connects to Minikube
provider "kubernetes" {
  config_path = "~/.kube/config"
}

# Keycloak provider — connects to Keycloak in the cluster
provider "keycloak" {
  client_id = "admin-cli"
  username  = "admin"
  password  = var.keycloak_admin_password
  url       = "http://localhost:8080"
  tls_insecure_skip_verify = true
  initial_login = false
}

# PostgreSQL provider — creates databases
provider "postgresql" {
  host     = "localhost"
  port     = 5432
  username = "postgres"
  password = var.postgres_password
  sslmode  = "disable"
  superuser = false
}