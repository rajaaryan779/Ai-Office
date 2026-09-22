"""
Officer Diary FastAPI Backend
Handles: User authentication, subscriptions, payments, form storage
"""

from fastapi import FastAPI, Depends, HTTPException, status, UploadFile, File
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel, EmailStr
from datetime import datetime, timedelta
from typing import Optional, List
import firebase_admin
from firebase_admin import credentials, db, auth, firestore
from sqlalchemy import create_engine, Column, String, DateTime, Boolean, Integer
from sqlalchemy.ext.declarative import declarative_base
from sqlalchemy.orm import sessionmaker, Session
import jwt
import os
from dotenv import load_dotenv
import stripe
from enum import Enum

load_dotenv()

# ==================== Configuration ====================
DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./test.db")
FIREBASE_CREDENTIALS = os.getenv("FIREBASE_CREDENTIALS_PATH", "./firebase-credentials.json")
STRIPE_API_KEY = os.getenv("STRIPE_API_KEY")
JWT_SECRET = os.getenv("JWT_SECRET", "your-secret-key")
JWT_ALGORITHM = "HS256"

# ==================== FastAPI Setup ====================
app = FastAPI(
    title="Officer Diary API",
    description="Subscription & Form Management Backend",
    version="1.0.0"
)

# CORS Configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # Allow all origins (configure for production)
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ==================== Database Setup ====================
engine = create_engine(DATABASE_URL)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()

# Initialize Firebase
try:
    cred = credentials.Certificate(FIREBASE_CREDENTIALS)
    firebase_admin.initialize_app(cred, {
        'databaseURL': os.getenv("FIREBASE_DATABASE_URL")
    })
    db_instance = firestore.client()
except Exception as e:
    print(f"Firebase initialization warning: {e}")

# Initialize Stripe
stripe.api_key = STRIPE_API_KEY

# ==================== Database Models ====================
class User(Base):
    __tablename__ = "users"

    uid = Column(String, primary_key=True)
    email = Column(String, unique=True, index=True)
    display_name = Column(String)
    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)
    subscription_tier = Column(String, default="free")  # free, pro, premium
    subscription_active = Column(Boolean, default=False)
    stripe_customer_id = Column(String, nullable=True)
    subscription_expires_at = Column(DateTime, nullable=True)

class SubscriptionTier(str, Enum):
    FREE = "free"
    PRO = "pro"
    PREMIUM = "premium"

class SubscriptionPlan(Base):
    __tablename__ = "subscription_plans"

    id = Column(String, primary_key=True)
    name = Column(String)  # Free, Pro, Premium
    price = Column(Integer)  # in paise (₹0.01)
    duration_days = Column(Integer)  # 30 for monthly
    features = Column(String)  # JSON string of features
    stripe_product_id = Column(String)
    stripe_price_id = Column(String)
    created_at = Column(DateTime, default=datetime.utcnow)

class Payment(Base):
    __tablename__ = "payments"

    id = Column(String, primary_key=True)
    user_uid = Column(String, index=True)
    amount = Column(Integer)  # in paise
    currency = Column(String, default="INR")
    status = Column(String)  # pending, success, failed
    stripe_payment_intent_id = Column(String)
    subscription_plan_id = Column(String)
    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

# Create tables
Base.metadata.create_all(bind=engine)

# ==================== Pydantic Models ====================
class UserRegisterRequest(BaseModel):
    email: EmailStr
    password: str
    display_name: str

class UserLoginRequest(BaseModel):
    email: EmailStr
    password: str

class UserResponse(BaseModel):
    uid: str
    email: str
    display_name: str
    subscription_tier: str
    subscription_active: bool
    subscription_expires_at: Optional[datetime]
    created_at: datetime

class SubscriptionPlanResponse(BaseModel):
    id: str
    name: str
    price: int
    duration_days: int
    features: str
    stripe_price_id: str

class PaymentCreateRequest(BaseModel):
    plan_id: str
    payment_method_id: str

class PaymentResponse(BaseModel):
    id: str
    amount: int
    status: str
    stripe_payment_intent_id: str
    created_at: datetime

class FormSaveRequest(BaseModel):
    form_type: str
    title: str
    data: dict

class FormResponse(BaseModel):
    id: str
    form_type: str
    title: str
    data: dict
    created_at: datetime
    updated_at: datetime

# ==================== Helper Functions ====================
def get_db():
    """Database dependency"""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

def verify_firebase_token(token: str):
    """Verify Firebase token"""
    try:
        decoded_token = auth.verify_id_token(token)
        return decoded_token
    except Exception as e:
        raise HTTPException(status_code=401, detail="Invalid token")

def get_current_user(token: str = None) -> dict:
    """Get current authenticated user"""
    if not token:
        raise HTTPException(status_code=401, detail="Token required")

    try:
        decoded = verify_firebase_token(token)
        return decoded
    except:
        raise HTTPException(status_code=401, detail="Invalid token")

def check_subscription_active(user_uid: str, db: Session) -> bool:
    """Check if user has active subscription"""
    user = db.query(User).filter(User.uid == user_uid).first()
    if not user:
        return False

    if user.subscription_expires_at and user.subscription_expires_at < datetime.utcnow():
        user.subscription_active = False
        db.commit()
        return False

    return user.subscription_active

# ==================== Authentication Routes ====================
@app.post("/api/auth/register", response_model=UserResponse)
async def register(request: UserRegisterRequest, db: Session = Depends(get_db)):
    """Register new user"""
    try:
        # Create Firebase user
        user = auth.create_user(
            email=request.email,
            password=request.password,
            display_name=request.display_name
        )

        # Create database record
        db_user = User(
            uid=user.uid,
            email=request.email,
            display_name=request.display_name,
            subscription_tier=SubscriptionTier.FREE.value
        )
        db.add(db_user)
        db.commit()
        db.refresh(db_user)

        return UserResponse(**db_user.__dict__)
    except Exception as e:
        raise HTTPException(status_code=400, detail=str(e))

@app.post("/api/auth/login")
async def login(request: UserLoginRequest, db: Session = Depends(get_db)):
    """Login user (returns Firebase auth token)"""
    try:
        # Verify with Firebase REST API
        # Note: In production, use Firebase Auth REST API or SDK
        user = db.query(User).filter(User.email == request.email).first()
        if not user:
            raise HTTPException(status_code=401, detail="Invalid credentials")

        return {
            "uid": user.uid,
            "email": user.email,
            "message": "Use Firebase SDK to get ID token"
        }
    except Exception as e:
        raise HTTPException(status_code=401, detail="Invalid credentials")

@app.get("/api/auth/me", response_model=UserResponse)
async def get_current_user_profile(
    token: str,
    db: Session = Depends(get_db)
):
    """Get current user profile"""
    decoded = get_current_user(token)
    user = db.query(User).filter(User.uid == decoded['uid']).first()

    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    return UserResponse(**user.__dict__)

# ==================== Subscription Routes ====================
@app.get("/api/subscriptions/plans", response_model=List[SubscriptionPlanResponse])
async def get_subscription_plans(db: Session = Depends(get_db)):
    """Get all subscription plans"""
    plans = db.query(SubscriptionPlan).all()
    return [SubscriptionPlanResponse(**plan.__dict__) for plan in plans]

@app.get("/api/subscriptions/status")
async def get_subscription_status(
    token: str,
    db: Session = Depends(get_db)
):
    """Get user's subscription status"""
    decoded = get_current_user(token)
    user = db.query(User).filter(User.uid == decoded['uid']).first()

    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    is_active = check_subscription_active(user.uid, db)

    return {
        "tier": user.subscription_tier,
        "is_active": is_active,
        "expires_at": user.subscription_expires_at,
        "stripe_customer_id": user.stripe_customer_id
    }

@app.post("/api/subscriptions/create-payment-intent")
async def create_payment_intent(
    request: PaymentCreateRequest,
    token: str,
    db: Session = Depends(get_db)
):
    """Create Stripe payment intent for subscription"""
    decoded = get_current_user(token)
    user = db.query(User).filter(User.uid == decoded['uid']).first()

    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    # Get subscription plan
    plan = db.query(SubscriptionPlan).filter(
        SubscriptionPlan.id == request.plan_id
    ).first()

    if not plan:
        raise HTTPException(status_code=404, detail="Plan not found")

    try:
        # Create or get Stripe customer
        if not user.stripe_customer_id:
            customer = stripe.Customer.create(
                email=user.email,
                name=user.display_name
            )
            user.stripe_customer_id = customer.id
            db.commit()

        # Create payment intent
        intent = stripe.PaymentIntent.create(
            amount=plan.price,
            currency="inr",
            customer=user.stripe_customer_id,
            payment_method=request.payment_method_id,
            confirm=True,
            return_url=os.getenv("APP_RETURN_URL")
        )

        # Save payment record
        payment = Payment(
            id=intent.id,
            user_uid=user.uid,
            amount=plan.price,
            status=intent.status,
            stripe_payment_intent_id=intent.id,
            subscription_plan_id=plan.id
        )
        db.add(payment)
        db.commit()

        return {
            "payment_intent_id": intent.id,
            "client_secret": intent.client_secret,
            "status": intent.status
        }
    except stripe.error.StripeError as e:
        raise HTTPException(status_code=400, detail=str(e))

@app.post("/api/subscriptions/confirm-payment")
async def confirm_payment(
    payment_intent_id: str,
    token: str,
    db: Session = Depends(get_db)
):
    """Confirm payment and activate subscription"""
    decoded = get_current_user(token)
    user = db.query(User).filter(User.uid == decoded['uid']).first()

    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    try:
        # Retrieve payment intent from Stripe
        intent = stripe.PaymentIntent.retrieve(payment_intent_id)

        if intent.status != "succeeded":
            raise HTTPException(status_code=400, detail="Payment not completed")

        # Get payment record
        payment = db.query(Payment).filter(
            Payment.stripe_payment_intent_id == payment_intent_id
        ).first()

        if not payment:
            raise HTTPException(status_code=404, detail="Payment not found")

        # Get subscription plan
        plan = db.query(SubscriptionPlan).filter(
            SubscriptionPlan.id == payment.subscription_plan_id
        ).first()

        # Update user subscription
        user.subscription_tier = plan.name.lower()
        user.subscription_active = True
        user.subscription_expires_at = datetime.utcnow() + timedelta(days=plan.duration_days)
        payment.status = "success"

        db.commit()

        # Update Firestore for real-time sync
        if db_instance:
            db_instance.collection("users").document(user.uid).update({
                "subscription_tier": user.subscription_tier,
                "subscription_active": True,
                "subscription_expires_at": user.subscription_expires_at
            })

        return {
            "success": True,
            "tier": user.subscription_tier,
            "expires_at": user.subscription_expires_at
        }
    except stripe.error.StripeError as e:
        raise HTTPException(status_code=400, detail=str(e))

@app.post("/api/subscriptions/cancel")
async def cancel_subscription(
    token: str,
    db: Session = Depends(get_db)
):
    """Cancel user's subscription"""
    decoded = get_current_user(token)
    user = db.query(User).filter(User.uid == decoded['uid']).first()

    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    try:
        # Cancel Stripe subscription if exists
        if user.stripe_customer_id:
            subscriptions = stripe.Subscription.list(customer=user.stripe_customer_id)
            for sub in subscriptions.data:
                stripe.Subscription.delete(sub.id)

        # Update user
        user.subscription_active = False
        user.subscription_tier = SubscriptionTier.FREE.value
        user.subscription_expires_at = None
        db.commit()

        # Update Firestore
        if db_instance:
            db_instance.collection("users").document(user.uid).update({
                "subscription_tier": "free",
                "subscription_active": False
            })

        return {"success": True, "message": "Subscription cancelled"}
    except Exception as e:
        raise HTTPException(status_code=400, detail=str(e))

# ==================== Form Routes ====================
@app.post("/api/forms/save")
async def save_form(
    request: FormSaveRequest,
    token: str,
    db: Session = Depends(get_db)
):
    """Save form to Firestore (synced from app)"""
    decoded = get_current_user(token)

    try:
        # Save to Firestore
        if db_instance:
            form_id = f"{decoded['uid']}_{request.form_type}_{datetime.utcnow().timestamp()}"
            db_instance.collection("users").document(decoded['uid']).collection("forms").document(form_id).set({
                "form_type": request.form_type,
                "title": request.title,
                "data": request.data,
                "created_at": datetime.utcnow(),
                "updated_at": datetime.utcnow()
            })

            return {
                "success": True,
                "form_id": form_id,
                "message": "Form saved"
            }
    except Exception as e:
        raise HTTPException(status_code=400, detail=str(e))

@app.get("/api/forms/list")
async def list_forms(
    token: str,
    db: Session = Depends(get_db)
):
    """Get user's saved forms"""
    decoded = get_current_user(token)

    try:
        if db_instance:
            forms = db_instance.collection("users").document(
                decoded['uid']
            ).collection("forms").stream()

            form_list = []
            for form in forms:
                form_data = form.to_dict()
                form_data['id'] = form.id
                form_list.append(form_data)

            return {"forms": form_list}
    except Exception as e:
        raise HTTPException(status_code=400, detail=str(e))

# ==================== Health Check ====================
@app.get("/health")
async def health_check():
    """API health check"""
    return {
        "status": "healthy",
        "version": "1.0.0",
        "timestamp": datetime.utcnow()
    }

# ==================== Root ====================
@app.get("/")
async def root():
    """API Documentation"""
    return {
        "name": "Officer Diary API",
        "version": "1.0.0",
        "docs": "/docs",
        "endpoints": {
            "auth": "/api/auth",
            "subscriptions": "/api/subscriptions",
            "forms": "/api/forms"
        }
    }

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
