-- Usuarios com roles (JdbcUserDetailsManager) - autenticacao via HTTP Basic
-- admin / admin123   -> ROLE_ADMIN
-- manut / manut123   -> ROLE_MANUTENCAO
-- Senhas em BCrypt (PasswordEncoder delegante)
INSERT INTO users (username, password, enabled) VALUES ('admin', '{bcrypt}$2a$10$TrhP.jn9TpHICMrFgF2Y6.5xohGAKO3WrH5CrM8XRpUIksw3DJvpW', TRUE);
INSERT INTO authorities (username, authority) VALUES ('admin', 'ROLE_ADMIN');

INSERT INTO users (username, password, enabled) VALUES ('manut', '{bcrypt}$2a$10$aYWJeIB8.iimbx1kwjf3v.BmT8HXX3XYTWlCPYxNwiB5k0096bnxG', TRUE);
INSERT INTO authorities (username, authority) VALUES ('manut', 'ROLE_MANUTENCAO');

-- Usuarios do sistema generico (tabela "usuarios" do enunciado) - usados no POST /login
INSERT INTO usuarios (username, senha) VALUES ('joao', 'joao123');
INSERT INTO usuarios (username, senha) VALUES ('maria', 'maria123');
