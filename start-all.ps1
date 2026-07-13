# 1. Start Minikube
minikube start --cpus=4 --memory=7g --driver=docker

# 2. Build images
& minikube docker-env --shell powershell | Invoke-Expression
cd C:\Users\pcyou\projects\sfa-backend-microservices\sfa-backend\sfa-backend
docker build -t sfa-backend:latest .
cd C:\Users\pcyou\projects\sfa-backend-microservices\catalog-service
docker build -t catalog-service:latest .
cd C:\Users\pcyou\projects\sfa-backend-microservices\gateway-service
docker build -t gateway-service:latest .

# 3. Deploy with Terraform
cd C:\Users\pcyou\Desktop\skibidensam\PFA\myproject\terraform
terraform apply -auto-approve

# 4. Port-forward Keycloak for Terraform to configure
kubectl -n sfa port-forward svc/keycloak 8080:8080 &
Start-Sleep -Seconds 5

# 5. Apply Keycloak config
terraform apply -auto-approve

# 6. Port-forward everything
.\port-forward.ps1

Write-Host "`n✅ All services ready!"
Write-Host "Login: demo / CHANGE_ME_DEMO_PASSWORD"
Write-Host "Gateway: http://localhost:8081"