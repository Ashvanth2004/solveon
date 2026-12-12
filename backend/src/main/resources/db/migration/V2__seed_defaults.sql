-- Seed default roles and core technical categories & tags

INSERT INTO roles (name, description) VALUES
    ('ROLE_USER', 'Standard community solver and problem author'),
    ('ROLE_ADMIN', 'Platform administrator with moderation capabilities');

INSERT INTO categories (name, slug, description, icon, color) VALUES
    ('Backend & APIs', 'backend-apis', 'Spring Boot, REST, GraphQL, microservices, and server architecture', 'Server', 'indigo'),
    ('Frontend & UI', 'frontend-ui', 'React, TypeScript, CSS, state management, and web performance', 'Layout', 'blue'),
    ('Databases & SQL', 'databases-sql', 'PostgreSQL, query optimization, indexing, migrations, and data modeling', 'Database', 'purple'),
    ('Algorithms & DS', 'algorithms-ds', 'Data structures, dynamic programming, graph theory, and complexity', 'Cpu', 'cyan'),
    ('DevOps & Cloud', 'devops-cloud', 'Docker, CI/CD, Linux, networking, and container deployments', 'Cloud', 'emerald'),
    ('Security & Auth', 'security-auth', 'JWT, OAuth2, cryptography, CORS, and secure coding practices', 'Shield', 'amber'),
    ('System Design', 'system-design', 'Distributed systems, real-time messaging, caching, and scalability', 'Network', 'violet'),
    ('Debugging & Perf', 'debugging-perf', 'Memory leaks, profiling, race conditions, and troubleshooting', 'Bug', 'rose');

INSERT INTO tags (name, slug) VALUES
    ('java', 'java'),
    ('spring-boot', 'spring-boot'),
    ('react', 'react'),
    ('typescript', 'typescript'),
    ('postgresql', 'postgresql'),
    ('websocket', 'websocket'),
    ('security', 'security'),
    ('docker', 'docker'),
    ('algorithms', 'algorithms'),
    ('performance', 'performance'),
    ('tailwind', 'tailwind'),
    ('jpa', 'jpa');
