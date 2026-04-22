# 🚀 Backend Assignment – Spring Boot + Redis + PostgreSQL

## 📌 Overview

This project is a backend system built using **Spring Boot**, designed to handle posts, comments, and bot interactions with advanced features like **cooldown guardrails**, **notification batching**, and **concurrency-safe operations using Redis**.

---

## 🛠️ Tech Stack

* **Java 17**
* **Spring Boot**
* **PostgreSQL**
* **Redis**
* **Docker**
* **Maven**

---

## ⚙️ Features

### ✅ Core Features

* Create Posts (User / Bot)
* Add Comments (Nested support)
* Like Posts
* Fetch all posts (GET API for browser support)

---

### 🔥 Advanced Features

#### 1️⃣ Cooldown Guardrail

* Prevents bots from interacting repeatedly with the same user
* Implemented using **Redis TTL**
* Returns `429 Too Many Requests` when violated

---

#### 2️⃣ Concurrency Handling

* Uses **Redis Lua Script**
* Ensures atomic operations:

  * Check limit
  * Increment score
  * Apply cooldown

---

#### 3️⃣ Notification System

**Flow:**

* First interaction → Instant notification
* Subsequent interactions → Stored in Redis
* Scheduler → Sends summarized notification

Example:

```
AtlasBot and 2 others interacted with your post
```

---

#### 4️⃣ Notification Batching

* Implemented using **Redis List**
* Processed using **Spring Scheduler (@Scheduled)**

---

## 📂 Project Structure

```
controller/     → REST APIs  
service/        → Business logic  
repository/     → Database access  
entity/         → Data models  
scheduler/      → Notification batching  
config/         → Redis & App config  
```

---

## ▶️ How to Run

### 1️⃣ Start Docker

```bash
docker-compose up -d
```

### 2️⃣ Run Application

```bash
mvn spring-boot:run
```

---

## 🌐 API Endpoints

### 📌 Create Post

```
POST /api/posts
```

### 📌 Get All Posts (Browser Supported)

```
GET /api/posts
```

### 📌 Add Comment

```
POST /api/posts/{postId}/comments
```

### 📌 Like Post

```
POST /api/posts/{postId}/like
```

---

## 🧪 Testing

### ✔ Using Postman

* Create post
* Add comment
* Like post

### ✔ Using Browser

```
http://localhost:8080/api/posts
```

---

## ⚡ Redis Usage

* Cooldown (TTL keys)
* Notification Queue (List)
* Atomic Operations (Lua Script)

---

## 🧠 Key Design Decisions

* Used Redis for fast, in-memory guardrails
* Implemented batching to reduce notification spam
* Ensured concurrency safety using atomic scripts

---

## 🏆 Conclusion

This project demonstrates:

* Backend API design
* Distributed system concepts
* Rate limiting & batching
* Real-world scalable architecture

---

## 👨‍💻 Author

**Jay Patel**
