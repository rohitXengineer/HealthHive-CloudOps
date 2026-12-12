# HealthHive | Private records prototype

The root Dockerfile serves React and Spring Boot on the same origin. PostgreSQL stores records. Flyway applies migrations. One operator account uses a BCrypt hash supplied at deployment. Authentication uses an HTTP-only session cookie, CSRF tokens and a 20-minute idle timeout. A revision check rejects stale updates and deletes.

Use **synthetic records only**. This prototype lacks individual staff provisioning, audit and retention controls, tested recovery procedures and a clinical privacy review. Do not send real patient information to this service.

For local development export ADMIN_EMAIL, ADMIN_BCRYPT and DB_PASSWORD in the process environment and run docker compose -f compose.full.yml up --build. Supply a 60-character BCrypt hash, never plaintext. Single-quote dollar signs. The stack binds to 127.0.0.1:8085. The local override disables secure cookies for loopback HTTP only.

The Render blueprint expects a dedicated PostgreSQL JDBC_URL, DB_USER, DB_PASSWORD, ADMIN_EMAIL and ADMIN_BCRYPT. Provide the database URL in jdbc:postgresql://host:5432/dbname format with appropriate TLS verification. Use HTTPS for the public endpoint. The GitHub Pages build remains a separate fictional demo.

## Legacy frontend deployment

Vite builds static assets, Nginx serves them on port 3000, and Docker Compose manages restart behavior, log rotation and HTTP health checks. The Spring backend is a separate project. Compose runs only the frontend.

## Local smoke test

Run from the root in Bash with Docker Compose v2 and synthetic data.

~~~sh
docker build -t healthhive:local frontend
export HEALTHHIVE_IMAGE=healthhive:local
docker compose up -d --wait --wait-timeout 120
curl -fsS http://localhost:3000/ | grep 'id="root"'
docker compose ps
docker compose down
~~~

## Release and rollback

The publishing workflow builds from frontend and publishes latest and commit SHA tags to Docker Hub. Configure the Docker Hub account and token in Actions secrets. Set RELEASE_SHA to a verified published commit and PREVIOUS_SHA to the last known working commit. Use the publishing account for DOCKERHUB_USERNAME.

~~~sh
export HEALTHHIVE_IMAGE="$DOCKERHUB_USERNAME/healthhive-cloudops-frontend:$RELEASE_SHA"
docker compose pull && docker compose up -d --wait --wait-timeout 120
docker compose logs --tail 50 healthhive-frontend
~~~

Verify the home page, a refreshed deep link and asset requests. Healthy Nginx alone cannot verify JavaScript or backend connectivity. If checks fail, restore the previous version.

~~~sh
export HEALTHHIVE_IMAGE="$DOCKERHUB_USERNAME/healthhive-cloudops-frontend:$PREVIOUS_SHA"
docker compose up -d --wait --wait-timeout 120
curl -fsS http://localhost:3000/ | grep 'id="root"'
~~~

Expect brief downtime on a single host. Review the Ansible inventory, ports and image names before targeting infrastructure.
