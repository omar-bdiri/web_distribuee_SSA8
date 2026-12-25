"""Eureka registration of the notification microservice."""
import logging
import os

import py_eureka_client.eureka_client as eureka_client

logger = logging.getLogger("uvicorn.error")

EUREKA_SERVER = os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka")
INSTANCE_HOST = os.getenv("INSTANCE_HOST", "localhost")


def instance_settings(port: int) -> dict:
    """Parameters sent to Eureka for the instance that listens on `port`."""
    base_url = f"http://{INSTANCE_HOST}:{port}"
    return {
        "eureka_server": EUREKA_SERVER,
        "app_name": "NOTIFICATION",
        "instance_id": f"{INSTANCE_HOST}:notification:{port}",
        "instance_host": INSTANCE_HOST,
        "instance_port": port,
        "home_page_url": base_url,
        "status_page_url": f"{base_url}/info",
        "health_check_url": f"{base_url}/health",
    }


async def register(port: int) -> None:
    try:
        await eureka_client.init_async(**instance_settings(port))
    except Exception as exc:  # the API must stay available without Eureka
        logger.warning("Eureka registration failed: %s", exc)


async def unregister() -> None:
    try:
        await eureka_client.stop_async()
    except Exception as exc:
        logger.warning("Eureka unregistration failed: %s", exc)
