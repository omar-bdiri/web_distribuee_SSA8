# meeting microservice

Node.js / Express microservice, **no database**, documented with Swagger (OpenAPI 3).
It exposes one endpoint for now; the meeting logic is a TODO for students (see [TODO.md](TODO.md)).

## Run
```bash
npm install
npm start          # or: npm run dev  (auto-restart on changes)
```
- API: http://localhost:8083/api/meetings/hello
- Swagger UI: http://localhost:8083/swagger-ui
- OpenAPI JSON: http://localhost:8083/v3/api-docs

Port: `8083` by default (candidat = 8081, job = 8082). Second instance in PowerShell: `$env:PORT=8093; npm start`.

## Eureka
The service registers itself as `MEETING` at start-up (`src/config/eureka.js`). If the server is not running yet, it tries again every 10 seconds.

| Variable | Default |
|---|---|
| `PORT` | 8083 |
| `INSTANCE_HOST` | localhost |
| `EUREKA_HOST` | localhost |
| `EUREKA_PORT` | 8761 |

## Endpoint
| Method | Path | Response |
|---|---|---|
| GET | /api/meetings/hello | `200 {"message": "hello I'm microservice meeting"}` |
| GET | /health | `200 {"status": "UP"}` |
| GET | /info | `200 {"name": "meeting", "version": "1.0.0"}` |

## Tests
```bash
npm test
```
Uses Node's built-in test runner (`node:test`), Node 18+.

## Structure
```
meeting/
├── src/
│   ├── server.js                      starts the HTTP server
│   ├── app.js                         Express app: JSON, Swagger, routes, 404, errors
│   ├── config/swagger.js              OpenAPI spec (document new routes here)
│   ├── config/eureka.js               Eureka registration
│   ├── routes/meeting.routes.js       URL -> controller mapping
│   ├── routes/monitoring.routes.js    /health and /info
│   └── controllers/meeting.controller.js   request handling (hello + TODO)
├── test/hello.test.js
├── TODO.md                            work for students
└── package.json
```
