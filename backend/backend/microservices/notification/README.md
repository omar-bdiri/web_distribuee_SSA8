# notification microservice

Python / FastAPI microservice, **no database**, with Swagger documentation generated automatically.
It exposes one endpoint for now; the notification logic is a TODO for students (see [TODO.md](TODO.md)).

## Run
```bash
cd chemin\vers\notification

# 1. Créer et activer l'environnement virtuel (une seule fois)
python -m venv venv
.\venv\Scripts\Activate.ps1

# 2. Installer les dépendances
python -m pip install -r requirements.txt

# 3. Lancer le microservice
python -m app.main
```
- API: http://localhost:8084/api/notifications/hello
- Swagger UI: http://localhost:8084/swagger-ui
- OpenAPI JSON: http://localhost:8084/v3/api-docs
- ReDoc: http://localhost:8084/redoc

Port `8084` by default (candidat = 8081, job = 8082, meeting = 8083). Second instance in PowerShell: `$env:PORT=8094; python -m app.main`.

## Eureka
The service registers itself as `NOTIFICATION` at start-up and leaves the registry when it stops (`app/eureka.py`).

| Variable | Default |
|---|---|
| `PORT` | 8084 |
| `INSTANCE_HOST` | localhost |
| `EUREKA_SERVER` | http://localhost:8761/eureka |

## Run with Docker
Useful when Windows blocks the Python libraries (Smart App Control).
```powershell
docker build -t notification .
docker run --rm -p 8084:8084 -e EUREKA_SERVER=http://host.docker.internal:8761/eureka notification
```

## Endpoint
| Method | Path | Response |
|---|---|---|
| GET | /api/notifications/hello | `200 {"message": "hello I'm microservice notification"}` |
| GET | /health | `200 {"status": "UP"}` |
| GET | /info | `200 {"name": "notification", "version": "1.0.0"}` |

## Tests
```bash
pip install -r requirements-dev.txt
pytest
```

## Structure
```
notification/
├── app/
│   ├── main.py                    FastAPI app + Swagger config
│   ├── schemas.py                 Pydantic models (validation + Swagger schemas)
│   ├── eureka.py                  Eureka registration
│   ├── routers/monitoring.py      /health and /info
│   └── routers/notification.py    /api/notifications routes (hello + TODO)
├── tests/test_hello.py
├── TODO.md                        work for students
├── requirements.txt / requirements-dev.txt
└── pytest.ini
```
