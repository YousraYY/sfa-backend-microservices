# SFA Backend — Microservices Platform

**Sales Force Automation | ENSAM Casablanca — PFA 2026**
*Cybersécurité & Cloud Computing*

## Overview

Backend for a mobile Sales Force Automation application, built during a PFA internship at ADAPTIVE IT. Designed as a **microservices architecture** with event-driven communication via Apache Kafka, deployed on **Kubernetes** and provisioned with **Terraform** (Infrastructure-as-Code).

Started as a Spring Boot monolith and was migrated to three independent services during the project.

### What it does

- Sales agents manage clients, create orders, and log visits — **even offline**, with sync on reconnect
- Managers monitor team activity via a real-time dashboard
- A security audit trail logs authentication and access events
- All inter-service and client communication is secured with JWT tokens validated against Keycloak

---

## Architecture

```
                    ┌─────────────────┐
                    │   API Gateway   │  Port 8080 (internal)
                    │  (Spring Cloud) │
                    └────────┬────────┘
                             │
              ┌──────────────┼──────────────┐
              ▼              ▼              ▼
    ┌─────────────┐  ┌─────────────┐  ┌─────────────┐
    │ catalog-    │  │ sfa-backend │  │  Keycloak   │
    │ service     │  │ (main API)  │  │   (IAM)     │
    │ Port 8082   │  │ Port 8081   │  │             │
    └──────┬──────┘  └──────┬──────┘  └─────────────┘
           │                │
           │    ┌───────────┘
           │    │
           ▼    ▼
    ┌─────────────┐     ┌─────────────┐
    │ PostgreSQL  │     │   Kafka     │
    │ (2 DBs)     │     │  (Events)   │
    └─────────────┘     └─────────────┘
```

> **Note on ports:** the ports above are the services' *internal* Kubernetes ports. When accessing everything from your host machine via `port-forward.ps1`, the local ports differ (Keycloak already occupies local 8080), so the script maps: Keycloak → `8080`, gateway-service → `8081`, sfa-backend → `8082`, catalog-service → `8083`. Use the forwarded ports in the Quick Start commands below.

### Microservices

| Service | Internal port | Database | Responsibility |
|---|---|---|---|
| **gateway-service** | 8080 | — | Single entry point, JWT validation, routing |
| **sfa-backend** | 8081 | `sfa_db` | Orders, clients, visits, sync, security |
| **catalog-service** | 8082 | `catalog_db` | Products, stock, categories |

### Event-driven flow

```
Order created (sfa-backend)
    → Kafka topic "orders.uploaded"
    → catalog-service consumes (consumer group: catalog-group)
    → Stock deducted asynchronously
```

`sfa-backend` publishes via `OrderEventProducer` (`kafkaTemplate.send("orders.uploaded", orderId, orderJson)`); `catalog-service`'s `OrderEventConsumer` listens (`groupId = "catalog-group"`) and applies the stock deduction. The topic is auto-created on first publish (`KAFKA_AUTO_CREATE_TOPICS_ENABLE` defaults to `true`), so no manual topic setup is required.

---

## Security features

| Feature | Implementation |
|---|---|
| Authentication | JWT via Keycloak (OAuth2/OIDC) |
| Authorization | Role-based (COMMERCIAL / MANAGER) |
| Rate limiting | 60 req/min per IP |
| Brute-force protection | 5 attempts → progressive lockout |
| Password policy | 8+ chars, upper/lowercase, digit, special character |
| Audit trail | Login, access-denied, and rate-limit events logged to DB |
| Threat assessment | LOW / MEDIUM / HIGH based on 24h incident count |
| Offline token support | 30-day refresh tokens for disconnected work |
| Secret management | Kubernetes Secrets / environment variables; local `.tfvars`, `k8s/01-secrets.yaml` and `.env` are gitignored; example files are committed instead |

---

## Key features

- **Offline-first** — orders and visits sync automatically once connectivity returns
- **Kafka event streaming** — asynchronous stock deduction on order creation
- **RFM segmentation** — VIP / FIDÈLE / RÉGULIER / OCCASIONNEL / INACTIF
- **Levenshtein dedup** — fuzzy client name matching to catch duplicates
- **Security dashboard** — real-time threat monitoring for managers
- **Swagger/OpenAPI** — interactive API documentation

---

## Tech stack

| Layer | Technology |
|---|---|
| Identity | Keycloak 25.x (OAuth2 / OIDC) |
| Backend | Java 17, Spring Boot 3.5, Spring Security 6 |
| Database | PostgreSQL 15 (one database per service) |
| Messaging | Apache Kafka 7.5 (Confluent) |
| Gateway | Spring Cloud Gateway |
| Containerization | Docker, Docker Compose |
| Orchestration | Kubernetes (Minikube) |
| Infrastructure-as-Code | Terraform (Kubernetes + Keycloak + PostgreSQL providers) |
| Documentation | SpringDoc OpenAPI (Swagger UI) |

---

## Quick start

### Prerequisites

- Java 17+, Maven 3.9+, Docker Desktop
- Minikube, kubectl, Terraform CLI

### Local development (single service, no Kubernetes)

```bash
# Start PostgreSQL
docker-compose up -d

# Run backend
cd sfa-backend
./mvnw spring-boot:run
```

### Full Kubernetes deployment

```bash
# 1. Create terraform.tfvars (gitignored — never commit this file)
cat > terraform/terraform.tfvars << 'EOF'
postgres_password = "<choose-your-own-password>"
keycloak_admin_password = "<choose-your-own-password>"
demo_user_password = "<choose-your-own-password>"
EOF

# 2. Start Minikube & deploy
minikube start --cpus=4 --memory=7g --driver=docker
cd terraform
terraform init
terraform apply

# 3. Port-forward for local access
./port-forward.ps1
```

> **Secrets:** copy `terraform/terraform.tfvars.example` to `terraform/terraform.tfvars` (gitignored), then set `KEYCLOAK_ADMIN_PASSWORD` and `SFA_DEMO_PASSWORD` in your environment before running `start-all.ps1`. Never commit the real values or `k8s/01-secrets.yaml`.

### Test the flow

```powershell
# Get a JWT (Keycloak, forwarded to local 8080)
$t = (Invoke-RestMethod -Uri "http://localhost:8080/realms/sfa-realm/protocol/openid-connect/token" `
  -Method Post -ContentType "application/x-www-form-urlencoded" `
  -Body "client_id=sfa-mobile&username=demo&password=$env:SFA_DEMO_PASSWORD&grant_type=password").access_token

# Call the API through the Gateway (forwarded to local 8081)
Invoke-RestMethod -Uri "http://localhost:8081/api/catalog/products" `
  -Headers @{Authorization="Bearer $t"}
```

### Test user (configured locally)

| Username | Password | Roles |
|---|---|---|
| `demo` | value of `SFA_DEMO_PASSWORD` | COMMERCIAL, MANAGER |

---

## API documentation

| Resource | URL |
|---|---|
| Swagger UI | `http://localhost:8083/swagger-ui/index.html` |
| OpenAPI JSON | `http://localhost:8083/v3/api-docs` |
| Security dashboard | `http://localhost:8083/dashboard.html` |

> Ports above assume `catalog-service` accessed via its forwarded local port (8083) per `port-forward.ps1`. Adjust if you're hitting a service directly instead of through the Gateway.

---

## Project structure

```
sfa-backend-microservices/
├── sfa-backend/           # main service — orders, clients, visits, sync, security
├── catalog-service/       # product catalog + Kafka consumer
├── gateway-service/       # API Gateway — routing + JWT validation
├── k8s/                   # Kubernetes YAML manifests
├── terraform/             # Infrastructure-as-Code
│   ├── main-infra.tf      # K8s resources (pods, services, databases)
│   ├── main-keycloak.tf   # Keycloak config (realm, users, roles)
│   ├── providers.tf       # provider configuration
│   ├── variables.tf       # configurable values (no real secrets committed)
│   └── outputs.tf         # deployment outputs
├── docker-compose.yml     # local development
└── README.md
```

---

## Key achievements

- **Monolith → microservices** — extracted `catalog-service` into its own deployable unit with an independent database
- **Event-driven** — Kafka decouples order creation from stock management
- **Database per service** — each microservice owns its data, no shared schema
- **Stateless auth** — JWT validated locally via Keycloak's public key, no network call per request
- **Infrastructure-as-Code** — full stack reproducible with `terraform apply`, including documented workarounds for Keycloak provider bugs (frontend URL, required-actions handling)
- **Cloud-native** — Kubernetes deployment with per-service scaling potential

---

## Author

**Sael Yousra** — ENSAM Casablanca
*Cybersécurité & Cloud Computing — PFA 2026*
