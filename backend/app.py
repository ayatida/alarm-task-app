
import os
import re
import json
import base64
import binascii
import smtplib
import html
from pathlib import Path
from functools import wraps
from email.mime.text import MIMEText
from email.mime.multipart import MIMEMultipart
from email.utils import formataddr

from dotenv import load_dotenv
from flask import Flask, request, jsonify
from flask_cors import CORS

from google import genai
from google.genai import types


# ==========================================================
# 1. LOAD ENVIRONMENT VARIABLES
# ==========================================================

BASE_DIR = Path(__file__).resolve().parent
load_dotenv(BASE_DIR / ".env")

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 20 * 1024 * 1024
CORS(app)

APP_TOKEN = os.getenv("APP_TOKEN", "").strip()

GEMINI_API_KEY = (
    os.getenv("GEMINI_API_KEY")
    or os.getenv("GOOGLE_API_KEY", "")
).strip()

GEMINI_MODEL = os.getenv(
    "GEMINI_MODEL",
    "gemini-3.1-flash-lite"
).strip()

SMTP_HOST = os.getenv("SMTP_HOST", "smtp.gmail.com").strip()
SMTP_PORT = int(os.getenv("SMTP_PORT", "587"))
SMTP_EMAIL = os.getenv("SMTP_EMAIL", "").strip()
SMTP_PASSWORD = os.getenv("SMTP_PASSWORD", "").strip()
SMTP_ENCRYPTION = os.getenv("SMTP_ENCRYPTION", "tls").strip().lower()
SENDER_NAME = os.getenv("SENDER_NAME", "Alarm Task").strip()

SMTP_FROM_ADDRESS = os.getenv(
    "SMTP_FROM_ADDRESS",
    SMTP_EMAIL
).strip()


# ==========================================================
# 2. INITIALIZE GEMINI CLIENT
# ==========================================================

gemini_client = None

if GEMINI_API_KEY:
    try:
        gemini_client = genai.Client(api_key=GEMINI_API_KEY)
        app.logger.info("Gemini client initialized successfully")
    except Exception:
        app.logger.exception("Gemini initialization failed")
else:
    app.logger.warning("GEMINI_API_KEY is not configured")


# ==========================================================
# 3. AUTHENTICATION
# ==========================================================

def check_app_token(handler):

    @wraps(handler)
    def wrapped(*args, **kwargs):

        if not APP_TOKEN:
            return jsonify({
                "error": "server authentication not configured"
            }), 503

        token = request.headers.get("X-App-Token", "")

        if not token or not __import__("hmac").compare_digest(
            token, APP_TOKEN
        ):
            return jsonify({
                "error": "unauthorized"
            }), 401

        return handler(*args, **kwargs)

    return wrapped


# ==========================================================
# 4. IMAGE DECODING
# ==========================================================

def decode_image(image_data):

    if isinstance(image_data, dict):
        mime_type = image_data.get("mime_type", "image/jpeg")
        image_data = image_data.get(
            "data",
            image_data.get("base64", "")
        )
    else:
        mime_type = "image/jpeg"

    if not isinstance(image_data, str) or not image_data.strip():
        raise ValueError("Invalid image data")

    image_data = image_data.strip()

    if image_data.startswith("data:"):
        match = re.match(
            r"^data:(image/(?:jpeg|png|webp));base64,(.+)$",
            image_data,
            re.DOTALL
        )

        if not match:
            raise ValueError("Unsupported image data URL")

        mime_type = match.group(1)
        image_data = match.group(2)

    if mime_type not in ("image/jpeg", "image/png", "image/webp"):
        raise ValueError("Unsupported image format")

    image_data = re.sub(r"\s+", "", image_data)

    try:
        image_bytes = base64.b64decode(
            image_data,
            validate=True
        )
    except (ValueError, binascii.Error):
        raise ValueError("Invalid Base64 image")

    if not image_bytes:
        raise ValueError("Empty image")

    if len(image_bytes) > 5 * 1024 * 1024:
        raise ValueError("Image exceeds 5 MB limit")

    return image_bytes, mime_type


# ==========================================================
# 5. GEMINI AI VERIFICATION
# ==========================================================

def verify_with_gemini(task, references, frames):

    if gemini_client is None:
        raise RuntimeError("Gemini API is not configured")

    contents = []

    prompt = f"""
You are an AI task verification system.

USER TASK:
{task}

REFERENCE IMAGES:
These images show the expected task or target object.

LIVE CAMERA FRAMES:
These images are captured from the user's camera in chronological
order, oldest to newest.

YOUR RESPONSIBILITY:
Determine whether the real person is actually performing
the requested task.

STRICT RULES:
1. Compare the live frames with the task and reference images.
2. Do not assume task completion just because an object is visible.
3. Require clear visual evidence of the action.
4. If evidence is unclear, return performed=false.
5. A screen, printed photo, or video showing someone doing
   the task is not valid evidence.
6. Do not invent actions that are not visible.

Return ONLY valid JSON in this exact structure:

{{
    "performed": true,
    "confidence": 0.95,
    "reason": "Person clearly performing the requested action"
}}

Confidence must be between 0 and 1.
Reason must contain no more than 12 words.
"""

    contents.append(
        types.Part.from_text(text=prompt)
    )

    if references:
        contents.append(
            types.Part.from_text(
                text="Reference images of the task:"
            )
        )

        for reference in references:
            image_bytes, mime_type = decode_image(reference)

            contents.append(
                types.Part.from_bytes(
                    data=image_bytes,
                    mime_type=mime_type
                )
            )

    contents.append(
        types.Part.from_text(
            text="Live camera frames in chronological order:"
        )
    )

    for frame in frames:
        image_bytes, mime_type = decode_image(frame)

        contents.append(
            types.Part.from_bytes(
                data=image_bytes,
                mime_type=mime_type
            )
        )

    response = gemini_client.models.generate_content(
        model=GEMINI_MODEL,
        contents=contents,
        config=types.GenerateContentConfig(
            temperature=0.1,
            max_output_tokens=200,
            response_mime_type="application/json"
        )
    )

    response_text = response.text

    if not response_text:
        raise ValueError("Empty Gemini response")

    result = json.loads(response_text)

    performed = result.get("performed")
    confidence = result.get("confidence")
    reason = result.get("reason", "")

    if not isinstance(performed, bool):
        raise ValueError("Invalid performed value")

    if isinstance(confidence, bool) or not isinstance(
        confidence, (int, float)
    ):
        raise ValueError("Invalid confidence value")

    confidence = float(confidence)

    if not 0 <= confidence <= 1:
        raise ValueError("Confidence must be between 0 and 1")

    if not isinstance(reason, str):
        raise ValueError("Invalid reason")

    return {
        "performed": performed,
        "confidence": round(confidence, 3),
        "reason": reason[:120]
    }


# ==========================================================
# 6. VERIFY ENDPOINT
# ==========================================================

@app.route("/verify", methods=["POST"])
@check_app_token
def verify():

    try:
        body = request.get_json(silent=True)

        if not isinstance(body, dict):
            return jsonify({"error": "bad json"}), 400

        task = str(body.get("task", "")).strip()[:200]
        references = body.get("references") or []
        frames = body.get("frames") or []

        if not task or not isinstance(references, list) or not isinstance(frames, list):
            return jsonify({
                "error": "invalid task or image data"
            }), 400

        if not frames:
            return jsonify({
                "error": "task and frames required"
            }), 400

        if len(references) > 3 or len(frames) > 3:
            return jsonify({
                "error": "maximum 3 references and 3 frames allowed"
            }), 400

        result = verify_with_gemini(
            task,
            references,
            frames
        )

        return jsonify({
            "performed": result["performed"],
            "confidence": result["confidence"],
            "reason": result["reason"],
            "ai_engine": "gemini",
            "model": GEMINI_MODEL
        })

    except ValueError as e:
        app.logger.warning("Verification input/output error: %s", e)
        return jsonify({
            "error": "invalid image or AI response"
        }), 400

    except Exception:
        app.logger.exception("Gemini verification failed")
        return jsonify({
            "error": "AI verification failed"
        }), 502


# ==========================================================
# 7. EMAIL SENDING FUNCTION
# ==========================================================

def send_google_email(to_email, to_name, subject, message):

    if not SMTP_EMAIL or not SMTP_PASSWORD:
        raise RuntimeError("SMTP credentials not configured")

    msg = MIMEMultipart("alternative")

    msg["From"] = formataddr(
        (SENDER_NAME, SMTP_FROM_ADDRESS)
    )

    msg["To"] = formataddr(
        (to_name, to_email)
    ) if to_name else to_email

    msg["Subject"] = subject

    body_text = message

    body_html = (
        "<html><body><p>"
        + html.escape(message).replace("\n", "<br>")
        + "</p></body></html>"
    )

    msg.attach(MIMEText(body_text, "plain", "utf-8"))
    msg.attach(MIMEText(body_html, "html", "utf-8"))

    with smtplib.SMTP(
        SMTP_HOST,
        SMTP_PORT,
        timeout=20
    ) as server:

        server.ehlo()

        if SMTP_ENCRYPTION == "tls":
            server.starttls()
            server.ehlo()
        elif SMTP_ENCRYPTION != "none":
            raise ValueError("Unsupported SMTP encryption")

        server.login(SMTP_EMAIL, SMTP_PASSWORD)

        server.send_message(msg)

    return True


# ==========================================================
# 8. NOTIFY ENDPOINT
# ==========================================================

@app.route("/notify", methods=["POST"])
@check_app_token
def notify():

    try:
        body = request.get_json(silent=True)

        if not isinstance(body, dict):
            return jsonify({"error": "bad json"}), 400

        to_email = str(body.get("to_email", "")).strip()
        to_name = str(body.get("to_name", "")).strip()
        subject = str(
            body.get("subject", "Alarm Task update")
        ).strip()[:100]

        message = str(
            body.get("message", "")
        ).strip()[:500]

        if (
            not to_email
            or len(to_email) > 254
            or not re.fullmatch(
                r"[^@\s]+@[^@\s]+\.[^@\s]+",
                to_email
            )
        ):
            return jsonify({"error": "bad email"}), 400

        if not message:
            return jsonify({
                "error": "message required"
            }), 400

        send_google_email(
            to_email,
            to_name,
            subject,
            message
        )

        return jsonify({"ok": True})

    except Exception:
        app.logger.exception("Email sending failed")
        return jsonify({
            "error": "email failed"
        }), 502


# ==========================================================
# 9. HEALTH CHECK
# ==========================================================

@app.route("/health", methods=["GET"])
def health():

    return jsonify({
        "status": "ok",
        "model": GEMINI_MODEL,
        "ai_engine": "gemini",
        "gemini_configured": bool(GEMINI_API_KEY),
        "smtp_configured": bool(
            SMTP_EMAIL and SMTP_PASSWORD
        ),
        "authentication_configured": bool(APP_TOKEN)
    })


# ==========================================================
# 10. LOCAL DEVELOPMENT
# ==========================================================

if __name__ == "__main__":

    port = int(os.getenv("PORT", "8080"))

    app.run(
        host="0.0.0.0",
        port=port,
        debug=False
    )
