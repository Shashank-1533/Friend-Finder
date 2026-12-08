# Friend Finder (Interest-Based Social Networking App)

A full-stack **Interest-Based Friend Finder** web application built with **Java 17**, **Spring Boot 3**, **Hibernate / Spring Data JPA**, **H2 / MySQL**, and a glassmorphism **HTML/CSS/JavaScript** frontend.

Users can register, add personal interests, discover ranked friend matches based on shared interests and mutual connections, send/accept/reject friend requests, chat with text or images, block/report users, climb the activity leaderboard, and manage accounts via an Admin dashboard.

---

## Features

- **User Authentication & Security**: Registration and login backed by `BCryptPasswordEncoder` password hashing.
- **Interest-Based Smart Matching**: Suggests and ranks potential friends by combining shared interests and mutual friend connections (`Match Score`), plus keyword search by name or interest.
- **Friend Request Workflow**: Send, accept, reject, and remove friends with email notification hooks (`EmailService` with mock fallback when SMTP is not configured).
- **Messaging & Image Sharing**: One-to-one chat with text and Base64 image attachments, unread badge indicators, and polling updates.
- **Simulated Cross-Tab Calling**: Browser `localStorage` + `storage` event call simulation between logged-in tabs.
- **Activity Score & Leaderboard**: Points awarded for logins (`+1`), messages (`+5`), and profile picture uploads (`+10`), displayed in the Top 5 Active Users leaderboard.
- **Safety & Moderation**: Two-way user blocking (removes friendships/requests and prevents discovery/messaging), user reporting, and an Admin panel to inspect reported users, remove images, or delete accounts.

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 17, Spring Boot 3.2.5, Spring Web (REST APIs), Spring Validation, Spring Mail, Spring Security Crypto (`BCrypt`) |
| **Persistence / ORM** | Hibernate, Spring Data JPA |
| **Database** | H2 In-Memory Database (default demo mode + `/h2-console`), MySQL (`mysql-connector-j` ready) |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (`fetch` API) |
| **Build & Test** | Apache Maven, JUnit 5, Spring Boot Test (`MockMvc`) |

---

## Project Structure

```text
Friend_Finder-main/
├── src/
│   ├── main/
│   │   ├── java/com/friendfinder/
│   │   │   ├── FriendFinderApplication.java   # Entry point & demo data seeder
│   │   │   ├── config/                        # PasswordEncoder & GlobalExceptionHandler
│   │   │   ├── controller/                    # REST controllers (Auth, User, Interest, Match, Friend, Message, Admin)
│   │   │   ├── dto/                           # Request/Response DTOs
│   │   │   ├── model/                         # JPA entities (User, Interest, FriendRequest, Message)
│   │   │   ├── repository/                    # Spring Data JPA repositories
│   │   │   └── service/                       # Business logic (Matching, FriendRequest, User, Admin, Email)
│   │   └── resources/
│   │       ├── application.properties         # Server port, H2/Hibernate & Mail config
│   │       └── static/                        # Frontend SPA (index.html, app.js, style.css)
│   └── test/java/com/friendfinder/
│       └── FriendFinderApplicationTests.java  # Integration tests (MockMvc)
├── Documentation/                             # Project report
├── SQL File/                                  # MySQL schema reference (FriendFinder_SqlFile.pdf)
└── pom.xml                                    # Maven configuration
```

---

## Prerequisites

- **Java 17** or higher (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`) or the included Maven Wrapper (`mvnw.cmd` / `./mvnw`)

---

## Getting Started

### 1. Clone the Repository
```bash
git clone https://github.com/Shashank-1533/Friend-Finder.git
cd Friend-Finder
```

### 2. Run Tests
```bash
mvn clean test
```

### 3. Run the Application
```bash
mvn spring-boot:run
```
On startup, `FriendFinderApplication` automatically seeds 11 demo users into the H2 database.

### 4. Open in Browser
- **Application**: `http://localhost:8085`
- **H2 Database Console**: `http://localhost:8085/h2-console`
  - **JDBC URL**: `jdbc:h2:mem:testdb`
  - **Username**: `sa`
  - **Password**: `password`

---

## Demo Credentials

- **Seeded Users** (password for all demo users is `123`):
  - `tejuuuu@test.com` / `123`
  - `krishnasree@test.com` / `123`
  - `usha@test.com` / `123`
  - `nehaa@test.com` / `123`
  - `alex@test.com` / `123`
- **Admin Tab**:
  - `admin@test.com` / `admin`

---

## Key REST API Endpoints

| Area | Method & Endpoint | Description |
| --- | --- | --- |
| **Auth** | `POST /api/auth/register` | Register a new user |
| **Auth** | `POST /api/auth/login` | Authenticate user and return profile DTO |
| **Interests** | `POST /api/interests/add` | Add an interest to a user |
| **Interests** | `DELETE /api/interests/remove` | Remove an interest from a user |
| **Matching** | `GET /api/matches/suggest` | Get ranked friend suggestions |
| **Matching** | `GET /api/matches/search` | Search users by name or interest |
| **Friends** | `POST /api/friends/request` | Send a friend request |
| **Friends** | `POST /api/friends/accept` | Accept a pending friend request |
| **Friends** | `POST /api/friends/reject` | Reject a pending friend request |
| **Friends** | `GET /api/friends/list` | List current friends |
| **Friends** | `DELETE /api/friends/remove` | Unfriend a user |
| **Messages** | `POST /api/messages/send` | Send a text or image message |
| **Messages** | `GET /api/messages/history` | Fetch conversation history |
| **Users** | `POST /api/users/{userId}/upload-pfp` | Upload Base64 profile picture |
| **Users** | `POST /api/users/{userId}/block/{blockId}` | Block a user |
| **Users** | `POST /api/users/{userId}/report/{reportedId}` | Report a user |
| **Users** | `GET /api/users/leaderboard` | Top 5 active users |
| **Admin** | `GET /api/admin/users` | List all users & report counts |
| **Admin** | `DELETE /api/admin/users/{id}` | Delete a user and associated records |

---

## Switching from H2 to MySQL

To persist data in MySQL instead of the in-memory H2 database:
1. Create the database schema (see `SQL File/FriendFinder_SqlFile.pdf` or let Hibernate generate tables).
2. Update `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/friendfinder?createDatabaseIfNotExist=true
   spring.datasource.driverClassName=com.mysql.cj.jdbc.Driver
   spring.datasource.username=YOUR_MYSQL_USER
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   spring.jpa.hibernate.ddl-auto=update
   ```
