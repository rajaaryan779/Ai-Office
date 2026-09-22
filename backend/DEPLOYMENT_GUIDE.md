# Officer Diary Backend — Deployment Guide

## Overview
FastAPI backend for handling user authentication, subscriptions, payments (Stripe), and form storage.

---

## Prerequisites

- Python 3.9+
- PostgreSQL (for production) or SQLite (for development)
- Firebase project with credentials
- Stripe account (for payment processing)
- Docker (optional, for containerization)

---

## Local Development Setup

### 1. Clone & Install Dependencies

```bash
cd backend
pip install -r requirements.txt
```

### 2. Configure Environment

Copy `.env.example` to `.env` and fill in your credentials:

```bash
cp .env.example .env
```

Edit `.env`:
```
DATABASE_URL=sqlite:///./test.db
FIREBASE_CREDENTIALS_PATH=./firebase-credentials.json
FIREBASE_DATABASE_URL=https://your-project.firebaseio.com
STRIPE_API_KEY=sk_test_your_key_here
JWT_SECRET=your-super-secret-key
APP_RETURN_URL=http://localhost:3000/subscription-success
APP_ENV=development
```

### 3. Set Up Firebase

1. Download Firebase credentials from [Firebase Console](https://console.firebase.google.com)
2. Save as `firebase-credentials.json` in backend root
3. Update `FIREBASE_DATABASE_URL` in `.env`

### 4. Run Development Server

```bash
python main.py
```

Server will be available at: `http://localhost:8000`

API docs: `http://localhost:8000/docs` (Swagger UI)

---

## API Endpoints

### Authentication
- `POST /api/auth/register` — Register new user
- `POST /api/auth/login` — Login user
- `GET /api/auth/me` — Get current user profile

### Subscriptions
- `GET /api/subscriptions/plans` — Get all subscription plans
- `GET /api/subscriptions/status` — Get user's subscription status
- `POST /api/subscriptions/create-payment-intent` — Create Stripe payment
- `POST /api/subscriptions/confirm-payment` — Confirm payment & activate subscription
- `POST /api/subscriptions/cancel` — Cancel subscription

### Forms
- `POST /api/forms/save` — Save form
- `GET /api/forms/list` — List user's saved forms

---

## Production Deployment

### Option 1: Heroku

```bash
# Install Heroku CLI
# Login to Heroku
heroku login

# Create app
heroku create your-app-name

# Set environment variables
heroku config:set DATABASE_URL=postgresql://...
heroku config:set FIREBASE_CREDENTIALS_PATH=...
heroku config:set STRIPE_API_KEY=...
heroku config:set JWT_SECRET=...

# Deploy
git push heroku main
```

### Option 2: Docker

Create `Dockerfile`:

```dockerfile
FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
```

Build & run:

```bash
docker build -t officer-diary-api .
docker run -p 8000:8000 --env-file .env officer-diary-api
```

### Option 3: AWS (EC2 + RDS)

1. Launch EC2 instance (Ubuntu 22.04)
2. Install Python, PostgreSQL client:
   ```bash
   sudo apt update
   sudo apt install python3.11 python3-pip postgresql-client
   ```
3. Clone repository and install dependencies
4. Use RDS for database
5. Set up SSL certificate (AWS ACM)
6. Run with systemd service

---

## Database Setup

### Create Subscription Plans

Run this on first deployment:

```python
# In Python shell with active DB session
from main import db, SessionLocal, SubscriptionPlan

db_session = SessionLocal()

plans = [
    SubscriptionPlan(
        id="plan_free",
        name="Free",
        price=0,
        duration_days=0,
        features="Basic forms, Cloud sync",
        stripe_product_id=None,
        stripe_price_id=None
    ),
    SubscriptionPlan(
        id="plan_pro_monthly",
        name="Pro",
        price=29900,  # ₹299 in paise
        duration_days=30,
        features="Unlimited forms, Priority support, Advanced exports",
        stripe_product_id="prod_xxxx",
        stripe_price_id="price_xxxx"
    ),
    SubscriptionPlan(
        id="plan_premium_monthly",
        name="Premium",
        price=59900,  # ₹599 in paise
        duration_days=30,
        features="All Pro features + API access, Custom branding",
        stripe_product_id="prod_yyyy",
        stripe_price_id="price_yyyy"
    )
]

for plan in plans:
    db_session.add(plan)

db_session.commit()
```

---

## Stripe Configuration

### 1. Create Products in Stripe Dashboard

- Product: "Officer Diary Pro"
  - Price: ₹299/month
  - Billing interval: Monthly

- Product: "Officer Diary Premium"
  - Price: ₹599/month
  - Billing interval: Monthly

### 2. Set Webhook Endpoint

In Stripe Dashboard > Webhooks:

```
Endpoint URL: https://your-domain.com/api/webhooks/stripe
Events: charge.succeeded, charge.failed, customer.subscription.deleted
```

### 3. Configure Return URL

Set `APP_RETURN_URL` in `.env`:
```
APP_RETURN_URL=https://your-domain.com/subscription-success
```

---

## Android App Configuration

Update `SubscriptionRepository.kt` base URL:

```kotlin
private val retrofit = Retrofit.Builder()
    .baseUrl("https://your-api-domain.com/")  // ← Change this
    .addConverterFactory(GsonConverterFactory.create())
    .build()
```

---

## Monitoring & Logging

### Application Logs

```bash
# View logs (Heroku)
heroku logs --tail

# View logs (Docker)
docker logs -f container_id

# View logs (Systemd)
sudo journalctl -u officer-diary-api -f
```

### Database Monitoring

```bash
# PostgreSQL queries
psql -U user -d database_name
SELECT * FROM users;
SELECT * FROM payments WHERE status = 'success';
```

---

## Security Checklist

- [ ] Set strong `JWT_SECRET` (64+ characters)
- [ ] Enable HTTPS/SSL certificate
- [ ] Configure CORS properly (not `*` in production)
- [ ] Rate limit API endpoints
- [ ] Use environment variables for all secrets
- [ ] Enable database encryption
- [ ] Set up regular backups
- [ ] Monitor failed login attempts
- [ ] Log all payment transactions
- [ ] Keep dependencies updated

---

## Troubleshooting

### Firebase Connection Error

```
Firebase initialization warning: credentials not found
```

**Solution**: Ensure `firebase-credentials.json` exists and path is correct in `.env`

### Stripe Payment Failed

Check Stripe dashboard for declined payments. Common causes:
- Wrong API key (test vs live)
- Invalid payment method
- Customer limit exceeded

### Database Connection Error

```
sqlalchemy.exc.OperationalError: (psycopg2.OperationalError)
```

**Solution**: Verify DATABASE_URL is correct and database is running

---

## Scaling Considerations

- Use PostgreSQL for production (not SQLite)
- Add Redis for caching & rate limiting
- Implement database connection pooling
- Use CDN for static assets
- Monitor API response times
- Set up auto-scaling for traffic spikes

---

## Support

For issues, check:
1. API logs: `/health` endpoint
2. Stripe dashboard: https://dashboard.stripe.com
3. Firebase console: https://console.firebase.google.com
4. Database logs: `psql -l` (PostgreSQL)

---

## Version

API Version: 1.0.0  
Last Updated: 2026-08-27
