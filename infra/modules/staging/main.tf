# One shared staging site, running the images tagged `staging`. See "Staging" in infra/README.md.

locals {
  hosts = {
    webpage   = "staging.confitura.pl"
    admin_app = "staging-app.confitura.pl"
    api       = "staging-api.confitura.pl"
  }
  urls = { for app, host in local.hosts : app => "https://${host}" }

  # What the three applications share. They get no address of their own: the internet reaches them only through the gate.
  app = {
    project_uuid              = var.project_uuid
    server_uuid               = var.server_uuid
    environment_name          = coolify_environment.this.name
    destination_uuid          = coolify_destination.this.uuid
    docker_registry_image_tag = "staging"
    domains                   = ""
    autogenerate_domain       = false
    # The images may not exist yet, and starting a container needs a Coolify token with the deploy ability.
    instant_deploy = false
  }

  # The webpage's data files, on its own host. It fetches them while rendering and in the browser.
  feed = "/api/resources/edition-2026/"

  gate_conf = templatefile("${path.module}/gate.conf.tftpl", merge(local.hosts, {
    # Follows from the login, so there is no second secret, and a new password ends old sessions.
    cookie = substr(sha256(var.gate_users), 0, 32)
  }))
}

resource "coolify_environment" "this" {
  name         = "staging"
  project_uuid = var.project_uuid
}

# A Docker network of its own, so that nothing on staging can connect to production's database.
resource "coolify_destination" "this" {
  name        = "staging"
  network     = "staging"
  server_uuid = var.server_uuid
}

resource "coolify_database_postgresql" "this" {
  name             = "staging database"
  project_uuid     = var.project_uuid
  server_uuid      = var.server_uuid
  environment_name = coolify_environment.this.name
  destination_uuid = coolify_destination.this.uuid
  image            = "postgres:16.10"
  # The backend wipes this database on every start and refuses one without "staging" in its name.
  postgres_db   = "jelatyna_staging"
  postgres_user = "jelatyna"
  # No postgres_password: Coolify generates it.
  instant_deploy = false
}

module "webpage" {
  source = "../coolify-app"

  app = merge(local.app, {
    name                   = "staging webpage"
    docker_image           = "ghcr.io/confitura/confitura-webpage"
    ports_exposes          = "80"
    custom_network_aliases = "staging-webpage"
  })

  env_vars = {
    NUXT_PUBLIC_API_SERVER     = { value = local.feed }
    NUXT_PUBLIC_ARCHIVE_SERVER = { value = local.feed }
    # Serves the feed on the webpage's host, straight from the backend. Its fetches while rendering have no cookie for the gate.
    NUXT_NITRO_ROUTE_RULES        = { value = jsonencode({ "/api/resources/**" = { proxy = { to = "http://staging-backend:8080/**" } } }) }
    NUXT_PUBLIC_FILE_SERVER       = { value = local.urls.webpage }
    NUXT_PUBLIC_APP_URL           = { value = local.urls.admin_app }
    NUXT_SITE_URL                 = { value = local.urls.webpage }
    NUXT_PUBLIC_PLAUSIBLE_ENABLED = { value = "false" }
  }
}

# Its addresses are baked into the image; see "Staging" in infra/README.md.
module "admin_app" {
  source = "../coolify-app"

  app = merge(local.app, {
    name                   = "staging admin app"
    docker_image           = "ghcr.io/confitura/confitura-admin-app"
    ports_exposes          = "80"
    custom_network_aliases = "staging-admin-app"
  })
}

module "backend" {
  source = "../coolify-app"

  app = merge(local.app, {
    name                   = "staging backend"
    docker_image           = "ghcr.io/confitura/confitura-backend"
    ports_exposes          = "8080"
    custom_network_aliases = "staging-backend"
  })

  env_vars = {
    SPRING_PROFILES_ACTIVE     = { value = "staging" }
    SPRING_DATASOURCE_URL      = { value = "jdbc:postgresql://${coolify_database_postgresql.this.uuid}:5432/${coolify_database_postgresql.this.postgres_db}" }
    SPRING_DATASOURCE_USERNAME = { value = coolify_database_postgresql.this.postgres_user }
    APP_CORS_ORIGINS           = { value = local.urls.admin_app }
    # Without a host, so an image loads from the page's own host, where the visitor is past the gate.
    RESOURCES_RESOURCES_BASE_URL           = { value = "/api" }
    SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE = { value = "3MB" }
  }

  secret_env_vars = {
    SPRING_DATASOURCE_PASSWORD = coolify_database_postgresql.this.postgres_password
    APP_JWT_SECRETKEY          = var.jwt_secret_key
  }
}

# A Compose service, because the provider refuses the shell characters this command needs on an application.
resource "coolify_service" "gate" {
  name             = "staging gate"
  project_uuid     = var.project_uuid
  server_uuid      = var.server_uuid
  environment_name = coolify_environment.this.name
  destination_uuid = coolify_destination.this.uuid
  urls             = [{ name = "gate", url = join(",", values(local.urls)) }]
  instant_deploy   = false

  # Puts the gate on the applications' network too; a service otherwise gets only its own.
  connect_to_docker_network = true

  # The provider cannot mount a file, so the command writes both. Base64 needs no quoting.
  docker_compose_raw = <<-EOT
    services:
      gate:
        image: nginx:stable-alpine
        command:
          - sh
          - -ec
          - |
            echo ${base64encode(var.gate_users)} | base64 -d > /etc/nginx/htpasswd
            echo ${base64encode(local.gate_conf)} | base64 -d > /etc/nginx/nginx.conf
            exec nginx
  EOT
}
