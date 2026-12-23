# KisanMitra AI - Smart Mandi & Crop Profit Agent

KisanMitra AI helps a farmer compare where a crop should be sold. For a selected crop, quantity, and starting location, it estimates gross revenue, transport expense, and net profit across Indore, Sehore, Kalapipal, and Dewas mandis.

## The problem

A higher mandi rate is not automatically a better deal. Distance and freight can erase the advantage, and manually comparing multiple rates is slow. Farmers need a simple, mobile-friendly view of the estimated profit after transport—not only the quoted price.

## The solution

The dashboard calculates and ranks the net outcome for every supported mandi, clearly highlights the best option, and gives concise Sell/Hold-oriented advice. The bundled sample data covers Soybean JS 9560, Wheat, Chana, and Garlic.

The market figures are illustrative sample data, not a live price feed. Always confirm the current auction price, crop grade, deductions, loading/unloading charges, and vehicle quote before dispatching a crop.

## Architecture

```text
Tailwind dashboard (static/index.html)
              |
              v
POST /api/kisan/analyze  -->  KisanController
              |                    |
              |                    +--> MandiService
              |                    |    sample rates + route distances + freight/q
              |                    |    gross, transport, net-profit ranking
              |                    |
              |                    +--> OpenAiService
              |                         structured Sell/Hold advice
              |                         demo fallback when no API key exists
              v
Best mandi, comparison table, AI advisor card
```

- `MandiService` contains the 16 crop/mandi sample rates and route-level distance and transport estimates.
- `KisanController` performs money calculations server-side using `BigDecimal`, then sorts the mandis by net profit.
- `OpenAiService` receives a concise summary of those deterministic calculations. It never exposes an API key to the browser.
- With no key, `demo-mode` returns a crop-, route-, and profit-aware structured recommendation, so the UI remains fully usable.

## Run in demo mode

Use JDK 17 or later. No global Maven installation is required.

```powershell
.\mvnw.cmd spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). By default, `OPENAI_API_KEY` resolves to `demo-mode`, which uses the bundled structured advisor response and makes no external AI request.

On macOS or Linux:

```bash
./mvnw spring-boot:run
```

## Run with OpenAI

Set an API key before starting the application:

```powershell
$env:OPENAI_API_KEY = "your-api-key"
.\mvnw.cmd spring-boot:run
```

Optional environment variables:

- `OPENAI_MODEL` — defaults to `gpt-4o-mini`
- `OPENAI_API_URL` — defaults to the Chat Completions endpoint

When the live AI service is unavailable, the API still returns the computed mandi comparison and a safe advisor fallback instead of failing the request.

## API

`POST /api/kisan/analyze`

```json
{
  "crop": "Wheat",
  "quantityQuintals": 100,
  "location": "Kalapipal",
  "question": "Is the extra distance worth it?"
}
```

The response includes `mandis` (sorted by `netProfit`), `bestMandi`, and `advisor`. Each mandi row includes the rate per quintal, distance, transport cost per quintal, gross revenue, total transport cost, and net profit.

Supported crops: `Soybean JS 9560`, `Wheat`, `Chana`, `Garlic`.

Supported origin locations and mandis: `Indore`, `Sehore`, `Kalapipal`, `Dewas`.
