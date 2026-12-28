output "application_uuids" {
  description = "Coolify UUIDs of the staging applications."
  value = {
    webpage   = module.webpage.uuid
    admin_app = module.admin_app.uuid
    backend   = module.backend.uuid
  }
}
