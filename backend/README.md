# Alarm Task Backend - Python Flask Edition
# Supports Google Gemini AND Anthropic Claude AI engines
# Free to run on PythonAnywhere, Railway, or any VFS.

## 📦 Quick Setup

### 1. Install Dependencies
```bash
pip install flask flask-cors google-generativeai anthropic
```

### 2. Set Environment Variables
Create a `.env` file or set these in your hosting environment:

| Variable | Description | Example / Required |
|---|---|---|
| `APP_TOKEN` | Secret token sent from the app (`X-App-Token` header) | `your_app_token_here` |
| `GOOGLE_API_KEY` | Required if AI_ENGINE=gemini | `your_google_api_key_here` |
| `GEMINI_MODEL` | Gemini model name (optional) | `gemini-1.5-flash` |
| `ANTHROPIC_API_KEY` | Required if AI_ENGINE=anthropic | `your_anthropic_api_key_here` |
| `ANTHROPIC_MODEL` | Claude model (optional) | `claude-3-haiku-20240307` |
| `SMTP_EMAIL` | Your Gmail/Google Workspace email | `your.email@gmail.com` |
| `SMTP_PASSWORD` | Gmail **App Password** (not main password!) | `your_gmail_app_password_here` |
| `SENDER_NAME` | Name shown on sent emails | `Alarm Task` |
| `PORT` | Server port (PythonAnywhere: 8080) | `8080` |
| `DEBUG` | Debug mode (false for production) | `False` |



### 3. Get Google Gemini API Key
1. Go to: https://makersuite.google.com/app/apikey
2. Click **"Create API key"**
3. **Copy the key** — it starts with `AQ.`
4. Enable **Generative AI API** in your Google Cloud project if prompted

### 4. Run the Server
```bash
python app.py
```
Server starts at `http://localhost:8080` (or use `$PORT` env var for cloud hosting).

### 5. Deploy (Free Options)

#### **PythonAnywhere (Easiest)**
1. Sign up at: pythonanywhere.com (free tier)
2. Upload your `backend/` folder
3. Set environment variables in the "Virtualenv" tab
4. Create web app on port 8080
5. Click "Reload"

#### **Railway / Render**
1. Create new project, point to `backend/` folder
2. Set environment variables in dashboard
3. Deploy

## 🤖 AI Engine Configuration

### **Current: Google Gemini** (`AI_ENGINE=gemini`)
- **Model**: `gemini-1.5-flash` (fast, cost-effective)
- **Key format**: Starts with `AQ.`
- **Free tier**: Generous limits for development
- **Setup**: Set `AI_ENGINE=gemini` + `GOOGLE_API_KEY`

### **Alternative: Anthropic Claude** (`AI_ENGINE=anthropic`)
- **Model**: `claude-3-haiku-20240307`
- **Key format**: Starts with `sk-ant.`
- **Free tier**: $5 credit (~$0.25/month)
- **Setup**: Set `AI_ENGINE=anthropic` + `ANTHROPIC_API_KEY`

### **Switch Between Engines**
Just change `AI_ENGINE` in your `.env` or environment variables:
```env
# For Gemini:
AI_ENGINE=gemini
GOOGLE_API_KEY=AQ.YourKeyHere

# For Anthropic:
AI_ENGINE=anthropic
ANTHROPIC_API_KEY=sk-ant.YourKeyHere
```

## 📡 API Endpoints

### `POST /verify`
Verify if live camera frames match task description.

**Request body (same for both engines):**
```json
{
  "task": "pick up a red ball",
  "references": ["base64_jpeg_1", "base64_jpeg_2"],
  "frames": ["base64_jpeg_oldest", "...", "base64_jpeg_newest"]
}
```

**Response:**
```json
{
  "performed": true,
  "confidence": 0.92,
  "reason": "Person clearly holding red ball",
  "ai_engine": "gemini"
}
```

### `POST /notify`
Send email notification to contact person.

**Request body:**
```json
{
  "to_email": "contact@example.com",
  "to_name": "John Doe",
  "subject": "Alarm Task Update",
  "message": "The alarm went off and the task wasn't completed."
}
```

**Response:**
```json
{
  "ok": true,
  "ai_engine": "gemini"
}
```

### `GET /health`
Health check. Returns status, model, and AI engine.

```json
{
  "status": "ok",
  "model": "gemini-1.5-flash",
  "ai_engine": "gemini",
  "smtp_configured": true
}
```

## 💰 Cost Estimate (Monthly)

| Component | Gemini Haiku Equivalent | Anthropic Haiku |
|---|---|---|
| **AI Cost** | ~$0.10 - $0.50 | ~$0.25 |
| **PythonAnywhere** | $0 (free) | $0 (free) |
| **Google SMTP** | Free | Free |
| **Total** | **~$0.10 - $0.50** | **~$0.25** |

Each verification: ~$0.001 - $0.005 per check

## 🛡️ Security

- All endpoints require `X-App-Token` header matching `APP_TOKEN`
- The `APP_TOKEN` is embedded in the Android app
- AI keys and SMTP creds are on your server only
- Consider adding rate limiting for production launch

## 📁 Project Structure
```
backend/
├── app.py              # Main Flask application (supports both AI engines)
├── README.md           # This documentation
├── requirements.txt    # Dependencies
└── .env                # Your environment variables (create this, don't commit!)
```

## 🚀 Quick Start (Gemini)

1. Get Gemini key: https://makersuite.google.com/app/apikey
2. Set `.env`:
   ```env
   AI_ENGINE=gemini
   GOOGLE_API_KEY=AQ.YourKeyHere
   APP_TOKEN=YourToken
   SMTP_EMAIL=YourGmail@gmail.com
   SMTP_PASSWORD=Your16CharAppPassword
   ```
3. Deploy to PythonAnywhere
4. Test: `https://your-url/health`
5. Expected: `{"status":"ok","ai_engine":"gemini","model":"gemini-1.5-flash"}`

## ❓ Troubleshooting

### Problem: `{"error":"AI verification failed"}`
**Fix**: Check `AI_ENGINE` setting, ensure API key is valid, check Google AI Studio quotas

### Problem: `{"error":"bad model output"}`
**Fix**: 
- Ensure Gemini key has `generateContent` permission
- Check that images are valid base64 JPEG
- Try switching `AI_ENGINE=anthropic`

### Problem: Email not sending
**Fix**: Verify `SMTP_EMAIL` + `SMTP_PASSWORD` in PythonAnywhere
- Ensure 2FA is enabled on Google account
- `SMTP_PASSWORD` must be 16-char app password, NOT main password

### Problem: Gemini not initializing
**Fix**:
- Install: `pip install google-generativeai`
- Verify `GOOGLE_API_KEY` is correct
- Check PythonAnywhere "Logs" tab for errors

---

## 🎯 Model Comparison Summary

| Feature | **Google Gemini (Current)** | **Anthropic Claude** |
|---|---|---|
| **Monthly Cost** | ~$0.10 - $0.50 | ~$0.25 |
| **Speed** | Very Fast (~50ms) | Fast (~100ms) |
| **Key Format** | `AQ.` prefix | `sk-ant.` prefix |
| **Free Tier** | Generous limits | $5 credit |
| **Best For** | High volume, fast responses | Nuanced analysis |
| **Your Use Case** | ✅ Perfect for task verification | ✅ Also works well |

**Currently using Gemini** - swap to Anthropic by changing `AI_ENGINE=anthropic` if you prefer!