# Mepe-Kena-CSE-327-Project
This is our Project for CSE-327 Software Engineering Course
Members-Maryam Islam and Abidjan Hossain Iqra
ID-2321421642 and ID-2322440642

## Run the UI preview

Use Node.js 22.12 or later.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev:preview
```

Open `http://localhost:5173` to browse Recipes, Pantry, Cart, Orders, and Profile. The preview uses sample data in the current page and resets it on refresh.

`npm.cmd run dev` (below) uses the real backend instead, so recipes can be added to the cart and ordered.

## Run the full app

Use Java 21. Start the API from the repository root in PowerShell.

```powershell
.\mvnw.cmd spring-boot:run
```

In a second terminal, start the frontend.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev -- --mode app
```

Open `http://localhost:5173/login`. On a fresh database, choose **Create an account**, then sign in with that email and password. Use **Profile** to manage saved addresses and **Pantry** to list ingredients you already have. Open **Recipes**, select the servings for Chicken Curry, and load it into the cart. The cart shows the skipped pantry ingredients separately and recalculates the subtotal when you save quantity changes.

The API uses a local H2 file by default. To use the team's PostgreSQL database, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` before starting the API. Flyway creates the account, pantry, and cart tables on startup.

### Recipe-to-cart integration

The recipe screen can send an authenticated, CSRF-protected `PUT /api/cart/recipe` to replace the user's active cart. Send `recipeName`, `baseServings`, `servings`, and an `ingredients` array. Each ingredient takes `name`, `quantity` at the base serving count, and a normalized `unit` of `g`, `ml`, or `each`. Set `approvedSubstitute` to the replacement ingredient name after the user approves it.

The response contains the saved cart ID, priced items, pantry exclusions, and subtotal in Tk. If any required product is unavailable, the API returns 422 and preserves the current cart. Store availability in the demo comes from the existing sample adapters. The checkout feature will recheck live prices and stock before placing an order.
