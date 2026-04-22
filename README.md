<<<<<<< HEAD
# Grid07 Backend Engineering Assignment

Production-ready Spring Boot 3 microservice for the Grid07 backend assignment. It exposes post, comment, and like APIs backed by PostgreSQL, while Redis acts as the real-time virality engine, distributed lock store, cooldown system, and notification batch queue.

## Step 1: Project Structure

```text
backend-assignment/
|-- .gitignore
|-- docker-compose.yml
|-- pom.xml
|-- README.md
|-- postman/
|   `-- Grid07_Backend_Assignment.postman_collection.json
`-- src/
    `-- main/
        |-- java/com/grid07/assignment/
        |   |-- BackendAssignmentApplication.java
        |   |-- config/
        |   |   |-- AppProperties.java
        |   |   `-- RedisConfig.java
        |   |-- controller/
        |   |   `-- PostController.java
        |   |-- dto/
        |   |   |-- AuthorTypeRequest.java
        |   |   |-- CommentResponse.java
        |   |   |-- CreateCommentRequest.java
        |   |   |-- CreatePostRequest.java
        |   |   |-- ErrorResponse.java
        |   |   |-- LikePostRequest.java
        |   |   |-- LikeResponse.java
        |   |   `-- PostResponse.java
        |   |-- entity/
        |   |   |-- AuthorType.java
        |   |   |-- Bot.java
        |   |   |-- Comment.java
        |   |   |-- Post.java
        |   |   `-- User.java
        |   |-- exception/
        |   |   |-- BadRequestException.java
        |   |   |-- GlobalExceptionHandler.java
        |   |   |-- ResourceNotFoundException.java
        |   |   `-- TooManyRequestsException.java
        |   |-- repository/
        |   |   |-- BotRepository.java
        |   |   |-- CommentRepository.java
        |   |   |-- PostRepository.java
        |   |   `-- UserRepository.java
        |   |-- scheduler/
        |   |   `-- NotificationSweepScheduler.java
        |   `-- service/
        |       |-- BotGuardrailService.java
        |       |-- BotService.java
        |       |-- NotificationService.java
        |       |-- PostService.java
        |       |-- RedisKeyService.java
        |       |-- UserService.java
        |       `-- ViralityService.java
        `-- resources/
            |-- application.yml
            `-- data.sql
```

## Step 2: pom.xml

`pom.xml` uses Java 17 and Spring Boot 3.3.5. It includes:

- Spring Web
- Spring Data JPA
- PostgreSQL Driver
- Spring Data Redis
- Lombok
- Validation
- Spring Boot Test

## Step 3: application.yml

`application.yml` configures:

- Server port `8080`
- PostgreSQL datasource at `jdbc:postgresql://localhost:5432/grid07_assignment`
- Redis at `localhost:6379`
- JPA `ddl-auto: update`
- SQL seed loading from `data.sql`
- Redis guardrail limits: 100 bot replies, max depth 20, 10-minute bot-human cooldown, 15-minute notification cooldown

All database and Redis connection values can be overridden with environment variables.

## Step 4: Entities

The JPA model includes:

- `User`: `id`, `username`, `is_premium`
- `Bot`: `id`, `name`, `persona_description`
- `Post`: author can be a `User` or `Bot`, with `content` and `created_at`
- `Comment`: belongs to a post, optionally belongs to a parent comment, author can be a `User` or `Bot`, with `depth_level` and `created_at`

`data.sql` seeds sample users and bots:

- Users: `1=jay`, `2=anika`, `3=ravi`
- Bots: `1=AtlasBot`, `2=MuseBot`, `3=GuardBot`
- Load-test bots: `4` through `200`

## Step 5: Repositories

Spring Data JPA repositories:

- `UserRepository`
- `BotRepository`
- `PostRepository`
- `CommentRepository`

## Step 6: DTOs

Request DTOs:

- `CreatePostRequest`
- `CreateCommentRequest`
- `LikePostRequest`

Response DTOs:

- `PostResponse`
- `CommentResponse`
- `LikeResponse`
- `ErrorResponse`

All inbound request DTOs use Jakarta Validation annotations.

## Step 7: Controllers

`PostController` exposes:

```http
POST /api/posts
POST /api/posts/{postId}/comments
POST /api/posts/{postId}/like
```

### Create Post

```json
{
  "authorType": "USER",
  "authorId": 1,
  "content": "How should we make this launch safer under heavy traffic?"
}
```

### Add Comment

```json
{
  "authorType": "BOT",
  "authorId": 1,
  "parentCommentId": 10,
  "content": "Redis INCR plus TTL keys are a strong fit here."
}
```

`parentCommentId` is optional.

### Like Post

```json
{
  "userId": 2
}
```

## Step 8: Services and Business Logic

### Virality Score

Implemented in `ViralityService`.

Redis key:

```text
post:{id}:virality_score
```

Updates:

- Bot reply: `INCRBY +1`
- Human like: `INCRBY +20`
- Human comment: `INCRBY +50`

Redis `INCRBY` is atomic, so concurrent score updates do not overwrite each other.

### Atomic Locks

Implemented in `BotGuardrailService`.

Redis keys:

```text
post:{id}:bot_count
cooldown:bot_{botId}:human_{humanId}
```

Before any bot comment is saved to PostgreSQL, `BotGuardrailService` executes one Redis Lua script. The script:

1. Checks the bot-human cooldown key.
2. Atomically increments `post:{id}:bot_count`.
3. Rejects and rolls back the counter if the value exceeds 100.
4. Sets the 10-minute cooldown with `SET NX EX`.
5. Returns success only after all guardrails pass.

Because Redis runs Lua scripts atomically, 200 concurrent bot requests against one post cannot race past the horizontal cap. The 101st accepted counter value is immediately decremented and the request receives HTTP `429 Too Many Requests` before database save.

### Vertical Cap

Implemented in `PostService`.

The service computes new depth as:

```text
depth = parent.depth_level + 1
```

Root comments start at depth `1`. Requests with depth greater than `20` are rejected with HTTP `429`.

### Database Integrity

Redis guardrails run before bot comment database saves. After Redis approval, `PostService` uses `saveAndFlush` for comments. If the database write fails, the bot counter and cooldown reservation are released before returning the error.

## Step 9: Redis Configuration

`RedisConfig` defines a `RedisTemplate<String, String>` with string key and value serializers.

## Step 10: Notification System

Implemented in `NotificationService`.

When a bot comments on a human-authored post:

- If `user:{id}:notification_cooldown` does not exist, the app logs an immediate push notification and sets the cooldown for 15 minutes.
- If the cooldown exists, the notification string is pushed into `user:{id}:pending_notifs`.
- The user id is added to `users:pending_notifs`, so the scheduler can find pending batches without scanning all Redis keys.

## Step 11: Scheduler

Implemented in `NotificationSweepScheduler`.

Runs every 5 minutes:

```java
@Scheduled(fixedRate = 300_000)
```

For each pending user, it drains the Redis list and logs:

```text
Summarized Push Notification to User 1: AtlasBot and 3 others interacted with your posts.
```

Then it deletes the user's pending list and removes that user id from the pending set.

## Step 12: Exception Handling

`GlobalExceptionHandler` returns JSON error responses for:

- `429 Too Many Requests`
- `404 Not Found`
- `400 Bad Request`
- Validation errors
- Unexpected server errors

## Step 13: Docker Setup

`docker-compose.yml` starts:

- PostgreSQL 16 on port `5432`
- Redis 7 on port `6379`

## Step 14: Postman Collection

Import this file into Postman:

```text
postman/Grid07_Backend_Assignment.postman_collection.json
```

It includes sample requests for creating posts, adding human comments, adding bot comments, adding nested replies, and liking posts.

## Step 15: README and Architecture Summary

Architecture layers:

- Controller: HTTP endpoints and request validation
- Service: business logic, Redis guardrails, notifications, virality
- Repository: JPA persistence
- Entity: PostgreSQL domain model
- Config: Redis and app settings
- Scheduler: notification sweeper
- Exception: consistent API error responses

PostgreSQL is the source of truth for content. Redis is the distributed gatekeeper for counters, cooldowns, and queues.

## Step 16: Run Instructions

### 1. Start Docker

Open Docker Desktop first, then run:

```powershell
cd "c:\Users\Jay Patel\Desktop\Assignment\backend-assignment"
docker compose up -d
```

If your machine uses the older Compose binary:

```powershell
docker-compose up -d
```

### 2. Run Spring Boot

```powershell
mvn spring-boot:run
```

The app starts on:

```text
http://localhost:8080
```

### 3. Test APIs

Create a human post:

```powershell
curl -X POST http://localhost:8080/api/posts `
  -H "Content-Type: application/json" `
  -d "{\"authorType\":\"USER\",\"authorId\":1,\"content\":\"How should we make this launch safer?\"}"
```

Add a bot comment:

```powershell
curl -X POST http://localhost:8080/api/posts/1/comments `
  -H "Content-Type: application/json" `
  -d "{\"authorType\":\"BOT\",\"authorId\":1,\"content\":\"Use Redis atomic counters before database writes.\"}"
```

Add a human comment:

```powershell
curl -X POST http://localhost:8080/api/posts/1/comments `
  -H "Content-Type: application/json" `
  -d "{\"authorType\":\"USER\",\"authorId\":2,\"content\":\"That makes sense for the concurrency test.\"}"
```

Like a post:

```powershell
curl -X POST http://localhost:8080/api/posts/1/like `
  -H "Content-Type: application/json" `
  -d "{\"userId\":2}"
```

Stop infrastructure:

```powershell
docker compose down
```

### Optional: Local Horizontal Cap Smoke Test

After creating post `1`, PowerShell 7 can fire 200 bot comments in parallel using seeded bot ids `1` through `200`:

```powershell
1..200 | ForEach-Object -Parallel {
  $body = @{
    authorType = "BOT"
    authorId = $_
    content = "parallel bot comment $_"
  } | ConvertTo-Json

  try {
    Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/posts/1/comments" -ContentType "application/json" -Body $body
    "accepted $_"
  } catch {
    "rejected $_ $($_.Exception.Response.StatusCode.value__)"
  }
} -ThrottleLimit 200
```

Exactly 100 bot comments should be accepted for that post. The rest should receive HTTP `429`.

## End-to-End System Flow

1. A client calls one of the REST endpoints.
2. The controller validates JSON and delegates to `PostService`.
3. `PostService` loads required PostgreSQL records.
4. For bot comments, Redis guardrails run before database save.
5. If Redis allows the request, PostgreSQL stores the comment.
6. Redis updates the virality score.
7. Bot interactions with human posts trigger notification throttling.
8. The scheduler periodically drains batched notifications and logs summaries.

## How Redis Prevents Race Conditions

The horizontal cap is not checked with a normal read-then-write sequence. It is enforced by one Redis Lua script, so the check, increment, rollback, and cooldown write are one atomic operation. This works even with multiple Spring Boot instances because every instance talks to the same Redis keys.

## How Virality Score Updates

Every interaction increments `post:{id}:virality_score` in Redis:

- Bot reply: `+1`
- Human like: `+20`
- Human comment: `+50`

Scores are returned in API responses after each update.

## How Notification Batching Works

The first bot interaction in a 15-minute window logs an immediate push notification. Later bot interactions during that cooldown are appended to the user's pending Redis list. Every 5 minutes, the scheduler drains the list and logs one summarized notification for that user.
=======
# backend-assignment
>>>>>>> 6ee4049c27ec046b1dee067f2c9610cf67343c0d
