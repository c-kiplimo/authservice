-- Insert default roles
INSERT INTO roles (name, description) VALUES
                                          ('USER', 'Regular user'),
                                          ('ADMIN', 'Administrator')
    ON CONFLICT (name) DO NOTHING;

-- Insert default admin user (password: admin123)
INSERT INTO users (email, password, first_name, last_name) VALUES
    ('admin@example.com', '$2a$10$X8zL1L7b6JZ6Z6Z6Z6Z6Z.Z6Z6Z6Z6Z6Z6Z6Z6Z6Z6Z6Z6Z6Z6Z', 'Admin', 'User')
    ON CONFLICT (email) DO NOTHING;

-- Assign admin role to admin user
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.email = 'admin@example.com' AND r.name = 'ADMIN'
    ON CONFLICT DO NOTHING;