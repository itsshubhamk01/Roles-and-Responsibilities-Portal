# GitHub and Render deployment

1. Create a new private GitHub repository, Roles-and-Responsibilities-Portal. Do not reuse the Brand Protection repository. Review branding authorization before public access.
2. From the extracted project root:
   ```bash
   git init
   git add .
   git commit -m "Initial roles and responsibilities portal"
   git branch -M main
   git remote add origin YOUR_NEW_REPOSITORY_URL
   git push -u origin main
   ```
3. GitHub Actions builds the frontend, runs backend tests and exercises a Docker PostgreSQL instance. Resolve failures before deploying.
4. Create or select a dedicated PostgreSQL database named rr_showcase (not a corporate database). Copy its JDBC connection information using the internal address where available. Set SSL options according to provider documentation.
5. In Render, create a Blueprint from the new repository and review the proposed resources and price before confirming. Supply JDBC_DATABASE_URL (jdbc:postgresql://HOST:5432/rr_showcase), DB_USER and DB_PASSWORD when prompted. JWT_SECRET is generated. The application respects PORT and uses /actuator/health/readiness.
6. Check deploy logs, health, all five logins and workflow permissions. Verify the Render URL before publishing it. Free instances can spin down; first requests may take time. A suitable paid always-on instance is needed for reliably warm service; review costs first.
7. Never connect this public instance to real employee records. Set up a separate private deployment using the private configuration from README.md.

## Split static frontend and API
The root Blueprint has two services. Set the backend FRONTEND_ORIGIN to the exact HTTPS frontend origin (no trailing slash); set the static build VITE_API_BASE_URL to the exact HTTPS backend origin. Use an isolated Neon PostgreSQL database named rr_showcase with sslmode=require and configure JDBC_DATABASE_URL, DB_USER and DB_PASSWORD as Render secrets. Do not set private secrets in Vite variables (they are public build-time values). The static sign-in screen opens independently of the API; free-tier cold starts may still delay sign-in. The public account cards are intentionally fictional. Do not enter real company information.
