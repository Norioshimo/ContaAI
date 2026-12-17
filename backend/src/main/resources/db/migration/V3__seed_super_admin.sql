-- Email: superadmin@contaai.local. La contraseña inicial está documentada en backend/README.md.
INSERT INTO app_user (name, email, password_hash, role, must_change_password)
VALUES ('Super Admin', 'superadmin@contaai.local', '$2a$10$h9a6Pvs6GvNg6E1KW9AqVuWztPe1PMMbaKvvAHpZMhhG.6UtKEjyi', 'SUPER_ADMIN', true);
