# Event Ledger - Microservices Assessment

## Overview

Event Ledger is a distributed microservices-based financial transaction processing system.

The system consists of two independently runnable services:

1. **Event Gateway API (Public-facing)**
   Accepts transaction events, validates requests, ensures idempotency, stores event data, and forwards transactions to the Account Service.

2. **Account Service (Internal)**
   Manages account balances, transaction history, and account-level queries.

The services communicate synchronously through REST APIs.

---

## Architecture

```text
Browser / Client
       |
       v
Event Gateway API (8080)
       |
       | REST API (Feign Client)
       v
Account Service (8081)
```

### Service Responsibilities

### Event Gateway API

* Accepts financial transaction events
* Validates request payloads
* Prevents duplicate event processing (Idempotency)
* Stores event history
* Calls Account Service synchronously
* Implements resiliency using Circuit Breaker

### Account Service

* Applies account transactions
* Computes balances
* Maintains transaction history
* Supports account-level queries

---

## Tech Stack

* **Java 17**
* **Spring Boot**
* **Spring Data JPA**
* **H2 Database**
* **OpenFeign**
* **Resilience4j Circuit Breaker**
* **Lombok**
* **Maven**
* **Actuator (Health Monitoring)**

---

## Features Implemented

### Core Functionality

* Event submission
* Event retrieval
* Account balance calculation
* Transaction history
* Validation handling

### Idempotency

Duplicate event submissions using the same `eventId` are rejected to prevent duplicate processing and balance modification.

### Out-of-Order Event Handling

Events may arrive out of chronological order. Events are always returned ordered by `eventTimestamp`.

### Balance Computation

Balance is calculated as:

```text
Total CREDIT - Total DEBIT
```

### Distributed Tracing

A trace ID is generated in the Gateway Service and propagated to the Account Service using HTTP headers.

### Resiliency

Implemented **Circuit Breaker Pattern** using Resilience4j to gracefully handle Account Service failures.

### Graceful Degradation

When Account Service is unavailable:

* `POST /events` returns `503 Service Unavailable`
* Event retrieval APIs continue working from local Gateway database
* Balance APIs return meaningful errors

### Health Checks

Health endpoints are available using Spring Boot Actuator.

---

## Project Structure

```text
event-ledger
│
├── event-gateway-service
│
├── account-service
│
└── README.md
```

---

## API Endpoints

### Event Gateway API (Port: 8080)

#### Create Event

```http
POST /events
```

#### Get Event by ID

```http
GET /events/{eventId}
```

#### Get Events by Account

```http
GET /events?accountId={accountId}
```

#### Health Check

```http
GET /actuator/health
```

---

### Account Service (Port: 8081)

#### Apply Transaction

```http
POST /accounts/{accountId}/transactions
```

#### Get Account Details

```http
GET /accounts/{accountId}
```

#### Get Account Balance

```http
GET /accounts/{accountId}/balance
```

#### Health Check

```http
GET /actuator/health
```

---

## Prerequisites

Before running the project, ensure the following are installed:

* Java 17
* Maven
* IntelliJ IDEA (optional)

---

## How to Run the Application

### Step 1: Clone Repository

```bash
git clone <your-github-repository-url>
```

---

### Step 2: Start Account Service

Navigate to:

```text
account-service
```

Run:

```bash
mvn spring-boot:run
```

Service starts on:

```text
http://localhost:8081
```

---

### Step 3: Start Event Gateway Service

Navigate to:

```text
event-gateway-service
```

Run:

```bash
mvn spring-boot:run
```

Service starts on:

```text
http://localhost:8080
```

---

## Example Event Payload

```json
{
  "eventId": "evt-001",
  "accountId": "acct-123",
  "type": "CREDIT",
  "amount": 150.00,
  "currency": "USD",
  "eventTimestamp": "2026-05-15T14:02:11Z"
}
```

---

## Running Tests

Execute:

```bash
mvn test
```

---

## Resiliency Pattern Choice

**Circuit Breaker Pattern** was implemented using Resilience4j.

### Why Circuit Breaker?

When the Account Service becomes unavailable, repeated calls from Gateway can waste resources and degrade performance.

The circuit breaker temporarily stops calls to the failing service and returns a controlled response (`503 Service Unavailable`) until the downstream service becomes healthy again.

This improves system stability and fault tolerance.

---

## Assumptions

* Currency conversion is not handled.
* Event uniqueness is enforced using `eventId`.
* H2 in-memory database is used for simplicity.

---

## Author

**Durga Bhavani Devanaboyina**