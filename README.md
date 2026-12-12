# Mepe-Kena-CSE-327-Project
This is our Project for CSE-327 Software Engineering Course
Members-Maryam Islam and Abidjan Hossain Iqra
ID-2321421642 and ID-2322440642

## Run the account screens

Use Java 21 and Node.js 22.12 or later. Start the API from the repository root in PowerShell.

```powershell
.\mvnw.cmd spring-boot:run
```

In a second terminal, start the frontend.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open `http://localhost:5173/login`. On a fresh database, choose **Create an account**, then sign in with that email and password.

The API uses a local H2 file by default. To use the team's PostgreSQL database, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` before starting the API. Flyway creates the account tables on startup.
