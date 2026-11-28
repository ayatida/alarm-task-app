# 🎯 Complete Setup Guide: Free Python Backend for Alarm Task App

## 📋 Overview
You'll replace the Cloudflare Worker with a Python Flask backend that:
- Uses **Anthropic Claude API** for AI task verification
- Uses **Google SMTP** for email notifications
- Is **completely free** to run on PythonAnywhere (recommended) or any VPS
- Maintains full compatibility with your existing Android app

---

## 📦 Step 1: Prepare Your Backend Files

Your `backend/` folder should now contain:

```
backend/
├── app.py              # Main Flask application (created)
├── README.md           # This setup guide
├── requirements.txt    # Dependencies
└── .env                # Create this (DO NOT commit to git!)
```

---

## 🔧 Step 2: Get Required Credentials

### 2.1 Anthropic Claude API (Free Tier)
1. Go to: https://console.anthropic.com/
2. Sign up for a free account (they give $5 free credit, enough for thousands of checks)
3. Generate an API key
4. **Copy it** — you'll need it for `ANTHROPIC_API_KEY`

### 2.2 Google SMTP Email (Gmail)
**⚠️ Important: You need 2-Factor Authentication enabled on your Google account**

1. Go to: https://myaccount.google.com/apppasswords
2. Select "Mail" and "Windows Computer"
3. Click "Generate" — you'll get a 16-character password
4. **Copy this** — this is your `SMTP_PASSWORD`
5. Your email address is `SMTP_EMAIL`

### 2.3 App Token (Security)
This token protects your endpoints from unauthorized use. The Android app sends it in the `X-App-Token` header.

**Choose one:**
- **Option A**: Generate a random string: `openssl rand -hex 16` → use as `APP_TOKEN`
- **Option B**: Use a word only you know, e.g., `alarm-task-secret`

---

## 🏃 Step 3: Run the Backend Locally

### Option A: PythonAnywhere (Easiest - Free)
1. Sign up at: https://www.pythonanywhere.com/ (free tier)
2. Upload your `backend/` folder files
3. Go to "Consoles" → "Bash" and create a virtualenv:
   ```bash
   mkvirtualenv alarm-task --python=python3.11
   ```
4. Install dependencies:
   ```bash
   pip install -r requirements.txt
   ```
5. Add environment variables in the "Virtualenv" tab:
   - `APP_TOKEN=your-token-here`
   - `ANTHROPIC_API_KEY=sk-ant-...`
   - `SMTP_EMAIL=your@gmail.com`
   - `SMTP_PASSWORD=your-16-char-app-password`
6. Go to "Web" → "Add a new web app" → Manual configuration → Python
7. Set: 
   - Working directory: `~/your-folder/backend`
   - Virtualenv: `alarm-task`
   - Code: `app.py`
   - Port: `8080`
8. Click "Create web app" then "Reload"

### Option B: Local Computer
```bash
cd C:\Users\user\Desktop\Learning\alarm-task-app\backend
python app.py
```
Server runs at `http://localhost:8080`

### Option C: Railway/Render (Free tier)
1. Create account at railway.app or render.com
2. New project → Upload `backend/` folder
3. Set environment variables in dashboard
4. Deploy

---

## 🔗 Step 4: Get Your Backend URL

After deploying, note your public URL:

- **PythonAnywhere**: `https://yourusername.pythonanywhere.com`
- **Railway**: `https://your-app.up.railway.app`
- **Render**: `https://your-service.onrender.com`

**Test it**: Visit `https://your-url/health` in your browser
- Should show: `{"status":"ok","model":"claude-3-haiku-20240307","smtp_configured":true}`

---

## 📱 Step 5: Configure Your Android App

### 5.1 Set Environment Variables (GitHub Actions)
If you're using GitHub Actions for builds:

1. Go to: GitHub Repository → Settings → Secrets and variables → Actions
2. **Secrets tab**: Add `APP_TOKEN` = your chosen token
3. **Variables tab**: Add `VERIFY_API_URL` = `https://your-backend-url` (no trailing slash)

### 5.2 Or Set Locally for Debugging
If you're running the APK directly from Android Studio:

**Command line:**
```bash
# Windows PowerShell
$env:VERIFY_API_URL = "https://your-backend-url"
$env:APP_TOKEN = "your-token-here"
# Then run:
cd app
./gradlew assembleDebug
```

**Or in Android Studio:**
1. Go to Run → Edit Configurations
2. Under "Environment variables", add:
   - `VERIFY_API_URL`: `https://your-backend-url`
   - `APP_TOKEN`: `your-token-here`

---

## 🧪 Step 6: Test Everything

### 6.1 Health Check
```bash
curl https://your-url/health
```
Expected: `{"status":"ok","model":"claude-3-haiku-20240307","smtp_configured":true}`

### 6.2 Verify AI Vision
Use Python to test the /verify endpoint:
```python
import requests
import base64

# Read a test image (replace with actual camera frame)
with open("test_image.jpg", "rb") as f:
    b64_data = base64.b64encode(f.read()).decode()

resp = requests.post(
    "https://your-url/verify",
    headers={"X-App-Token": "your-token"},
    json={
        "task": "pick up a red ball",
        "references": [b64_data],  # Your reference image as base64
        "frames": [b64_data]        # Camera frame as base64
    }
)
print(resp.json())
```
Expected: `{"performed": true, "confidence": 0.92, "reason": "Person clearly holding red ball"}`

### 6.3 Test Email Notification
```python
import requests
resp = requests.post(
    "https://your-url/notify",
    headers={"X-App-Token": "your-token"},
    json={
        "to_email": "contact@example.com",
        "to_name": "Test Person",
        "subject": "Alarm Task Update",
        "message": "The alarm went off and the task wasn't completed."
    }
)
print(resp.json())
```
Expected: `{"ok": true}` and you should receive an email!

---

## 💰 Cost Estimate (Monthly)

| Component | Cost |
|---|---|
| **Anthropic Haiku** | ~$0.25 (free tier covers ~1M tokens) |
| **PythonAnywhere** | $0 (free tier) or $5/mo (hobby) |
| **Google SMTP** | Free (Gmail) |
| **Total** | **~$0.25/month or FREE** |

Each alarm verification uses ~300-500 tokens ≈ **$0.001 per check** with Haiku model.

---

## 🔒 Security Notes

1. **APP_TOKEN**: Embedded in APK, so determined users can extract it. This is OK for now — add rate limiting at production launch.
2. **API Keys**: Never hardcode in APK. The `APP_TOKEN` is the only secret in the app; Claude key and SMTP creds are on your server only.
3. **Rate Limiting**: For public deployment, consider adding Cloudflare or using Flask-Limiter.

---

## 🚀 Quick Start Checklist

- [ ] Get Anthropic API key from console.anthropic.com
- [ ] Get Gmail App Password (2FA required)
- [ ] Choose and set `APP_TOKEN`
- [ ] Create `.env` file with all 4 variables
- [ ] Deploy to PythonAnywhere/Railway
- [ ] Set `VERIFY_API_URL` in GitHub secrets or Android build config
- [ ] Test `/health` endpoint
- [ ] Test `/verify` with sample images
- [ ] Test `/notify` sends email
- [ ] Build and test APK

---

## ❓ Troubleshooting

### Common Issues:

1. **"unauthorized" error**
   - Check that `X-App-Token` header matches `APP_TOKEN`
   - Verify the header is being sent from the Android app

2. **"bad model output"**
   - Check `ANTHROPIC_API_KEY` is valid
   - Ensure you have sufficient credits
   - Try switching `CLAUDE_MODEL` to `claude-3-haiku-20240307`

3. **Email not sending**
   - Verify `SMTP_EMAIL` and `SMTP_PASSWORD` are correct
   - Ensure 2FA is enabled on Google account
   - Check that `SMTP_PASSWORD` is the 16-char app password, NOT your main password

4. **500 errors in logs**
   - Check PythonAnywhere "Logs" tab
   - Ensure all dependencies are installed in virtualenv
   - Verify environment variables are set correctly

---

## 📞 Need Help?

If you get stuck:
1. Check the PythonAnywhere "Web" tab error logs
2. Verify all environment variables are set
3. Test endpoints with `curl` or Postman
4. The `app.py` has error logging — check the console output

Your alarm task app now has a complete free backend! 🎉

Would you like me to help you with any specific part of the setup, or do you have questions about any step?