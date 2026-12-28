"""Monitoring routes: /health and /info, declared in Eureka."""
from fastapi import APIRouter

from app.schemas import HealthResponse, InfoResponse

NAME = "notification"
VERSION = "1.0.0"

router = APIRouter(tags=["Monitoring"])


@router.get("/health", response_model=HealthResponse, summary="Health of the service")
def health() -> HealthResponse:
    return HealthResponse(status="UP")


@router.get("/info", response_model=InfoResponse, summary="Name and version of the service")
def info() -> InfoResponse:
    return InfoResponse(name=NAME, version=VERSION)
