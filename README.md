# Humanitarian Aid Management System (HAMS)

HAMS is my Advanced Software Engineering (ICTS 6302) project at the Islamic University of Gaza. Staff use it to register beneficiaries, manage programs, plan and record deliveries, and review reports and data quality issues.

## Run with Docker Desktop

Open PowerShell in the repository and run the following once to generate local credentials.

```powershell
if (!(Test-Path .env)) {
    Get-Content .env.example | ForEach-Object {
        $key = ($_ -split '=', 2)[0]
        $value = [Guid]::NewGuid().ToString('N')
        "$key=$value"
    } | Set-Content -Encoding ascii .env
}
docker compose up -d --build
docker compose ps
```

The project uses a named MySQL volume. A fresh volume receives the demo records and an account for each service. Keep the same local credentials when restarting the project.

## Try the staff portal

Open [Staff sign-in](http://localhost:18080/staff/login.html). Sign in as `admin` with the value of `HAMS_BOOTSTRAP_ADMIN_PASSWORD` in your local environment file. This credential initializes the account on the first run. From the dashboard, create staff accounts with the Registration officer, Distribution officer, and Monitoring officer roles.

- Open **Manage beneficiaries** and look up `BEN-001`.
- Open **Record and view distributions** and look up the assistance history for beneficiary `1`.
- Open **View distribution reports**. Select September 1 through October 31, 2026 and program `PRG-001`, then run the report and download its CSV.
- In **Data quality review**, scan the same period and open an issue to save a follow-up note.

[Eureka](http://localhost:18762/) shows the registered services. [Config Server](http://localhost:18888/hams-reporting-service/default) exposes the reporting service configuration. The Gateway routes staff traffic to Identity. Identity enforces staff roles and forwards requests to the relevant service. Reporting reads distribution counts over HTTP and stores quality reviews in its own MySQL schema.

Run `docker compose down` to stop the deployment and keep its database volume. Use `--env-file .env.expansion` with Compose commands if you chose that local file name.
