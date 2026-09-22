# Officer Diary — Complete Installation & Setup Guide

**Status**: ✅ Ready to Deploy  
**Date**: 2026-08-31  
**Version**: 1.0.0

---

## 📋 Table of Contents

1. [Prerequisites](#prerequisites)
2. [Backend Setup](#backend-setup)
3. [Android App Setup](#android-app-setup)
4. [Firebase Configuration](#firebase-configuration)
5. [Stripe Configuration](#stripe-configuration)
6. [Deployment](#deployment)
7. [Testing](#testing)
8. [Troubleshooting](#troubleshooting)

---

## 📦 Prerequisites

### Required Software
- **Python 3.9+** (for backend)
- **Java 11+** (for Android)
- **Android Studio** (for development)
- **Git** (version control)
- **pip** (Python package manager)

### Required Accounts
- **Firebase Project** (free at https://firebase.google.com)
- **Stripe Account** (free at https://stripe.com)

### Recommended Tools
- **Postman** (API testing)
- **Docker** (deployment)
- **Heroku CLI** (if deploying to Heroku)

---

## 🔧 Backend Setup

### Step 1: Navigate to Backend Folder

```bash
cd "E:\Dad Project\backend"
```

### Step 2: Create Virtual Environment (Recommended)

```bash
# Windows
python -m venv venv
venv\Scripts\activate

# macOS/Linux
python3 -m venv venv
source venv/bin/activate
```

### Step 3: Install Dependencies

```bash
pip install -r requirements.txt
```

**What gets installed:**
- fastapi (REST API framework)
- uvicorn (ASGI server)
- firebase-admin (Firebase SDK)
- stripe (Payment processing)
- sqlalchemy (Database ORM)
- pydantic (Data validation)
- python-dotenv (Environment variables)

### Step 4: Setup Environment Variables

```bash
# Copy template
cp .env.example .env

# Edit with your credentials
# Windows
notepad .env

# macOS/Linux
nano .env
```

**Required values in `.env`:**
```
DATABASE_URL=sqlite:///./test.db
FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
FIREBASE_DATABASE_URL=https://your-project.firebaseio.com
STRIPE_API_KEY=sk_test_your_key_here
JWT_SECRET=your-super-secret-key-minimum-32-chars
APP_RETURN_URL=http://localhost:3000/subscription-success
APP_ENV=development
DEBUG=True
```

### Step 5: Run Backend

```bash
python main.py
```

**Success output:**
```
INFO:     Uvicorn running on http://127.0.0.1:8000
INFO:     Application startup complete
```

**Access:**
- API: http://localhost:8000
- Docs: http://localhost:8000/docs
- ReDoc: http://localhost:8000/redoc

---

## 📱 Android App Setup

### Step 1: Open in Android Studio

```bash
cd "E:\Dad Project"
# Open with Android Studio or:
# File → Open → E:\Dad Project
```

### Step 2: Install Dependencies

Android Studio will automatically:
- Download Gradle
- Install SDK packages
- Resolve Maven dependencies

**Manual fallback:**
```bash
./gradlew.bat build
```

### Step 3: Update Backend URL

Edit `E:\Dad Project\app\src\main\java\com\officerdiary\data\SubscriptionRepository.kt`

Find line with `.baseUrl()`:
```kotlin
// Change from:
.baseUrl("https://your-api-domain.com/")

// To your backend URL:
.baseUrl("http://localhost:8000/")  // For local testing
// OR
.baseUrl("https://your-production-backend.com/")  // For production
```

### Step 4: Build APK

```bash
./gradlew.bat :app:assembleDebug
```

**Output location:**
```
E:\Dad Project\app\build\outputs\apk\debug\app-debug.apk
```

### Step 5: Run on Emulator or Device

```bash
./gradlew.bat :app:installDebug
```

---

## 🔐 Firebase Configuration

### Step 1: Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com)
2. Click "Create a project"
3. Enter project name: "Officer Diary"
4. Enable Google Analytics (optional)
5. Click "Create project"

### Step 2: Download Service Account Credentials

1. In Firebase Console, go to **Project Settings** (⚙️ icon)
2. Click **Service Accounts** tab
3. Click **Generate New Private Key**
4. Save file as `firebase-credentials.json`
5. Move to `E:\Dad Project\backend\firebase-credentials.json`

### Step 3: Enable Required Services

In Firebase Console:
1. **Authentication** → Enable Email/Password
2. **Firestore Database** → Create database
3. **Realtime Database** → Create database (optional)

### Step 4: Get Database URL

In Firebase Console:
1. Go to **Firestore Database**
2. Copy your database URL (format: `https://project-id.firebaseio.com`)
3. Add to `.env`: `FIREBASE_DATABASE_URL=...`

### Step 5: Configure Firestore Security Rules

In Firebase Console → Firestore → Rules tab:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Allow users to access their own forms
    match /users/{uid}/forms/{document=**} {
      allow read, write, delete: if request.auth.uid == uid;
    }
    
    // Deny all other access
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

Click **Publish** to save rules.

---

## 💳 Stripe Configuration

### Step 1: Create Stripe Account

1. Go to [Stripe.com](https://stripe.com)
2. Sign up for free account
3. Verify email address

### Step 2: Get API Keys

1. Go to **Stripe Dashboard** → **Developers** → **API Keys**
2. Copy **Secret Key** (starts with `sk_test_`)
3. Add to `.env`: `STRIPE_API_KEY=sk_test_...`

**Important**: Use `sk_test_` for testing, `sk_live_` for production

### Step 3: Create Products

In Stripe Dashboard → **Products**:

**Product 1: Pro Plan**
1. Click **+ Add Product**
2. Name: "Officer Diary Pro"
3. Price: ₹299
4. Billing: Monthly recurring
5. Click **Save**
6. Note the **Price ID** (price_xxx)

**Product 2: Premium Plan**
1. Click **+ Add Product**
2. Name: "Officer Diary Premium"
3. Price: ₹599
4. Billing: Monthly recurring
5. Click **Save**
6. Note the **Price ID** (price_xxx)

### Step 4: Configure Webhooks

In Stripe Dashboard → **Webhooks**:

1. Click **Add endpoint**
2. URL: `https://your-domain.com/api/webhooks/stripe`
3. Events: Select:
   - `charge.succeeded`
   - `charge.failed`
   - `customer.subscription.deleted`
4. Click **Add endpoint**
5. Note the **Signing Secret** (whsec_xxx)
6. Add to `.env`: `STRIPE_WEBHOOK_SECRET=whsec_...`

### Step 5: Test with Test Card

Use Stripe test card:
```
Card Number: 4242 4242 4242 4242
Expiry: 12/34 (any future date)
CVC: 123 (any 3 digits)
```

---

## 🚢 Deployment

### Option 1: Heroku (Easiest)

#### Prerequisites
```bash
# Install Heroku CLI
# https://devcenter.heroku.com/articles/heroku-cli

heroku --version  # Verify installation
```

#### Deploy Steps

```bash
# 1. Login to Heroku
heroku login

# 2. Create app
heroku create your-app-name

# 3. Add PostgreSQL database
heroku addons:create heroku-postgresql:hobby-dev

# 4. Set environment variables
heroku config:set DATABASE_URL=<auto-set by heroku>
heroku config:set STRIPE_API_KEY=sk_live_your_production_key
heroku config:set FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
heroku config:set JWT_SECRET=your-super-secret-key-production

# 5. Create Procfile in project root:
echo "web: uvicorn main:app --host 0.0.0.0 --port \$PORT" > Procfile

# 6. Deploy
git add .
git commit -m "Deploy to Heroku"
git push heroku main

# 7. Check logs
heroku logs --tail
```

**Result:**
```
Your app is deployed at: https://your-app-name.herokuapp.com
API Docs: https://your-app-name.herokuapp.com/docs
```

### Option 2: Docker

#### Create Dockerfile

Create `Dockerfile` in `E:\Dad Project\backend`:

```dockerfile
FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
```

#### Build & Run

```bash
# Build image
docker build -t officer-diary-api .

# Run container
docker run -p 8000:8000 --env-file .env officer-diary-api
```

### Option 3: AWS EC2

#### Setup

```bash
# 1. Launch EC2 instance (Ubuntu 22.04)
# 2. SSH into instance
ssh -i key.pem ubuntu@your-instance-ip

# 3. Install dependencies
sudo apt update
sudo apt install -y python3.11 python3-pip postgresql-client

# 4. Clone repository
git clone your-repo-url
cd Dad\ Project/backend

# 5. Install Python packages
pip3 install -r requirements.txt

# 6. Create .env file with production values
nano .env

# 7. Run with systemd
sudo nano /etc/systemd/system/officer-diary.service
```

**systemd service file:**
```ini
[Unit]
Description=Officer Diary API
After=network.target

[Service]
User=ubuntu
WorkingDirectory=/home/ubuntu/Dad\ Project/backend
Environment="PATH=/home/ubuntu/.local/bin"
ExecStart=/home/ubuntu/.local/bin/uvicorn main:app --host 0.0.0.0 --port 8000
Restart=always

[Install]
WantedBy=multi-user.target
```

#### Enable & Start

```bash
sudo systemctl daemon-reload
sudo systemctl enable officer-diary
sudo systemctl start officer-diary
```

---

## 🧪 Testing

### Test Backend API

#### Using Swagger UI (Easiest)

1. Start backend: `python main.py`
2. Open: http://localhost:8000/docs
3. Click any endpoint
4. Click **Try it out**
5. Fill in values
6. Click **Execute**

#### Using Postman

1. Download [Postman](https://www.postman.com/downloads/)
2. Create new collection
3. Add requests:

**Register User**
```
POST http://localhost:8000/api/auth/register
Body (JSON):
{
  "email": "test@example.com",
  "password": "TestPassword123!",
  "display_name": "Test User"
}
```

**Get Plans**
```
GET http://localhost:8000/api/subscriptions/plans
```

### Test Android App

1. Build APK: `./gradlew.bat :app:assembleDebug`
2. Install: `./gradlew.bat :app:installDebug`
3. Open app on emulator/device
4. Test navigation to subscription screen
5. Verify API calls with backend

### Test Payment Flow

1. Open app subscription screen
2. Click "Pro" plan
3. Use test card: `4242 4242 4242 4242`
4. Complete payment
5. Verify subscription activated
6. Check Stripe dashboard for payment

---

## 🐛 Troubleshooting

### Backend Issues

**Error: "Module not found"**
```bash
# Solution: Install requirements
pip install -r requirements.txt
```

**Error: "Port 8000 already in use"**
```bash
# Solution: Kill process on port 8000
# Windows
netstat -ano | findstr :8000
taskkill /PID <PID> /F

# macOS/Linux
lsof -ti:8000 | xargs kill -9
```

**Error: "Firebase credentials not found"**
```bash
# Solution: Download from Firebase Console
# Place in: E:\Dad Project\backend\firebase-credentials.json
# Verify path in .env: FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
```

### Android Issues

**Error: "Build failed"**
```bash
# Solution: Clean and rebuild
./gradlew.bat clean
./gradlew.bat :app:assembleDebug
```

**Error: "Cannot connect to backend"**
```bash
# Solution: Update backend URL in SubscriptionRepository.kt
# Ensure backend is running on specified URL
# Test URL with: curl http://backend-url/health
```

**Error: "Firebase not initialized"**
```bash
# Solution: Download google-services.json
# Place in: E:\Dad Project\app\
# Re-sync Gradle
```

### Stripe Issues

**Error: "Invalid API key"**
```bash
# Solution: Use correct key format
# Testing: sk_test_...
# Production: sk_live_...
# Verify in Stripe Dashboard → Developers → API Keys
```

**Error: "Payment declined"**
```bash
# Solution: Use Stripe test cards
# Valid test card: 4242 4242 4242 4242
# Check Stripe Dashboard → Payments for details
```

---

## ✅ Verification Checklist

### Backend Ready ✅
- [ ] Python 3.9+ installed
- [ ] Dependencies installed (`pip install -r requirements.txt`)
- [ ] `.env` file created with all credentials
- [ ] Firebase credentials downloaded
- [ ] Backend runs without errors (`python main.py`)
- [ ] API docs accessible (http://localhost:8000/docs)
- [ ] Stripe test API key configured

### Android Ready ✅
- [ ] Android Studio installed
- [ ] Project opens without errors
- [ ] Gradle syncs successfully
- [ ] Backend URL updated in SubscriptionRepository.kt
- [ ] APK builds without errors
- [ ] App installs on emulator/device
- [ ] Subscription screen appears

### Firebase Ready ✅
- [ ] Project created
- [ ] Service account credentials downloaded
- [ ] Firestore Database created
- [ ] Security rules configured
- [ ] Authentication enabled

### Stripe Ready ✅
- [ ] Account created
- [ ] API keys obtained
- [ ] Products created (Pro, Premium)
- [ ] Test card available

### Deployment Ready ✅
- [ ] SSL certificate ready (for production)
- [ ] Database backup configured
- [ ] Monitoring enabled
- [ ] Logging configured
- [ ] Error handling tested

---

## 📞 Quick Reference

**Backend Start Command**
```bash
cd "E:\Dad Project\backend" && python main.py
```

**Android Build Command**
```bash
cd "E:\Dad Project" && ./gradlew.bat :app:assembleDebug
```

**Backend API Docs**
```
http://localhost:8000/docs
```

**Stripe Test Card**
```
4242 4242 4242 4242 (12/34, 123)
```

---

## 📚 Next Steps

1. **Complete this guide** — Verify all sections
2. **Test locally** — Use test credentials
3. **Deploy backend** — Choose: Heroku / Docker / AWS
4. **Update DNS** — Point domain to backend
5. **Configure production** — Use live Stripe keys
6. **Launch app** — Release to users
7. **Monitor** — Track conversions & payments

---

**Created**: 2026-08-31  
**Version**: 1.0.0  
**Status**: ✅ Ready to Deploy
