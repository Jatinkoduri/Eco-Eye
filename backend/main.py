from __future__ import annotations

import io
import logging
import os
from email.parser import BytesParser
from email.policy import default
from pathlib import Path

import httpx
from dotenv import load_dotenv
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from PIL import Image, UnidentifiedImageError

load_dotenv(Path(__file__).with_name(".env"))
# httpx's INFO request logs include the upstream URL, which contains the API key.
logging.getLogger("httpx").setLevel(logging.WARNING)
app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)
MAX_IMAGE = 10 * 1024 * 1024
MAX_REQUEST = MAX_IMAGE + 64 * 1024
UPSTREAM = "https://my-api.plantnet.org/v2/identify/all"


def problem(status: int, message: str) -> JSONResponse:
    return JSONResponse(status_code=status, content={"error": message})


def candidates(data: dict) -> list[dict]:
    results = data.get("results")
    if not isinstance(results, list):
        raise ValueError("Invalid upstream response")
    mapped = []
    for item in results[:3]:
        species = item.get("species") or {}
        scientific = species.get("scientificNameWithoutAuthor")
        score = item.get("score")
        if not isinstance(scientific, str) or not scientific.strip() or not isinstance(score, (int, float)) or isinstance(score, bool) or not 0 <= score <= 1:
            raise ValueError("Invalid candidate")
        names = species.get("commonNames") or []
        family = species.get("family") or {}
        mapped.append({
            "id": str((item.get("gbif") or {}).get("id") or scientific),
            "scientific_name": scientific,
            "common_name": next((n for n in names if isinstance(n, str) and n.strip()), None),
            "family": family.get("scientificNameWithoutAuthor") or None,
            "score": score,
        })
    return mapped


@app.post("/identify")
async def identify(request: Request):
    if request.client is None or request.client.host not in {"127.0.0.1", "::1"}:
        return problem(403, "This development service only accepts local connections.")
    key = os.environ.get("PLANTNET_API_KEY", "").strip()
    if not key:
        return problem(503, "Identification service is not configured.")
    content_type = request.headers.get("content-type", "")
    if not content_type.lower().startswith("multipart/form-data;") or "\n" in content_type or "\r" in content_type:
        return problem(400, "Upload one JPEG or PNG image.")
    payload = bytearray()
    async for chunk in request.stream():
        payload.extend(chunk)
        if len(payload) > MAX_REQUEST:
            return problem(413, "Image exceeds the 10 MB limit.")
    try:
        message = BytesParser(policy=default).parsebytes(
            b"Content-Type: " + content_type.encode("ascii") + b"\r\nMIME-Version: 1.0\r\n\r\n" + payload
        )
        parts = list(message.iter_parts()) if message.is_multipart() else []
        if len(parts) != 1 or parts[0].get_param("name", header="content-disposition") != "image":
            return problem(400, "Upload exactly one image.")
        mime = parts[0].get_content_type()
        image = parts[0].get_payload(decode=True)
        if mime not in {"image/jpeg", "image/png"} or not image:
            return problem(415, "Only JPEG and PNG images are supported.")
        if len(image) > MAX_IMAGE:
            return problem(413, "Image exceeds the 10 MB limit.")
        with Image.open(io.BytesIO(image)) as decoded:
            if decoded.format not in {"JPEG", "PNG"} or (decoded.format == "JPEG") != (mime == "image/jpeg"):
                return problem(415, "Image type does not match its content.")
            decoded.verify()
    except (ValueError, TypeError, UnicodeError, OSError, UnidentifiedImageError, Image.DecompressionBombError):
        return problem(400, "The image is invalid or cannot be read.")
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(30.0, connect=10.0), transport=getattr(app.state, "upstream_transport", None)) as client:
            response = await client.post(UPSTREAM, params={"api-key": key, "nb-results": 3, "lang": "en"}, files={"images": ("image", image, mime)})
        if response.status_code == 404:
            return {"candidates": []}
        if response.status_code in (401, 403):
            return problem(502, "Identification service authentication failed.")
        if response.status_code == 429:
            return problem(429, "Identification quota exhausted. Try again later.")
        if not response.is_success:
            return problem(502, "Identification service is unavailable. Try again.")
        return {"candidates": candidates(response.json())}
    except httpx.TimeoutException:
        return problem(504, "Identification timed out. Try again.")
    except (httpx.RequestError, ValueError, TypeError, AttributeError):
        return problem(502, "Identification service is unavailable. Try again.")
