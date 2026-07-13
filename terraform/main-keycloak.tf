# ============================================
# KEYCLOAK CONFIGURATION (via provider)
# ============================================

resource "keycloak_realm" "sfa" {
  depends_on = [kubernetes_deployment.keycloak]
  
  realm   = "sfa-realm"
  enabled = true
}

resource "keycloak_openid_client" "mobile" {
  depends_on = [keycloak_realm.sfa]
  
  realm_id                     = keycloak_realm.sfa.id
  client_id                    = "sfa-mobile"
  name                         = "SFA Mobile App"
  access_type                  = "PUBLIC"
  standard_flow_enabled        = true
  direct_access_grants_enabled = true

  valid_redirect_uris = [
    "http://localhost:8081/*",
    "http://localhost:8082/*",
    "http://localhost:8083/*",
    "sfa-mobile://callback"
  ]
}

resource "keycloak_role" "commercial" {
  depends_on = [keycloak_realm.sfa]
  
  realm_id    = keycloak_realm.sfa.id
  name        = "COMMERCIAL"
}

resource "keycloak_role" "manager" {
  depends_on = [keycloak_realm.sfa]
  
  realm_id    = keycloak_realm.sfa.id
  name        = "MANAGER"
}

resource "keycloak_user" "demo" {
  depends_on = [keycloak_realm.sfa]
  
  realm_id       = keycloak_realm.sfa.id
  username       = "demo"
  email          = "demo@sfa.com"
  email_verified = true
  first_name     = "Demo"
  last_name      = "User"
  enabled        = true

  initial_password {
    value     = "CHANGE_ME_DEMO_PASSWORD"
    temporary = false
  }

  lifecycle {
    ignore_changes = [required_actions]
  }
}

resource "keycloak_user_roles" "demo_roles" {
  depends_on = [keycloak_user.demo, keycloak_role.commercial, keycloak_role.manager]
  
  realm_id = keycloak_realm.sfa.id
  user_id  = keycloak_user.demo.id
  role_ids = [
    keycloak_role.commercial.id,
    keycloak_role.manager.id,
  ]
}

# Fix the frontend URL so tokens have the correct issuer
resource "null_resource" "fix_keycloak_frontend_url" {
  depends_on = [keycloak_realm.sfa]

  provisioner "local-exec" {
    command = <<-EOT
      $body = @{client_id="admin-cli";username="admin";password="${var.keycloak_admin_password}";grant_type="password"}
      $at = (Invoke-RestMethod -Uri "http://localhost:8080/realms/master/protocol/openid-connect/token" -Method Post -ContentType "application/x-www-form-urlencoded" -Body $body).access_token
      $realmUpdate = '{"attributes":{"frontendUrl":"http://localhost:8080"}}'
      Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm" -Method Put -Headers @{Authorization="Bearer $at"; "Content-Type"="application/json"} -Body $realmUpdate
      Write-Host "Keycloak frontend URL fixed!"
    EOT
    interpreter = ["PowerShell", "-Command"]
  }
}

# Fix the user — clear required actions and verify email
resource "null_resource" "fix_demo_user" {
  depends_on = [keycloak_user.demo]

  provisioner "local-exec" {
    command = <<-EOT
      $body = @{client_id="admin-cli";username="admin";password="${var.keycloak_admin_password}";grant_type="password"}
      $at = (Invoke-RestMethod -Uri "http://localhost:8080/realms/master/protocol/openid-connect/token" -Method Post -ContentType "application/x-www-form-urlencoded" -Body $body).access_token
      $u = Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/users?username=demo" -Headers @{Authorization="Bearer $at"}
      Invoke-RestMethod -Uri "http://localhost:8080/admin/realms/sfa-realm/users/$($u[0].id)" -Method Put -Headers @{Authorization="Bearer $at"; "Content-Type"="application/json"} -Body '{"requiredActions":[],"emailVerified":true}'
      Write-Host "Demo user fixed!"
    EOT
    interpreter = ["PowerShell", "-Command"]
  }
}