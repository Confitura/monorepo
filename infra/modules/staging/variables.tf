variable "project_uuid" {
  description = "Coolify project that gets the staging environment."
  type        = string
}

variable "server_uuid" {
  description = "Coolify server that runs staging."
  type        = string
}

variable "gate_users" {
  description = "The shared login as `htpasswd -nB <user>` prints it. Changing it also signs everyone out."
  type        = string
  sensitive   = true

  validation {
    # The gate's cookie follows from this value, so one that can be guessed would let anyone in.
    condition     = can(regex("^[^:#\\s]+:\\$2y\\$\\d{2}\\$[./A-Za-z0-9]{53}\\n*$", var.gate_users))
    error_message = "The staging login (GATE_USERS) must be the one line that `htpasswd -nB <user>` prints."
  }
}

variable "jwt_secret_key" {
  description = "Key of the staging backend's sign-in tokens, Base64 of at least 32 bytes. Never production's."
  type        = string
  sensitive   = true

  validation {
    # No newline at the end: Coolify trims it, so production's key could pass as a different one.
    condition     = can(regex("^[A-Za-z0-9+/]{43,}={0,2}$", var.jwt_secret_key))
    error_message = "Staging's APP_JWT_SECRETKEY must be Base64 of at least 32 bytes, as `openssl rand -base64 32` prints."
  }
}
