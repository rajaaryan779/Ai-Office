# Backend Setup Guide — Step by Step

**Status**: ✅ Backend ready, needs credentials  
**Time Required**: 30 minutes setup + 2 minutes daily testing  
**Location**: `E:\Dad Project\backend\`

---

## 📋 Pre-Setup Checklist

Before you start, make sure you have:
- [ ] Python 3.9+ installed (`python --version`)
- [ ] Internet connection (to download packages)
- [ ] Firebase account (free at firebase.google.com)
- [ ] Stripe account (free at stripe.com)
- [ ] Text editor (Notepad, VS Code, etc.)

---

## 🎯 Step 1: Create Environment File (5 minutes)

### 1.1 Copy Template
```bash
cd "E:\Dad Project\backend"
cp .env.example .env
```

**Windows shortcut**: Copy `E:\Dad Project\backend\.env.example` → Paste as `.env`

### 1.2 Edit `.env` File

Open `E:\Dad Project\backend\.env` in your editor:

**File Path**: `E:\Dad Project\backend\.env`

```ini
# Leave these as-is (they work out of the box)
DATABASE_URL=sqlite:///./test.db
APP_ENV=development
DEBUG=True

# You'll fill in these ↓

FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
FIREBASE_DATABASE_URL=https://your-project-12345.firebaseio.com
STRIPE_API_KEY=sk_test_xxx
STRIPE_WEBHOOK_SECRET=whsec_test_xxx
JWT_SECRET=your-super-secret-key-minimum-32-characters
APP_RETURN_URL=http://localhost:3000/subscription-success
```

---

## 🔥 Step 2: Get Firebase Credentials (10 minutes)

### 2.1 Create Firebase Project

1. Go to: **https://console.firebase.google.com**
2. Click **"Create a project"**
3. Enter: `Officer Diary` (as project name)
4. Click **"Create project"** (disable Analytics if you want)
5. Wait for it to finish (~1 minute)

### 2.2 Download Service Account Credentials

1. In Firebase, click the **⚙️ icon** (top-left, next to "Project Overview")
2. Click **"Project Settings"**
3. Click **"Service Accounts"** tab
4. Click **"Generate New Private Key"** button
5. A JSON file downloads automatically (`your-project-id-xxxxx.json`)

### 2.3 Add Firebase Credentials to Backend

1. Rename the downloaded file to: `firebase-credentials.json`
2. Move it to: **`E:\Dad Project\backend\firebase-credentials.json`**

**Result**: File path should be exactly:
```
E:\Dad Project\backend\firebase-credentials.json
```

### 2.4 Get Firebase Database URL

1. In Firebase Console, click **"Firestore Database"** in left menu
2. Click **"Create Database"** if you haven't
3. Copy the **database URL** from the top (looks like: `https://your-project-id.firebaseio.com`)
4. Add to `.env`:
   ```
   FIREBASE_DATABASE_URL=https://your-project-id.firebaseio.com
   ```

### 2.5 Enable Firebase Services

In Firebase Console:
1. Click **"Authentication"** → Click **"Get Started"**
2. Click **"Email/Password"** → Enable it
3. Click **"Firestore Database"** (already done above)

---

## 💳 Step 3: Get Stripe Credentials (5 minutes)

### 3.1 Create Stripe Account

1. Go to: **https://stripe.com**
2. Click **"Sign up"**
3. Enter email, password, verify
4. Complete onboarding (takes 2 minutes)

### 3.2 Get API Key (Test Mode)

1. In Stripe Dashboard, click **"Developers"** (top-right)
2. Click **"API Keys"**
3. Make sure you're in **"Test mode"** (toggle on left side)
4. Copy the **"Secret Key"** (starts with `sk_test_`)
5. Add to `.env`:
   ```
   STRIPE_API_KEY=sk_test_your_key_here
   ```

**Important**: Use `sk_test_` for development, `sk_live_` for production

### 3.3 Optional: Get Webhook Secret

1. In Stripe, click **"Webhooks"** in left menu
2. Click **"Add an endpoint"** (for later, when deploying)
3. For now, you can skip this (testing locally doesn't need it)

---

## 🔐 Step 4: Complete `.env` File (2 minutes)

Your `.env` file should look like this:

```ini
# Database (keep as-is)
DATABASE_URL=sqlite:///./test.db

# Firebase (from Step 2)
FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
FIREBASE_DATABASE_URL=https://your-project-abc123.firebaseio.com

# Stripe (from Step 3)
STRIPE_API_KEY=sk_test_your_stripe_secret_key_here
STRIPE_WEBHOOK_SECRET=whsec_test_secret

# JWT (create any strong password, 32+ chars)
JWT_SECRET=my_super_secret_key_that_is_at_least_32_characters_long

# App (keep as-is for local testing)
APP_RETURN_URL=http://localhost:3000/subscription-success
APP_ENV=development
DEBUG=True
```

**Save the file!** ✅

---

## ✅ Step 5: Test Backend (3 minutes)

### 5.1 Install Python Packages

```bash
cd "E:\Dad Project\backend"
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
```

**What gets installed:**
- fastapi (web framework)
- uvicorn (web server)
- firebase-admin (Firebase SDK)
- stripe (payment processing)
- sqlalchemy (database ORM)
- + 7 more packages

**This takes ~1-2 minutes depending on internet speed.**

### 5.2 Start Backend

```bash
python main.py
```

**Success! You should see:**
```
INFO:     Uvicorn running on http://127.0.0.1:8000
INFO:     Application startup complete
```

**Keep this terminal open!** Don't close it.

### 5.3 Test API in Browser

Open in your browser: **http://localhost:8000/docs**

You should see a beautiful interactive API documentation (Swagger UI).

**Try these:**
1. Click **"GET /api/subscriptions/plans"**
2. Click **"Try it out"**
3. Click **"Execute"**
4. Verify it returns subscription plan data

**Result:**
```json
[
  {
    "id": "1",
    "name": "Free",
    "price": 0,
    "features": "..."
  },
  {
    "id": "2",
    "name": "Pro",
    "price": 29900,
    ...
  }
]
```

If you see this, **backend is working!** ✅

---

## 📱 Step 6: Connect Android App (Optional, now)

Edit: `E:\Dad Project\app\src\main\java\com\officerdiary\data\SubscriptionRepository.kt`

Find this line:
```kotlin
.baseUrl("http://localhost:8000/")
```

**For local testing** (keep as-is):
```kotlin
.baseUrl("http://localhost:8000/")
```

**For production** (change later):
```kotlin
.baseUrl("https://your-production-url.com/")
```

---

## 🧪 Step 7: Test Payment Flow (5 minutes)

### 7.1 Start Backend (if not running)
```bash
cd "E:\Dad Project\backend"
python main.py
```

### 7.2 Test via Swagger UI

1. Open: http://localhost:8000/docs
2. Scroll to **"POST /api/subscriptions/create-payment-intent"**
3. Click **"Try it out"**
4. Fill in:
   ```json
   {
     "plan_id": "2",
     "payment_method_id": "pm_card_visa"
   }
   ```
5. Add header:
   - Key: `token`
   - Value: (any Firebase ID token, or skip for testing)
6. Click **"Execute"**

**What happens next:**
- Backend creates a Stripe PaymentIntent
- Returns `payment_intent_id` and `client_secret`
- Stripe would charge the test card

### 7.3 Use Stripe Test Card

When prompted for a card, use:
```
Card Number: 4242 4242 4242 4242
Expiry: 12/34 (any future month/year)
CVC: 123 (any 3 digits)
Name: Test User (anything)
```

This card will **simulate a successful payment** (doesn't charge real money).

---

## 🐛 Common Issues & Fixes

### Issue: "ModuleNotFoundError: No module named 'fastapi'"
```
Error when running: python main.py
```
**Fix:**
```bash
# Make sure virtual environment is activated
cd "E:\Dad Project\backend"
venv\Scripts\activate  # Windows
# source venv/bin/activate  # macOS/Linux

# Then install packages
pip install -r requirements.txt

# Then run
python main.py
```

### Issue: "firebase-credentials.json not found"
```
FileNotFoundError: [Errno 2] No such file 'firebase-credentials.json'
```
**Fix:**
1. Verify file exists: `E:\Dad Project\backend\firebase-credentials.json`
2. If missing, download again from Firebase Console
3. Make sure filename is exactly `firebase-credentials.json` (no extra .txt)

### Issue: "Port 8000 already in use"
```
OSError: [Errno 48] Address already in use
```
**Fix:**
```bash
# Kill the process on port 8000
# Windows
netstat -ano | findstr :8000
taskkill /PID <PID> /F

# macOS/Linux
lsof -ti:8000 | xargs kill -9

# Or use a different port
python main.py --port 8001
```

### Issue: "Invalid Stripe API Key"
```
Error: Invalid API Key provided
```
**Fix:**
1. Get a new key from: https://dashboard.stripe.com/test/apikeys
2. Copy the **Secret Key** (not Publishable Key)
3. Make sure it starts with `sk_test_` (not `pk_` or `sk_live_`)
4. Update `.env` with the full key

### Issue: "CORS error from Android app"
```
Access to XMLHttpRequest from origin blocked by CORS policy
```
**Fix** (for development):
- This is expected; CORS is currently open for all origins
- For production, update CORS in main.py to your domain

---

## 📊 Verification Checklist

After completing setup:

### Firebase Setup
- [ ] Created Firebase project
- [ ] Downloaded `firebase-credentials.json`
- [ ] Placed in `E:\Dad Project\backend\`
- [ ] Enabled Authentication
- [ ] Enabled Firestore
- [ ] Added database URL to `.env`

### Stripe Setup
- [ ] Created Stripe account
- [ ] Got test API key (`sk_test_`)
- [ ] Added to `.env`
- [ ] Verified in Stripe Dashboard

### Backend Setup
- [ ] Created `.env` file
- [ ] Added all credentials
- [ ] Ran `pip install -r requirements.txt`
- [ ] Started backend: `python main.py`
- [ ] Accessed http://localhost:8000/docs
- [ ] Tested GET /api/subscriptions/plans endpoint

### Database
- [ ] `test.db` file created in backend folder
- [ ] No database errors in console

### API Health
- [ ] Backend running on http://localhost:8000
- [ ] Swagger docs accessible at http://localhost:8000/docs
- [ ] ReDoc docs accessible at http://localhost:8000/redoc
- [ ] Test endpoint returns data

---

## 🚀 What to Do Next

### Phase 1: Local Testing (Today)
✅ Complete all steps above  
✅ Backend running locally  
✅ API accessible via Swagger  

### Phase 2: Connect Android App (Tomorrow)
1. Build Android app
2. Update backend URL in SubscriptionRepository.kt
3. Test subscription purchase flow

### Phase 3: Deploy to Production (This Week)
1. Choose deployment: Heroku / Docker / AWS
2. Use production database (PostgreSQL)
3. Switch to live Stripe keys (`sk_live_`)
4. Update CORS allowed origins
5. Setup SSL/HTTPS

See: `E:\Dad Project\NEXT_STEPS.md` for detailed deployment guide

---

## 📞 Daily Operations

### Start Backend (Each Day)
```bash
cd "E:\Dad Project\backend"
venv\Scripts\activate
python main.py
```

### Check Backend Health
```
Visit: http://localhost:8000/docs
```

### Stop Backend
```
Press: Ctrl + C in terminal
```

### View Logs
```bash
# Logs appear in same terminal
# Look for INFO, WARNING, or ERROR messages
```

---

## 🔒 Security Reminders

### NEVER commit to Git:
- ❌ `.env` file (has secrets)
- ❌ `firebase-credentials.json` (has secrets)
- ❌ `google-services.json` (has API keys)

### Add to `.gitignore`:
```
.env
firebase-credentials.json
google-services.json
test.db
*.pyc
__pycache__/
venv/
```

### For Production:
- Change JWT_SECRET to something strong
- Use PostgreSQL, not SQLite
- Enable HTTPS/SSL
- Restrict CORS origins
- Setup rate limiting
- Enable API logging

---

## ✅ Success Indicators

You'll know everything is working when:

✅ Backend starts without errors  
✅ Swagger docs load at http://localhost:8000/docs  
✅ GET /api/subscriptions/plans returns data  
✅ Firebase credentials load successfully  
✅ Database tables create automatically  
✅ Stripe API key validates  
✅ Test payment can be created  

---

## 📚 Reference Files

| File | Purpose |
|------|---------|
| `E:\Dad Project\backend\main.py` | Main FastAPI application |
| `E:\Dad Project\backend\requirements.txt` | Python dependencies |
| `E:\Dad Project\backend\.env.example` | Environment template |
| `E:\Dad Project\backend\.env` | Your actual secrets (don't commit) |
| `E:\Dad Project\BACKEND_CONNECTION_CHECK.md` | Connection details |

---

## 🎯 TL;DR (Quick Start)

```bash
# 1. Setup
cd "E:\Dad Project\backend"
cp .env.example .env
# Edit .env and add credentials

# 2. Install
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt

# 3. Run
python main.py

# 4. Test
# Open http://localhost:8000/docs
```

**That's it!** Backend is running. 🚀

---

**Created**: 2026-08-31  
**Version**: 1.0.0  
**Status**: ✅ Ready to setup
