# SFA Platform — Complete Startup Script

$repoRoot = $PSScriptRoot
$keycloakAdminPassword = $env:KEYCLOAK_ADMIN_PASSWORD
$demoPassword = $env:SFA_DEMO_PASSWORD
if (-not $keycloakAdminPassword) { throw 'Set KEYCLOAK_ADMIN_PASSWORD before running this script.' }
if (-not $demoPassword) { throw 'Set SFA_DEMO_PASSWORD before running this script.' }

Write-Host "  SFA Platform — Starting All Services" -ForegroundColor Cyan


# 1. Start Minikube
Write-Host "`n[1/6] Starting Minikube..." -ForegroundColor Yellow
minikube start --cpus=4 --memory=7g --driver=docker

# 2. Build images
Write-Host "`n[2/6] Building Docker images..." -ForegroundColor Yellow
& minikube docker-env --shell powershell | Invoke-Expression

Set-Location (Join-Path $repoRoot 'sfa-backend\sfa-backend')
docker build -t sfa-backend:latest .

Set-Location (Join-Path $repoRoot 'catalog-service')
docker build -t catalog-service:latest .

Set-Location (Join-Path $repoRoot 'gateway-service')
docker build -t gateway-service:latest .

# 3. Deploy infrastructure (K8s resources only)
Write-Host "`n[3/6] Deploying infrastructure with Terraform..." -ForegroundColor Yellow
Set-Location (Join-Path $repoRoot 'terraform')

# Comment out Keycloak provider for first pass
(Get-Content providers.tf) -replace 'provider "keycloak"', '# provider "keycloak"' | Set-Content providers.tf
Move-Item main-keycloak.tf main-keycloak.tf.bak -Force -ErrorAction SilentlyContinue

terraform init -upgrade
terraform apply -auto-approve

# 4. Wait for Keycloak
Write-Host "`n[4/6] Waiting for Keycloak..." -ForegroundColor Yellow
kubectl -n sfa wait --for=condition=ready pod -l app=keycloak --timeout=180s

# 5. Port-forward Keycloak + configure
Write-Host "`n[5/6] Configuring Keycloak..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "kubectl -n sfa port-forward svc/keycloak 8080:8080"
Start-Sleep -Seconds 15

# Restore Keycloak provider and config
Move-Item main-keycloak.tf.bak main-keycloak.tf -Force
(Get-Content providers.tf) -replace '# provider "keycloak"', 'provider "keycloak"' | Set-Content providers.tf

# Configure Keycloak (realm, client, users, roles)
$body = @{client_id="admin-cli";username="admin";password=$keycloakAdminPassword;grant_type="password"}
$at = (Invoke-RestMethod -Uri "http://localhost:8080/realms/master/protocol/openid-connect/token" -Method Post -ContentType "application/x-www-form-urlencoded" -Body $body).access_token

Invoke-RestMethod -Uri "http://localhost:8080/admin/realms" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body '{"realm":"sfa-realm","enabled":true}' 2>$null
$client = @{clientId="sfa-mobile";enabled=$true;publicClient=$true;directAccessGrantsEnabled=$true;standardFlowEnabled=$true;redirectUris=@("http://localhost:8081/*","sfa-mobile://callback")} | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/clients" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body $client 2>$null
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/roles" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body '{"name":"COMMERCIAL"}' 2>$null
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/roles" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body '{"name":"MANAGER"}' 2>$null
$user = @{username="demo";email="demo@sfa.com";emailVerified=$true;enabled=$true;firstName="Demo";lastName="User";requiredActions=@();credentials=@(@{type="password";value=$demoPassword;temporary=$false})} | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/users" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body $user 2>$null
$demoUser = Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/users?username=demo" -Headers @{Authorization="Bearer $at"}
$demoId = $demoUser[0].id
$roles = Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/roles" -Headers @{Authorization="Bearer $at"}
$commercial = $roles | Where-Object { $_.name -eq "COMMERCIAL" }
$manager = $roles | Where-Object { $_.name -eq "MANAGER" }
$roleMapping = @(@{id=$commercial.id;name="COMMERCIAL"}, @{id=$manager.id;name="MANAGER"}) | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/users/$demoId/role-mappings/realm" -Method Post -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body $roleMapping 2>$null
Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm" -Method Put -Headers @{Authorization="Bearer $at"} -ContentType "application/json" -Body '{"attributes":{"frontendUrl":"http://localhost:8080"}}' 2>$null

# Fix env vars for all services
kubectl -n sfa set env deployment/sfa-backend SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI="http://localhost:8080/realms/sfa-realm"
kubectl -n sfa set env deployment/sfa-backend SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI="http://keycloak:8080/realms/sfa-realm/protocol/openid-connect/certs"
kubectl -n sfa set env deployment/catalog-service SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI="http://localhost:8080/realms/sfa-realm"
kubectl -n sfa set env deployment/catalog-service SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI="http://keycloak:8080/realms/sfa-realm/protocol/openid-connect/certs"

Write-Host "Keycloak configured!" -ForegroundColor Green

# 6. Enable Ingress
Write-Host "`n[6/6] Enabling Ingress..." -ForegroundColor Yellow
minikube addons enable ingress 2>$null
kubectl apply -f (Join-Path $repoRoot 'k8s\08-ingress.yaml')

# Done

Write-Host "  ALL SERVICES READY!" -ForegroundColor Green

Write-Host ""
Write-Host "Start port-forwards:" -ForegroundColor Cyan
Write-Host "  Terminal 1: kubectl -n sfa port-forward svc/keycloak 8080:8080" -ForegroundColor White
Write-Host "  Terminal 2: kubectl port-forward -n ingress-nginx svc/ingress-nginx-controller 9090:80" -ForegroundColor White
Write-Host ""
Write-Host "Test:" -ForegroundColor Cyan
Write-Host '  $t = (Invoke-RestMethod -Uri "http://localhost:8080/realms/sfa-realm/protocol/openid-connect/token" -Method Post -ContentType "application/x-www-form-urlencoded" -Body "client_id=sfa-mobile&username=demo&password=<SFA_DEMO_PASSWORD>&grant_type=password").access_token' -ForegroundColor White
Write-Host '  Invoke-RestMethod -Uri "http://localhost:9090/api/catalog/products" -Headers @{Authorization="Bearer $t"}' -ForegroundColor White
Write-Host ""
Write-Host "Login: demo / <SFA_DEMO_PASSWORD>" -ForegroundColor Green
Write-Host "API via Ingress: http://localhost:9090" -ForegroundColor Green