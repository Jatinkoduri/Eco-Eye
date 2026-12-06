import io

import httpx
import pytest
from PIL import Image

import main


def picture():
    output = io.BytesIO()
    Image.new("RGB", (2, 2), "green").save(output, "JPEG")
    return output.getvalue()


def request_with_upstream(monkeypatch, handler, data=None, mime="image/jpeg"):
    monkeypatch.setenv("PLANTNET_API_KEY", "test-secret")
    monkeypatch.setattr(main.app.state, "upstream_transport", httpx.MockTransport(handler), raising=False)
    import asyncio
    async def run():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main.app, client=("127.0.0.1", 1234)), base_url="http://test") as client:
            return await client.post("/identify", files={"image": ("test.jpg", picture() if data is None else data, mime)})
    return asyncio.run(run())


def test_success_maps_fields_without_exposing_key(monkeypatch):
    def upstream(req):
        assert req.url.params["api-key"] == "test-secret"
        return httpx.Response(200, json={"results": [{"score": .74, "gbif": {"id": "42"}, "species": {"scientificNameWithoutAuthor": "Rosa canina", "commonNames": [], "family": {"scientificNameWithoutAuthor": "Rosaceae"}}}]})
    response = request_with_upstream(monkeypatch, upstream)
    assert response.status_code == 200
    assert response.json() == {"candidates": [{"id": "42", "scientific_name": "Rosa canina", "common_name": None, "family": "Rosaceae", "score": .74}]}
    assert "test-secret" not in response.text


def test_no_match(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: httpx.Response(404)).json() == {"candidates": []}


def test_invalid_upload(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: pytest.fail("upstream called"), data=b"invalid").status_code == 400


def test_quota(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: httpx.Response(429)).status_code == 429


def test_timeout(monkeypatch):
    def timeout(_): raise httpx.ReadTimeout("secret should not escape")
    response = request_with_upstream(monkeypatch, timeout)
    assert response.status_code == 504 and "secret" not in response.text


def test_failure_and_auth(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: httpx.Response(500, text="private details")).status_code == 502
    response = request_with_upstream(monkeypatch, lambda _: httpx.Response(401, text="test-secret"))
    assert response.status_code == 502 and "test-secret" not in response.text

def test_large_upload_rejected(monkeypatch):
    response = request_with_upstream(monkeypatch, lambda _: pytest.fail("upstream called"), data=b"x" * (main.MAX_IMAGE + 100000))
    assert response.status_code == 413


def test_rejects_mismatched_content_type(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: pytest.fail("upstream called"), mime="image/png").status_code == 415


def test_empty_response_and_short_results(monkeypatch):
    assert request_with_upstream(monkeypatch, lambda _: httpx.Response(200, json={"results": []})).json() == {"candidates": []}
    response = request_with_upstream(monkeypatch, lambda _: httpx.Response(200, json={"results": [{"score": 0.1, "species": {"scientificNameWithoutAuthor": "Rosa canina"}}]}))
    assert response.status_code == 200 and response.json()["candidates"][0]["common_name"] is None


def test_rejects_nonlocal(monkeypatch):
    import asyncio
    monkeypatch.setenv("PLANTNET_API_KEY", "test-secret")
    async def run():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main.app, client=("192.0.2.1", 1)), base_url="http://test") as client:
            return await client.post("/identify", files={"image": ("test.jpg", picture(), "image/jpeg")})
    assert asyncio.run(run()).status_code == 403


def test_unconfigured_service(monkeypatch):
    import asyncio
    monkeypatch.setenv("PLANTNET_API_KEY", "")
    async def run():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main.app, client=("127.0.0.1", 1234)), base_url="http://test") as client:
            return await client.post("/identify", files={"image": ("test.jpg", picture(), "image/jpeg")})
    response = asyncio.run(run())
    assert response.status_code == 503 and "not configured" in response.json()["error"]


def info_request(monkeypatch, handler, scientific="Solanum dulcamara"):
    import asyncio
    monkeypatch.setenv("PERENUAL_API_KEY", "fixture-secret")
    monkeypatch.setattr(main.app.state, "perenual_transport", httpx.MockTransport(handler), raising=False)
    async def run():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main.app, client=("127.0.0.1", 1234)), base_url="http://test") as client:
            return await client.get("/plant-info", params={"scientific_name": scientific})
    return asyncio.run(run())


def test_plant_info_exact_species_and_safe_fields(monkeypatch):
    def upstream(req):
        assert req.url.params["key"] == "fixture-secret"
        plant = {"id": 123, "scientific_name": ["Solanum dulcamara"]}
        return httpx.Response(200, json={"data": [plant]} if req.url.path.endswith("species-list") else {
            **plant, "description": "A vine", "family": "Solanaceae", "poisonous_to_humans": 0,
            "default_image": {"original_url": "https://example.com/image.jpg"}})
    response = info_request(monkeypatch, upstream)
    assert response.status_code == 200
    plant = response.json()["plant"]
    assert plant["description"] == "A vine" and plant["family"] == "Solanaceae"
    assert "poisonous_to_humans" not in plant and "default_image" not in plant
    assert "fixture-secret" not in response.text


def test_plant_info_rejects_wrong_species_and_subspecies(monkeypatch):
    for record in ({"id": 1, "scientific_name": ["Solanum nigrum"]},
                   {"id": 1, "scientific_name": ["Solanum dulcamara"], "subspecies": "other"}):
        response = info_request(monkeypatch, lambda _: httpx.Response(200, json={"data": [record]}))
        assert response.json() == {"plant": None}


def test_plant_info_revalidates_details_and_handles_quota(monkeypatch):
    def mismatch(req):
        if req.url.path.endswith("species-list"):
            return httpx.Response(200, json={"data": [{"id": 1, "scientific_name": ["Solanum dulcamara"]}]})
        return httpx.Response(200, json={"id": 1, "scientific_name": ["Solanum nigrum"]})
    assert info_request(monkeypatch, mismatch).json() == {"plant": None}
    response = info_request(monkeypatch, lambda _: httpx.Response(429, text="fixture-secret"))
    assert response.status_code == 429 and "fixture-secret" not in response.text


def test_plant_info_missing_record_and_detail_quota(monkeypatch):
    assert info_request(monkeypatch, lambda _: httpx.Response(200, json={"data": []})).json() == {"plant": None}
    def details_quota(req):
        if req.url.path.endswith("species-list"):
            return httpx.Response(200, json={"data": [{"id": 1, "scientific_name": ["Solanum dulcamara"]}]})
        return httpx.Response(429, text="fixture-secret")
    response = info_request(monkeypatch, details_quota)
    assert response.status_code == 429 and "fixture-secret" not in response.text


def test_plant_info_rejects_non_species_query(monkeypatch):
    response = info_request(monkeypatch, lambda _: pytest.fail("upstream called"), "Solanum dulcamara subsp. test")
    assert response.status_code == 400
