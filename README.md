# Humanitarian Aid Management System (HAMS)

HAMS is my project for the Advanced Software Engineering course (ICTS 6302)
at the Islamic University of Gaza. It covers two tasks in aid distribution:
registering beneficiaries and recording the assistance they receive.

The Beneficiary Service manages beneficiary records. The Distribution Service
manages aid records. Before saving a distribution, it checks the beneficiary
ID by calling the Beneficiary Service. Each service uses its own MySQL database.

## Run locally

Start Docker Desktop. In PowerShell, open the folder containing `compose.yaml`.
On the first run, copy `.env.example` to `.env` and replace the three password
placeholders with local passwords.

```powershell
Copy-Item .env.example .env
docker compose up -d --build mysql discovery-server config-server
docker compose logs --tail=30 mysql
```

Wait for MySQL to report `ready for connections` on port `3306`. Then open
`http://localhost:18888/hams-distribution-service/default` and check that
Config Server returns port `8082` for the Distribution Service.

```powershell
docker compose up -d --build beneficiary-service distribution-service api-gateway
docker compose ps
```

## Try the API

The API Gateway is available at `http://localhost:18080`. The database
initialization script adds sample records, so you can start with these requests:

| Request | Expected record |
| --- | --- |
| `GET /api/beneficiaries/1` | `BEN-001` |
| `GET /api/distributions/1` | `DST-001` |

To create a distribution, send a `POST` request to `/api/distributions` with
the following JSON. Use a fresh `distributionCode` each time.

```json
{
  "distributionCode": "DST-README-001",
  "beneficiaryId": 1,
  "programId": 1,
  "assistanceType": "FOOD",
  "quantity": 2,
  "unit": "FOOD_PACKAGE",
  "distributionDate": "2026-12-13"
}
```

The response returns the new distribution ID. Use it in
`GET /api/distributions/{id}` to read the saved record. If you send a
beneficiary ID that does not exist, the service returns `404 Not Found`.

## Service discovery

The Eureka dashboard is at `http://localhost:18762/`. If the gateway returns
`503` just after startup, check that the Beneficiary and Distribution services
are registered as `UP`, then run `docker compose restart api-gateway`.

Use `docker compose down` to stop the project and keep its database volume.