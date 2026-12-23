variable "project_uuid" {
  description = "Coolify project that gets the staging environment."
  type        = string
}

variable "server_uuid" {
  description = "Coolify server that runs staging."
  type        = string
}

variable "gate_users" {
  description = "The shared login as an htpasswd line (user:hash). Changing it also signs everyone out."
  type        = string
  sensitive   = true
}

variable "jwt_secret_key" {
  description = "Key of the staging backend's sign-in tokens, Base64 of at least 32 bytes. Never production's."
  type        = string
  sensitive   = true
}
