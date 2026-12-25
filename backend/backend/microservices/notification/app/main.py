"""Notification microservice - entry point.

Run:  python -m app.main
The port comes from the PORT environment variable (8084 by default), because the
same value is used by the web server and by the Eureka registration.
"""
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app import eureka
from app.routers import monitoring, notification

PORT = int(os.getenv("PORT", "8084"))


@asynccontextmanager
async def lifespan(app: FastAPI):
    await eureka.register(PORT)   # start-up
    yield
    await eureka.unregister()     # shutdown


app = FastAPI(
    title="Notification Microservice API",
    version=monitoring.VERSION,
    lifespan=lifespan,
    description=(
        "Notification microservice (Python / FastAPI, no database). "
        "Only the hello endpoint is implemented; the notification logic is to be developed by students."
    ),
    contact={"name": "Badia Abouhdid"},
    servers=[{"url": "/", "description": "Same address as this page (service or gateway)"}],
    # Same URLs as the other microservices of the project
    docs_url="/swagger-ui",       # Swagger UI
    openapi_url="/v3/api-docs",   # OpenAPI JSON
    redoc_url="/redoc",           # alternative documentation
)

app.include_router(monitoring.router)
app.include_router(notification.router)

# TODO (students): if you add other routers, include them here.


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("app.main:app", host="0.0.0.0", port=PORT, reload=True)
