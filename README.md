# MarketHub – Multi-Vendor E-Commerce Marketplace

MarketHub is a full-stack multi-vendor e-commerce marketplace where customers can discover and purchase products from multiple sellers. Sellers can manage their stores, products, inventory, and fulfillment, while administrators oversee seller approvals, product moderation, refunds, and marketplace operations.

The project is built using a **modular monolith architecture**, with a React frontend, Java 21 / Spring Boot REST backend, and MySQL database.

**Repository:** [MarketHub – GitHub](https://github.com/balajigundabattini/-MarketHub-Multi-Vendor-E-Commerce-Marketplace)

## 🚀 Technology Stack

**Frontend**
- React.js
- Vite
- JavaScript
- React Router
- Redux Toolkit
- Axios
- Bootstrap

**Backend**
- Java 21
- Spring Boot 4.1.2
- Spring MVC
- Spring Security
- Spring Data JPA
- Hibernate
- Maven

**Database & Migration**
- MySQL
- Flyway

**Authentication & Payments**
- JWT Authentication
- Email Verification
- Google Login
- Razorpay Test Mode

**Tools & Deployment**
- Git & GitHub
- Postman
- Docker
- Vercel
- Render
- Railway

## ✨ Implemented Features

### Customer Management
- Customer registration with email verification.
- Login, logout, and password recovery.
- JWT-based authentication and refresh token rotation.
- Customer profile management.
- Delivery address management with default address selection.
- Persistent shopping cart and wishlist.

### Seller Management
- Seller application and approval workflow.
- Seller store profiles.
- Seller product management.
- Inventory management.
- Seller order fulfillment.

### Product & Catalog Management
- Public product catalog discovery.
- Product and category management.
- Product moderation by administrators.
- Inventory and stock management.

### Shopping & Order Management
- Cart management with price and stock validation.
- Checkout and customer order management.
- Coupon functionality.
- Order fulfillment and shipment management.

### Payment & Refund Management
- Razorpay payment verification.
- Online item-level refund workflows.
- Administrative refund review.
- Settlement management.

### Administration
- Seller application review.
- Product moderation.
- Refund management.
- Seller and platform reports.
- Core marketplace administration workflows.

## 🏗️ Architecture

MarketHub follows a modular monolith architecture.

```text
MarketHub
│
├── frontend/
│   ├── React.js
│   ├── React Router
│   ├── Redux Toolkit
│   └── Axios
│
├── backend/
│   ├── Java 21
│   ├── Spring Boot
│   ├── Spring Security
│   ├── Hibernate / JPA
│   └── REST APIs
│
├── database/
│   └── MySQL
│
└── docs/
    ├── Requirements
    ├── Architecture
    ├── Database Design
    └── Implementation Phases
```

## ⚙️ Getting Started

### Prerequisites

- Java 21
- Node.js and npm
- MySQL
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/balajigundabattini/-MarketHub-Multi-Vendor-E-Commerce-Marketplace.git

cd -MarketHub-Multi-Vendor-E-Commerce-Marketplace
```

### 2. Run the Backend

Navigate to the backend directory:

```bash
cd backend
```

Configure the required MySQL database and environment variables as described in [Backend Setup](backend/README.md).

Run backend tests:

```powershell
./mvnw.cmd test
```

Start the Spring Boot application using the instructions in the backend README.

### 3. Run the Frontend

From the frontend project root:

```bash
npm install
npm run dev
```

Configure `VITE_API_BASE_URL` to point to the backend API before using authentication and other API-dependent features.

### Frontend Commands

```bash
npm run build
npm run lint
npm test
npm run preview
```

## 📚 Project Documentation

The project is developed in phases, with requirements, architecture, database design, and implementation decisions documented separately.

| Documentation | Description |
|---|---|
| [Phase 1 – Requirements & Scope](docs/phase-1-requirements-and-scope.md) | Roles, business rules, and MVP boundaries |
| [Phase 2 – Architecture](docs/phase-2-architecture.md) | Architecture and design decisions |
| [Phase 3 – Database Design](docs/phase-3-database-design.md) | Database structure and relationships |
| [Phase 4 – Authentication](docs/phase-4-authentication.md) | Authentication, JWT, and security |
| [Phase 5 – Customer Profile & Addresses](docs/phase-5-customer-profile-and-addresses.md) | Customer profile and address management |
| [Phase 6 – Seller Management](docs/phase-6-seller-management.md) | Seller onboarding and role management |
| [Phase 7 – Catalog & Products](docs/phase-7-catalog-and-products.md) | Product, inventory, and moderation APIs |
| [Phase 8 – Cart & Wishlist](docs/phase-8-cart-and-wishlist.md) | Shopping cart and wishlist |
| [Phase 9 – Checkout & Orders](docs/phase-9-checkout-and-orders.md) | Checkout and customer orders |
| [Phase 10 – Payments & Fulfillment](docs/phase-10-payments-and-fulfillment.md) | Payment verification and seller fulfillment |
| [Phase 11 – Admin, Refunds & Reports](docs/phase-11-admin-refunds-and-reports.md) | Refunds, administration, and reports |
| [Frontend Roadmap](docs/frontend-roadmap.md) | Customer, seller, and admin frontend screens |

## 🔄 Future Enhancements

- COD refund and collection reconciliation workflows.
- Secure product image upload functionality.
- Further improvements to marketplace operations and user experience.

## 👨‍💻 Developer

**Balaji Gundabattini**

- GitHub: [balaji742](https://github.com/balaji742)
- LinkedIn: [Balaji Gundabatti](https://linkedin.com/in/balaji-gundabatti)

---

⭐ If you find this project interesting, feel free to explore the repository!
