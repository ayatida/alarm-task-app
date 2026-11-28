# 🚀 QUICK START: Free Python Backend for Alarm Task

## **Goal**: Get your backend running in 15 minutes

---

## ⚡ Prerequisites (Do These First)

### 1. Get Anthropic API Key
- Go to: https://console.anthropic.com/
- Sign up → Generate API key (`sk-ant-...`)
- **Copy this** → needed for `ANTHROPIC_API_KEY`

### 2. Get Gmail App Password
- Enable 2FA on Google: https://myaccount.google.com/signin2
- Go to: https://myaccount.google.com/apppasswords
- Generate 16-char password → **this is your `SMTP_PASSWORD`**
- Your email is `SMTP_EMAIL`

### 3. Choose Your APP_TOKEN
- Option A: `openssl rand -hex 16` (secure random)
- Option B: Simple word you'll remember
- **Write this down** — you'll use it everywhere

---

## 📁 Step 1: Prepare Files

Your `backend/` folder should contain:

```
backend/
├── app.py              # Main Flask app
├── README.md           # Detailed docs
├── REQUIREMENTS.txt    # Dependencies
├── QUICK_START.md      # This file 📖
└── .env               # Create this (DO NOT commit!)
```

**Create `.env` file** (ask me if you need help with format):

```
APP_TOKEN=your-chosen-token-here
ANTHROPIC_API_KEY=sk-ant-your-key-here
SMTP_EMAIL=your.gmail.com
SMTP_PASSWORD=your-16-char-app-password
SENDER_NAME=Alarm Task
```

---

## ☁️ Step 2: Deploy to PythonAnywhere (Easiest)

### 2.1 Sign Up
- Go to: https://www.pythonanywhere.com/ → **Free tier**
- Verify your email → Log in

### 2.2 Upload Files
- In dashboard → **Files** tab
- Navigate to `~/www`
- Upload: `backend/app.py` (and optionally other backend files)

### 2.3 Create Virtualenv
Open **Consoles → Bash** and run:

```bash
mkvirtualenv alarm-task --python=python3.11
pip install flask flask-cors anthropic
```

### 2.4 Set Environment Variables
Go to **Virtualenv** tab → add:

| Variable | Value |
|---|---|
| `APP_TOKEN` | Your token from Step 3 |
| `ANTHROPIC_API_KEY` | `sk-ant-...` from Step 1 |
| `SMTP_EMAIL` | Your Gmail address |
| `SMTP_PASSWORD` | 16-char app password from Step 2 |

### 2.5 Create Web App
Go to **Web** → **"Add a new web app"** → Manual configuration → Python

Set:
- **Working directory**: `~/www/backend`
- **Virtualenv**: `alarm-task`
- **Code**: `app.py`
- **Port**: `8080`

Click **"Create web app"** then **"Reload"**

### 2.6 Test It!
Open browser and go to:
```
https://yourusername.pythonanywhere.com/health
```

**You should see:**
```json
{"status":"ok","model":"claude-3-haiku-20240307","smtp_configured":true}
```

✅ **If you see this → You're live!**

---

## 📱 Step 3: Configure Android App

### 3.1 Via GitHub (If Using CI)
1. GitHub repo → **Settings** → **Secrets and variables** → **Actions**
2. **Secrets tab**: Add `APP_TOKEN` = your token
3. **Variables tab**: Add `VERIFY_API_URL` = `https://yourusername.pythonanywhere.com`

### 3.2 Via Android Studio (Local)
**PowerShell before building:**
```powershell
$env:VERIFY_API_URL = "https://yourusername.pythonanywhere.com"
$env:APP_TOKEN = "your-chosen-token"
cd C:\Users\user\Desktop\Learning\alarm-task-app\app
./gradlew assembleDebug
```

**Or in Android Studio:**
- Run → Edit Configurations → "Environment variables"
- Add: `VERIFY_API_URL`: `https://yourusername.pythonanywhere.com`
- Add: `APP_TOKEN`: `your-chosen-token`

---

## 🧪 Step 4: Quick Test

### 4.1 Test AI Verification
```powershell
# In PowerShell (replace values)
$token = "your-chosen-token"

curl -X POST "https://yourusername.pythonanywhere.com/verify" `
  -H "X-App-Token: $token" `
  -H "Content-Type: application/json" `
  -d "{
    \"task\": \"pick up a red ball\",
    \"references\": [\"base64stringhere\"],
    \"frames\": [\"base64stringhere\"]
  }"
```

**Expected:**
```json
{"performed":true,"confidence":0.92,"reason":"Person clearly holding red ball"}
```

### 4.2 Test Email Notification
```powershell
curl -X POST "https://yourusername.pythonanywhere.com/notify" `
  -H "X-App-Token: $token" `
  -H "Content-Type: application/json" `
  -d "{
    \"to_email\": \"your@gmail.com\",
    \"to_name\": \"Test\",
    \"subject\": \"Test\",
    \"message\": \"Hello from Alarm Task backend!\"
  }"
```

**Expected:** You receive an email + response `{"ok":true}`

---

## 📊 Step 5: Cost & Limits

| Component | Monthly Cost |
|---|---|
| Anthropic Haiku (free tier) | ~$0.25 or FREE |
| PythonAnywhere (free tier) | $0 |
| Google SMTP (Gmail) | Free |
| **Total** | **~$0.25/month or FREE** |

Each verification: ~$0.001 per check

---

## ⚠️ Troubleshooting Quick Fixes

### Problem: `{"error":"unauthorized"}`
**Fix**: Check `APP_TOKEN` matches in:
- PythonAnywhere Virtualenv tab
- GitHub secrets (if using CI)
- Android Studio environment variables

### Problem: `{"error":"bad model output"}`
**Fix**: 
- Ensure you have Anthropic credits
- Check `ANTHROPIC_API_KEY` is correct
- Use model: `claude-3-haiku-20240307`

### Problem: Email not sending
**Fix**: 
- Verify 2FA is enabled on Google account
- Double-check `SMTP_EMAIL` + `SMTP_PASSWORD`
- Send test email via Gmail web first

### Problem: Web app not starting
**Fix**: 
- Go to PythonAnywhere → **Web** tab → click **"Reload"**
- Check **"Logs"** tab for errors
- Ensure `pip install -r requirements.txt` ran successfully

---

## 🎯 SUCCESS Checklist

- [ ] Anthropic API key obtained (`sk-ant-...`)
- [ ] Gmail 2FA enabled + app password generated
- [ ] `APP_TOKEN` chosen and recorded
- [ ] Files uploaded to PythonAnywhere
- [ ] Virtualenv created + deps installed
- [ ] Environment variables set in PythonAnywhere
- [ ] Web app created on port 8080 + reloaded
- [ `/health` returns `{"status":"ok"}` ✓
- [ `VERIFY_API_URL` set in Android build config
- [ `APP_TOKEN` set in Android build config
- [ `/verify` tested with sample images ✓
- [ `/notify` tested + email received ✓

---

## 🆘 Need Immediate Help?

**1. Check PythonAnywhere "Logs" tab** — 90% of issues show there

**2. Run this diagnostic** (in PythonAnywhere Bash):
```bash
workon alarm-task
python app.py
```
- See any error messages in the terminal?
- Visit `http://localhost:8080/health` in the console

**3. Message me with:**
- Which step you're on
- Exact error message you see
- Screenshot of what you're viewing

---

## 📞 Need More Details?

- **Detailed guide**: See `backend/SETUP_GUIDE.md` (12 pages, step-by-step with screenshots)
- **API reference**: See `backend/README.md` (endpoint details)
- **Code review**: See `backend/app.py` (full source code)

---

## 🎉 You're Ready!

Follow the 5 steps above and you'll have a working backend in ~15 minutes. 

**Bookmark this page** and refer to QUICK_START.md whenever you need to reference the setup process.

Good luck! 🚀 If you get stuck at any step, message me what you see and I'll help you fix it!