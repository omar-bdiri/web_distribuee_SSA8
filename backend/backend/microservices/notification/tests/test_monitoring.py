"""Health, information and Eureka settings."""
from fastapi.testclient import TestClient

from app.eureka import instance_settings
from app.main import app

client = TestClient(app)


def test_health_returns_up():
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json() == {"status": "UP"}


def test_info_returns_name_and_version():
    res = client.get("/info")
    assert res.status_code == 200
    assert res.json() == {"name": "notification", "version": "1.0.0"}


def test_eureka_settings_follow_the_port():
    settings = instance_settings(8094)
    assert settings["app_name"] == "NOTIFICATION"
    assert settings["instance_port"] == 8094
    assert settings["health_check_url"].endswith(":8094/health")
    assert settings["status_page_url"].endswith(":8094/info")
