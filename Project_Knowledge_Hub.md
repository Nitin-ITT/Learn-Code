# **Project Knowledge Hub** 

## **PROJECT DESCRIPTION** 

The Project Knowledge Hub is a backend-driven application designed to simplify project onboarding by bringing scattered project knowledge into one searchable, organized and maintainable catalog. 

The system addresses common real-world onboarding challenges such as: 

- Finding project knowledge spread across documents, chats, shared drives and KT recordings 

- Knowing where to start when joining a project 

- Knowing which resources are reliable and up to date 

- Knowing who owns a resource and whom to contact 

- Tracking onboarding progress 

- Reporting outdated or missing information 

- Keeping knowledge current through ownership and review dates 

- Reducing repeated explanations by experienced team members 

The application is built to production standards. The first release pairs a **Spring Boot REST API** backed by a MySQL database with a **Java console client** that communicates with the backend over HTTP/JSON, so transitioning to a web application (React) later requires only adding the browser front end. All code follows clean code practices. 

The application acts as a centralized platform where multiple projects can maintain a catalog of links and details for their documents and KT videos. The files themselves stay on the existing approved platforms; the hub stores only titles, descriptions, categories, types, links, owners and review dates. 

This project is intentionally designed to simulate real-world backend engineering challenges involving: 

- Multi-project data separation 

- Role-based access control 

- Search and filtering logic 

- Rule-based review tracking 

- Feedback and resolution workflows 

- Per-user progress tracking 

- Extensible architecture 

- Modular system design 

- Production concerns: security, performance, reliability and monitoring 

- Clean, maintainable code and a design that can grow into a web application 

- External API integration (AI and notifications, in later complexity levels) 

## **BUSINESS PROBLEM STATEMENT** 

When someone joins a project, the information they need often already exists, but new joiners and teams frequently face operational and coordination issues such as: 

1. Project knowledge scattered across documents, chats, shared drives and KT recordings 

2. No clear starting point or sequence for new joiners 

3. Uncertainty about which resources are reliable or current 

4. Outdated setup instructions and broken links 

5. Unknown owners and no one to contact 

6. Duplicate or outdated resources with no owner or review date 

7. Long KT recordings with no way to find the relevant part 

8. No way to track onboarding progress 

9. No simple way to report outdated or missing information 

10. Experienced team members repeatedly explaining the same things 

This application solves these problems by providing a centralized and extensible platform for project knowledge discovery, onboarding and maintenance. 

## **USER ROLES** 

Every user logs in, and roles are assigned per project. The same person can be a New Joiner in one project and a Knowledge Owner in another. 

There is no self-registration. Users are added to a project by an Administrator or a Knowledge Owner: 

|**Added by**|**Can add**|
|---|---|
|Administrator|Knowledge Owners and New Joiners|
|Knowledge Owner|New Joiners|
|New Joiner|No one|

For now, the person who adds a user creates that user's initial password, and every user can later change their own password. The first Administrator account is created when the system is set up. 

### **1. New Joiner** 

A fresher, a new hire, or an experienced member moving to a project. 

#### **Permissions** 

- Browse knowledge categories 

- Search and filter resources 

- View resource details, owner and last-reviewed date 

- Open resource links 

- View the onboarding checklist and mark tasks complete 

- Report outdated or missing information 

- Change their own password 

### **2. Knowledge Owner** 

A team member responsible for specific resources, such as a tech lead, senior developer or subject matter expert. 

#### **Permissions** 

- Add resources (documents and KT videos) 

- Update the resources assigned to them 

- Add categories 

- View resources due for review and mark them as reviewed 

- Review feedback reports on their resources 

- Resolve reports 

- Search and browse all resources in the project 

- Add New Joiners to their projects and create their initial passwords 

- Change their own password 

### **3. Administrator** 

Manages the project setup, users and the quality of the catalog. Typically a project manager, team lead or scrum master. 

#### **Permissions** 

- Create and manage projects 

- Add Knowledge Owners and New Joiners to the project and create their initial passwords 

- Remove members and change their roles 

- Rename, merge or delete categories 

- Assign and reassign resource ownership 

- Manage the onboarding checklist 

- View all resources and reports in the project 

- Handle missing-information requests that are not tied to a resource 

- Change their own password 

## **APPLICATION MODULES** 

|**Module**|**Description**|
|---|---|
|Authentication|Login, password change and session handling|
|Project Management|Create and manage projects and their members|
|User & Role Management|Add users to a project, set initial passwords and assign project roles|
|Category Management|Create and manage knowledge categories|
|Resource Management|Add, update and view documents and KT videos|
|Search & Filtering|Find resources by keyword, category and type|
|Onboarding Checklist|Ordered onboarding tasks with per-user progress|
|Ownership & Review Tracking|Track owners, last-reviewed dates and items due for review|
|Feedback & Reporting|Report outdated or missing information and resolve it|



## **APPLICATION FLOW** 

### **Application Login Flow** 

1. User launches the application 

2. System shows the start menu: Login or Exit 

3. User enters email and password (the password is not displayed while typing, where the console supports it) 

4. On successful authentication, the system starts a session for the user 

5. If the user's password was set by someone else, the system requires a password change before anything else 

6. User selects a project from the projects they belong to 

7. The menu for the user's role in that project is shown, with the dashboard information for that role 

8. Logout ends the session; Exit closes the application gracefully 

### **User Onboarding Flow (Adding a User)** 

1. Administrator or Knowledge Owner opens the project's member list 

2. Enters the new user's name, email and role, and creates an initial password 

3. System checks that the adder may add that role (Administrator: Knowledge Owner or New Joiner; Knowledge Owner: New Joiner only) 

4. System creates the account, or adds the existing user if the email already has an account, and stores the password only as a hash 

5. The adder gives the new user their email and initial password 

6. The new user logs in and is asked to set their own password 

### **Change Password Flow** 

1. A logged-in user chooses Change Password 

2. Enters the current password and the new password 

3. System verifies the current password and checks the new one against the password rules 

4. System stores the new password as a hash, and the user continues with it 

### **Dashboard Flow** 

After selecting a project, the dashboard depends on the user’s role in that project. 

- **New Joiner:** onboarding progress, knowledge categories, recently added resources 

- **Knowledge Owner:** my resources, items due for review, open reports 

- **Administrator:** members and roles, categories, resources without an owner, open reports 

### **Project Setup Flow** 

1. Administrator creates a project 

2. Adds Knowledge Owners and New Joiners, creates their initial passwords and assigns their roles 

3. Creates the initial categories 

4. Creates the onboarding checklist and links each task to a resource 

5. System validates the setup data 

### **Resource Management Flow** 

1. Knowledge Owner selects the project 

2. Adds resource details: title, description, type (document or KT video), category and link 

3. System validates the resource data 

4. System sets the owner and last-reviewed date 

5. Resource becomes searchable for all project members 

### **Search and Browse Flow** 

1. User browses categories or enters a keyword 

2. User optionally filters by category and resource type 

3. System returns matching resources from the selected project only 

4. User opens a resource to see its details, owner, last-reviewed date and link 

5. Resources past the review interval are flagged as due for review 

### **Onboarding Checklist Flow** 

1. New Joiner opens the onboarding checklist 

2. System shows the ordered tasks with the linked resources and the joiner’s progress 

3. Joiner opens a linked resource and completes the task 

4. Joiner marks the task complete 

5. System saves the progress and updates the completion count 

### **Feedback Flow** 

1. New Joiner finds outdated information or a missing topic 

2. Joiner submits a report (type OUTDATED or MISSING) with a description 

3. System creates the report with status OPEN and sends it to the resource owner 

4. Knowledge Owner reviews the report and updates the resource 

5. Owner resolves the report; status becomes RESOLVED and the last-reviewed date is updated 

## **CONSOLE MENUS (PHASE 1)** 

The console application guides each user through numbered menus. Users pick items from numbered lists, so they never type record IDs. After login and project selection, the menu depends on the user's role in that project. 

### **Start Menu** 

```
1. Login
2. Exit
```

### **New Joiner Menu** 

```
1. My onboarding checklist
2. Browse categories
3. Search resources
4. Report outdated or missing information
5. Change password
6. Switch project
7. Logout
```

### **Knowledge Owner Menu** 

```
1. Add resource
2. My resources
3. Resources due for review
4. Review feedback reports
5. Add category
6. Browse categories
7. Search resources
8. Add new joiner
9. Change password
10. Switch project
11. Logout
```

### **Administrator Menu** 

```
1. Manage members (add, remove, change role)
2. Manage categories (add, rename, merge, delete)
3. Manage resources and ownership
4. Manage onboarding checklist
5. View open reports
6. Create project
7. Browse and search resources
8. Change password
9. Switch project
10. Logout
```

## **MAIN FEATURES** 

### **1. Central Knowledge Repository** 

Users can: 

- Add resources with title, description, type, category and link 

- View and update resource details 

- Store KT video and document references in one catalog 

### **2. Search and Filtering** 

#### Users can: 

- Search by keyword in titles and descriptions 

- Filter by category 

- Filter by resource type (document or KT video) 

### **3. Knowledge Categories** 

- Group resources under topics such as Setup, Architecture and Processes 

- Knowledge Owners and Administrators can add categories 

- Administrators can rename, merge or delete categories 

### **4. Onboarding Checklist** 

- Ordered onboarding tasks linked to resources 

- Per-user completion tracking 

- Progress saved between sessions 

### **5. Ownership and Review Tracking** 

Every resource shows: 

- Owner 

- Last-reviewed date 

- Due-for-review flag when the last review is older than the review interval 

### **6. Reporting Outdated or Missing Information** 

- Joiners report outdated or missing information 

- Owners review and resolve reports 

- Resolved reports update the resource’s last-reviewed date 

### **7. Multi-Project Support** 

- Multiple projects in one system 

- Resources, categories, checklists and reports belong to a project 

- Users see only the projects they are members of 

### **8. User Management and Passwords** 

- No self-registration; users are added by an Administrator or a Knowledge Owner 

- Administrators add Knowledge Owners and New Joiners; Knowledge Owners add New Joiners 

- For now, the person adding a user creates that user's initial password 

- Every user can change their own password 

- Passwords are stored only as hashes 

### **9. Role-Based Access** 

- Login with email and password, and a session for the logged-in user (token-based JWT security arrives with the web application) 

- Roles assigned per project: New Joiner, Knowledge Owner, Administrator 

- Actions allowed or denied based on the user’s role in the project 

### **10. Persistent Storage** 

- Resources, progress and reports are stored in a MySQL database 

- Schema changes are managed through versioned migrations 

- Data survives application restarts and redeployments 

## **TECHNOLOGY STACK** 

The first release is a Spring Boot 3 REST API backed by MySQL 8, paired with a Java console client (`java.net.http.HttpClient`) that consumes the REST API using JWT authentication. Services, repositories, Flyway migrations, and the REST API all carry forward unchanged when the React web front end (Phase 2) is added. The Phase column refers to the DEVELOPMENT PLAN. 

|**Layer**|**Technology**|**Purpose**|**Phase**|
|---|---|---|---|
|Language|Java 17 / 21 (LTS)|Application code with object-oriented design|1|
|User interface|Console client (`HttpClient`, `Scanner`, `System.console()`)|Text-based menus calling the REST API over HTTP/JSON|1|
|Database|MySQL 8 (InnoDB, utf8mb4)|Production relational database|1|
|Database access|JDBC with HikariCP, prepared statements|Repository layer and connection pooling|1|
|Schema migration|Flyway|Versioned, repeatable database changes|1|
|Password hashing|BCrypt|Storing passwords safely|1|
|Configuration|Properties file and environment variables|Database settings and secrets kept out of source code|1|
|Logging|SLF4J with Logback|Application logs|1|
|Code quality|Checkstyle, SpotBugs, SonarLint|Enforcing the clean code standards|1|
|Build|Maven (with Maven Wrapper)|Dependency management and builds|1|
|Version control and CI|Git, GitHub Actions|Branch workflow, automated build and quality checks|1|
|Local environment|Docker Compose|The same MySQL for every developer|1|
|Framework|Spring Boot 3|REST API, dependency injection, configuration|1|
|API layer|Spring Web, Bean Validation|REST controllers and request validation|1|
|Security|Spring Security, JWT|Token-based authentication, per-project role checks|1|
|API documentation|springdoc-openapi (Swagger UI)|Interactive API documentation|1|
|Web application|React|Single-page application that calls the same REST API|2|
|Web server|Nginx|Reverse proxy and HTTPS (TLS) termination|2|
|Monitoring|Spring Boot Actuator|Health checks and metrics|2|
|Email (Complexity Level 1)|Jakarta Mail (SMTP)|Email invitations and notifications|3|
|Scheduling (Complexity Level 1)|Spring scheduling|Daily review-reminder checks in the web application; in the console application, reminders appear at login|3|
|AI (Complexity Level 2)|Google Gemini or Groq through adapters|Knowledge assistant, summaries and gap suggestions|4|

System.console() returns null in some IDEs; in that case the application falls back to ordinary input, which is acceptable for development only. React is a proposal for the web application; because Phase 2 exposes a REST API, any client can be used. 

## **SYSTEM ARCHITECTURE** 

Phase 1 uses a REST-first layered architecture. The console client communicates with the Spring Boot REST API over HTTP/JSON using JWTs, while all business rules live in the service layer. Moving to the web application in Phase 2 simply adds a React client in front of the same REST API. 

### **Phase 1: REST API + Console Client** 

```
User at the console
    ↓   keyboard input and printed text
Console client       HttpClient + JSON, holds JWT, no business rules
    ↓   HTTP, JSON, Authorization: Bearer <JWT>
Spring Boot REST API
  ├── Security filter    validates the JWT and sets the caller identity
  ├── Controllers        HTTP handling, request validation, DTOs
  ├── Services           business rules, permission checks, transactions
  └── Repositories       SQL through JDBC, prepared statements only
    ↓   HikariCP connection pool
MySQL 8 (InnoDB)
```

### **Phase 2: Web Application** 

The React web application connects to the same Spring Boot REST API behind Nginx; controllers, services, repositories, and the database stay unchanged. 

```
Web application (React)
    ↓   HTTPS, JSON, Authorization: Bearer <JWT>
Nginx reverse proxy (TLS termination)
    ↓
Spring Boot REST API (same endpoints, security, services & repositories as Phase 1)
    ↓   JDBC (HikariCP connection pool)
MySQL 8 (InnoDB)

Later levels: SMTP server (email) and an AI provider (Gemini or Groq)
```

## **DATABASE DESIGN (MYSQL)** 

MySQL 8 with the InnoDB engine and the utf8mb4 character set is the production database. The schema is created and changed only through versioned Flyway migration scripts, never by hand. Primary keys are UUIDs, so record IDs cannot be guessed or counted. 

### **Core tables** 

|**Table**|**Key columns**|**Indexes and constraints**|
|---|---|---|
|users|id, name, email, password_hash, must_change_password, created_by, created_at|Unique email|
|projects|id, name, description, review_interval_days (default 90), created_at|Primary key|
|project_members|project_id, user_id, role (NEW_JOINER, KNOWLEDGE_OWNER, ADMIN), added_by, created_at|Primary key (project_id, user_id); foreign keys to projects and users|
|categories|id, project_id, name|Unique (project_id, name)|
|resources|id, project_id, category_id, owner_id, title, description, type, link, last_reviewed, created_at, updated_at|Index (project_id, category_id); index (project_id, last_reviewed); FULLTEXT (title, description)|
|checklist_items|id, project_id, position, title, resource_id (optional)|Index (project_id, position)|
|user_progress|user_id, item_id, completed_at|Primary key (user_id, item_id)|
|feedback_reports|id, project_id, resource_id (optional), reported_by, type, message, status, created_at, resolved_at, resolved_by|Index (project_id, status); index (resource_id)|

Complexity Level 1 adds tables for KT timestamps, FAQs, glossary terms, team directory details, onboarding paths and notifications. Complexity Level 2 adds tables for AI summary drafts. 

### **Design Rules** 

- **Project separation:** every project-owned table carries a project_id, and every query filters by it. 

- **Integrity:** foreign keys are enforced, and the allowed values for type, role and status are validated by the application and the database. 

- **Transactions:** multi-step actions run in one transaction. Resolving a report updates the report and the resource's last-reviewed date together; merging categories moves the resources and deletes the old category together. 

- **Search:** keyword search uses the FULLTEXT index. Terms shorter than three characters, such as "KT", are ignored by FULLTEXT, so the search falls back to LIKE for them. 

- **Calculated values:** the due-for-review flag is calculated from last_reviewed and the project's review interval and is not stored. 

- **Menus:** console menus show numbered lists, so users never type record IDs. 

- **Passwords:** stored only as BCrypt hashes, never in plain text. An initial password entered by an Administrator or Knowledge Owner is hashed immediately and is never shown or returned again. 

## **REST API DESIGN (PHASE 1 BACKEND & PHASE 2 WEB)** 

The REST API is built in Phase 1 so that the console client consumes it immediately and the Phase 2 web application can reuse the exact same endpoints without backend changes. The conventions below apply to every endpoint. 

|**Convention**|**Rule**|
|---|---|
|Style|Resource-based URLs with nouns (for example /projects/:projectId/resources), standard HTTP methods, JSON request and response bodies.|
|Versioning|Every endpoint starts with /api/v1, so future changes can ship as /api/v2 without breaking existing clients.|
|Authentication|Users log in with email and password and receive a JWT, which the client sends in the Authorization: Bearer header. Access tokens are short-lived. There is no self-registration endpoint.|
|Authorization|Each request checks the user's role in the project named in the URL, on the server, every time.|
|Project scope|Project data is always addressed through /projects/:projectId. Access to a project the user does not belong to is refused.|
|Pagination|List and search endpoints accept page, size and sort parameters and return the page number, size and total count.|
|Validation|Request bodies are validated; invalid input returns 400 with the list of problems.|
|Documentation|OpenAPI specification and Swagger UI generated from the code.|
|CORS|Only the web client's origin is allowed.|

### **HTTP Status Codes** 

|**Code**|**Used when**|
|---|---|
|200 OK|A read or update succeeded.|
|201 Created|A resource, category, report or member was created.|
|204 No Content|A delete succeeded.|
|400 Bad Request|The request body or parameters failed validation.|
|401 Unauthorized|The token is missing, invalid or expired.|
|403 Forbidden|The user is not a member of the project, their role does not allow the action, or they must change their password first.|
|404 Not Found|The record does not exist in this project.|
|409 Conflict|The action clashes with existing data, such as a duplicate category name.|
|500 Internal Server Error|An unexpected server error. The details are logged, not returned.|

### **Standard Error Response** 

Every error uses the same JSON shape, so clients handle them in one way. 

```json
{
  "timestamp": "2026-12-11T10:15:30Z",
  "status": 403,
  "error": "FORBIDDEN",
  "message": "Your role in this project does not allow this action",
  "path": "/api/v1/projects/project_uuid/resources"
}
```

### **API Endpoints** 

"Any member" means any user who belongs to the project. 

|**Method**|**Endpoint**|**Purpose**|**Allowed**|
|---|---|---|---|
|POST|/api/v1/auth/login|Log in and receive a JWT|Public|
|GET|/api/v1/users/me|View own profile, projects with roles, and whether a password change is required|Any logged-in user|
|PUT|/api/v1/users/me|Update own profile (name)|Any logged-in user|
|PUT|/api/v1/users/me/password|Change own password (current password required)|Any logged-in user|
|POST|/api/v1/projects|Create a project (the creator becomes its ADMIN)|ADMIN, including the initial Administrator account|
|GET|/api/v1/projects|List the user's projects|Any logged-in user|
|PUT, DELETE|/api/v1/projects/:projectId|Update or delete a project|ADMIN|
|POST|/api/v1/projects/:projectId/members|Add a user to the project with a role and an initial password|ADMIN (adds KNOWLEDGE_OWNER or NEW_JOINER); KNOWLEDGE_OWNER (adds NEW_JOINER only)|
|PUT, DELETE|/api/v1/projects/:projectId/members/:userId|Change a member's role or remove the member|ADMIN|
|GET|/api/v1/projects/:projectId/categories|List categories|Any member|
|POST|/api/v1/projects/:projectId/categories|Add a category|KNOWLEDGE_OWNER, ADMIN|
|PUT, DELETE|/api/v1/projects/:projectId/categories/:categoryId|Rename or delete a category|ADMIN|
|POST|/api/v1/projects/:projectId/categories/:categoryId/merge|Merge a category into another|ADMIN|
|GET|/api/v1/projects/:projectId/resources|Search and filter resources (keyword, category, type, page)|Any member|
|GET|/api/v1/projects/:projectId/resources/:resourceId|View resource details|Any member|
|POST|/api/v1/projects/:projectId/resources|Add a resource|KNOWLEDGE_OWNER, ADMIN|
|PUT, DELETE|/api/v1/projects/:projectId/resources/:resourceId|Update or delete a resource|Its owner, ADMIN|
|PUT|/api/v1/projects/:projectId/resources/:resourceId/owner|Assign or reassign the owner|ADMIN|
|GET|/api/v1/projects/:projectId/resources/due-for-review|List resources due for review|KNOWLEDGE_OWNER, ADMIN|
|PUT|/api/v1/projects/:projectId/resources/:resourceId/review|Mark a resource as reviewed|Its owner, ADMIN|
|GET|/api/v1/projects/:projectId/checklist|View the checklist with the user's progress|Any member|
|POST|/api/v1/projects/:projectId/checklist|Add a checklist task|ADMIN|
|PUT, DELETE|/api/v1/projects/:projectId/checklist/:itemId|Edit, reorder or delete a task|ADMIN|
|POST|/api/v1/projects/:projectId/checklist/:itemId/complete|Mark a task complete|NEW_JOINER|
|POST|/api/v1/projects/:projectId/reports|Report outdated or missing information|Any member|
|GET|/api/v1/projects/:projectId/reports?status=OPEN|List reports (an owner sees reports on their resources)|KNOWLEDGE_OWNER, ADMIN|
|PUT|/api/v1/projects/:projectId/reports/:reportId/resolve|Resolve a report|Resource owner, ADMIN|

### **Sample Requests: Adding Users and Changing Passwords** 

Add a user to a project (POST /api/v1/projects/:projectId/members): 

```json
{
  "name": "Priya",
  "email": "priya@test.com",
  "role": "NEW_JOINER",
  "initialPassword": "Temp@12345"
}
```

Response (201 Created): 

```json
{
  "message": "Member added successfully",
  "userId": "user_uuid",
  "role": "NEW_JOINER",
  "mustChangePassword": true
}
```

If the email already belongs to an existing user, that user is added to the project with the given role, initialPassword is not needed, and the existing password is unchanged. 

Change own password (PUT /api/v1/users/me/password): 

```json
{
  "currentPassword": "Temp@12345",
  "newPassword": "MyOwnPass#2026"
}
```

Response (200 OK): 

```json
{ "message": "Password changed successfully" }
```

Until a user changes a password that someone else set, the API allows only the change-password and logout calls. Any other call returns 403 with the error code PASSWORD_CHANGE_REQUIRED. 

## **FUNCTIONAL REQUIREMENTS** 

The features below apply to the console application (Phase 1) and carry over unchanged to the web application (Phase 2). 

### **Module 1 — Authentication & User Management** 

#### **Features** 

- User login 

- Login session for the logged-in user (token-based JWT authentication arrives with the web application) 

- Change own password 

- Profile management 

#### **Password Rules** 

- There is no self-registration; accounts are created when an Administrator or Knowledge Owner adds a user 

- For now, the person adding a user creates that user's initial password 

- A user added with an initial password must change it at first login 

- Changing a password requires the current password, and the new password must be different 

- Password policy: at least 8 characters, including letters and numbers (proposed) 

- Passwords are stored only as BCrypt hashes 

#### **Initial Administrator** 

- The first Administrator account is created when the system is set up, from a one-time setup step (a seed script or configuration) 

- It must change its password at first login 

- It creates the first project and adds the first Knowledge Owners and New Joiners 

### **Module 2 — Project & Role Management** 

#### **Features** 

- Create, update and delete projects (Administrator) 

- List the projects a user belongs to 

- Add Knowledge Owners and New Joiners to a project (Administrator) 

- Add New Joiners to a project (Knowledge Owner) 

- Remove members and change their roles (Administrator) 

#### **Roles** 

- NEW_JOINER 

- KNOWLEDGE_OWNER 

- ADMIN 

#### **Rules for Adding Users** 

- An Administrator may add KNOWLEDGE_OWNER and NEW_JOINER 

- A Knowledge Owner may add NEW_JOINER only 

- No one can add an ADMIN for now; Administrators come from the initial setup or from creating a project 

- Adding an email that already has an account adds that user to the project with the chosen role and leaves the existing password unchanged 

- Every addition records who added the user and when 

### **Module 3 — Category Management** 

#### **Features** 

- Add categories (Knowledge Owner and Administrator) 

- Rename, merge and delete categories (Administrator) 

- Prevent duplicate category names within a project 

### **Module 4 — Resource Management** 

#### **Features** 

- Add resource 

- Update resource 

- Delete resource 

- View resource details 

- Assign or reassign owner (Administrator) 

#### **Resource Types** 

- DOCUMENT 

- KT_VIDEO 

#### **Validation Rules** 

- Title, type, category and link are required 

- The category must belong to the same project 

- Only the owner or an Administrator can update a resource 

### **Module 5 — Search & Filtering** 

#### **Features** 

- Keyword search on title and description 

- Filter by category 

- Filter by resource type 

- Results limited to the selected project 

### **Module 6 — Onboarding Checklist** 

#### **Features** 

- Administrator creates and orders checklist tasks 

- Each task can link to a resource 

- New Joiner views the checklist and their own progress 

- New Joiner marks tasks complete 

- Progress is stored per user and per project 

### **Module 7 — Ownership & Review Tracking** 

#### **Features** 

- Every resource has an owner and a last-reviewed date 

- A resource is due for review when its last-reviewed date is older than the review interval 

- Owners see the resources due for review 

- Owners mark a resource as reviewed 

#### **Review Rule** 

Default review interval: 90 days, configurable per project. The due-for-review flag is calculated each time from today’s date and the last-reviewed date; it is not stored. 

### **Module 8 — Feedback & Reporting** 

#### **Features** 

- Submit a report about outdated or missing information 

- Owners view open reports on their resources 

- Owners resolve reports 

- Report status tracking 

#### **Report Types** 

- OUTDATED 

- MISSING 

#### **Report Status** 

- OPEN 

- RESOLVED 

#### **Rules** 

- An OUTDATED report must reference a resource 

- A MISSING report may reference a resource, or describe a topic that has no resource yet 

- Reports tied to a resource go to its owner; reports with no resource go to the Administrator 

- Resolving a report sets the resource’s last-reviewed date to today 

## **COMPLEXITY LEVEL 1** 

### **Extended Knowledge Features & Smart Reminders** 

#### **Objective** 

Enhance the system with: 

- Richer knowledge content (people, KT summaries, FAQs, glossary) 

- Personalized onboarding paths 

- Review reminders and notifications 

- An owner dashboard 

- Email invitations and password reset 

### **1. Team Directory** 

A list of people with their role, area of responsibility and contact details, so a joiner knows whom to ask. 

- List and search team members by name, role or area 

- Link resource owners to their directory entries 

- Administrators and owners maintain the entries 

### **2. KT Summaries and Timestamps** 

Each KT video entry can carry a short summary and a list of key moments, so no one has to watch a full recording to find one topic. 

- Add a summary to a KT video 

- Add timestamps, each with a time and a topic 

- Search also matches summary and timestamp topics 

- Owners maintain the content 

### **3. FAQs and Troubleshooting** 

Common questions with short answers and a link to the full guide. FAQs are a resource type, so they reuse search, ownership, review dates and reporting. 

- Add a question, an answer and an optional related resource 

- Browse and search FAQs 

- Report outdated FAQs like any other resource 

### **4. Project Glossary** 

Definitions of business terms and acronyms that confuse new joiners. 

- Add a term, its meaning and an optional related resource 

- Look up terms by exact or partial match 

### **5. Review Reminders and Owner Dashboard** 

#### **Review Reminder Rules** 

Trigger notifications when: 

- A resource passes the review interval without a review 

- A new report is submitted on an owner’s resource 

- A report stays OPEN for longer than a configurable number of days 

- A report is resolved (notifies the person who submitted it) 

#### **Notification Types** 

- Review due reminders 

- New report alerts 

- Report resolved alerts 

#### **Notification Channels** 

- In-app notifications 

- Email notifications 

- Console notifications (development and demos) 

### **6. Role-Based Onboarding Paths** 

Different checklists for different job roles, such as Developer, Tester or Business Analyst, instead of one checklist for everyone. Here “role” means a job role, not one of the system roles in USER ROLES. 

- Administrator creates onboarding paths, each with its own ordered tasks 

- A joiner is assigned a path 

- The checklist shows only the joiner’s path 

- Progress is tracked per user and per path 

### **7. Email Invitations and Password Reset** 

Replaces the temporary arrangement in which the person adding a user creates that user's initial password. 

- Added users receive an email with a time-limited, single-use link to set their own password 

- The adder no longer needs to know or share any password 

- Users can reset a forgotten password through an emailed link 

- Uses the email channel of the notification engine 

## **COMPLEXITY LEVEL 2** 

### **AI Knowledge Assistant & Smart Insights** 

#### **Objective** 

Enhance the system using an AI assistant that works on top of the trusted, owned and reviewed knowledge base. 

### **AI FEATURES** 

#### **1. AI Knowledge Assistant** 

Users ask questions in plain English and get an answer drawn only from approved resources, with source references. 

Example question: "How do I set up my local environment?" The answer summarizes the steps and cites the Local Environment Setup Guide, with its link, owner and last-reviewed date. 

- Answers come only from approved resources in the user’s own project 

- Every answer shows its source references 

- If no reliable answer exists, the assistant says so and offers to log a MISSING report 

- Answers respect the user’s project access and permissions 

#### **2. AI Summaries** 

Draft summaries and key timestamps for KT videos and documents, created from transcripts or text. 

- Drafts are saved with status PENDING_REVIEW 

- The owner reviews, edits and approves a draft before it is published 

#### **3. AI Gap Suggestions** 

Suggests topics that may be missing, based on MISSING reports and searches that returned no results. 

- Suggestions are shown to owners and Administrators 

- A person decides whether to create the resource 

### **AI INTEGRATION** 

#### **Supported Providers** 

An AI service approved by the organization, for example Google Gemini or Groq. Project information is sent only to an approved service, and API keys are kept in environment variables. 

## **CLEAN CODE STANDARDS** 

Clean code is a rule for all work on this project, in every phase and for every contributor. Code is written to be read, changed and tested easily. 

|**Practice**|**What it means in this project**|
|---|---|
|Meaningful names|Classes, methods and variables say what they are or do, for example ResourceService.markAsReviewed and isDueForReview. No cryptic abbreviations.|
|Small, focused methods|Each method does one thing. A block that needs a comment to explain it is moved into a well-named method.|
|Single responsibility|Menus handle input and output only, services hold the business rules, and repositories hold the SQL. No layer does another layer's job.|
|Depend on abstractions|Services use repository and notification interfaces, supplied through constructors, so they can be tested and swapped without changes.|
|No duplication|Shared rules, such as the permission checks and the due-for-review rule, exist in one place only.|
|No magic values|Roles, resource types and statuses are enums. Settings such as the 90-day review interval and the minimum password length are named constants or configuration.|
|Clear error handling|Domain exceptions with clear messages. No empty catch blocks, and no stack traces shown to users.|
|Useful comments|Comments explain why, not what. No commented-out code. Public service classes and methods have Javadoc.|
|Logging, not printing|Services write to the logger. Only the menu layer prints to the console.|
|Consistent style|One code style, enforced by the formatter and Checkstyle. SpotBugs and SonarLint warnings are fixed, not ignored.|
|Safe by default|No secrets in source code. Prepared statements only. Passwords are never logged.|
|Tests with the code|New behavior comes with unit tests, and a bug fix starts with a test that fails. Tests are readable and independent of each other.|
|Small commits and reviews|Git feature branches and small commits with clear messages. At least one teammate reviews every pull request before it is merged.|
|Leave it cleaner|Code that is touched is tidied: unclear names, long methods and duplication are fixed on the way.|

### **Definition of Done** 

A task is finished only when: 

- The code follows the standards above 

- It compiles with no new warnings and passes the quality checks in the pipeline 

- Tests for the new behavior are written and passing 

- A teammate has reviewed and approved the pull request 

- Any README or Javadoc affected by the change is updated 

## **PRODUCTION READINESS** 

The application is intended for real use by project teams, so the following requirements apply to the whole system. Numeric targets (response times, availability, backup frequency) are to be agreed with the team before release. 

|**Area**|**Requirement**|
|---|---|
|Security|Passwords hashed with BCrypt and typed without being displayed where the console allows it. Roles checked in the service layer for every action, never only in the menus. Database access through prepared statements only. Secrets (database password, AI keys) come from environment variables or a secrets manager, never from source code. The web application adds HTTPS and short-lived JWT access tokens.|
|User accounts|No self-registration. Initial passwords are hashed immediately and must be changed at first login. Password changes require the current password. Repeated failed logins are slowed or temporarily blocked, and failures are logged without recording passwords.|
|Data separation|Every query is filtered by project. A user can never read or change another project's data.|
|Performance|Paged lists (in the menus now, in the API later), indexes on the common filters, FULLTEXT search, and a database connection pool.|
|Reliability|Transactions for multi-step actions. Regular MySQL backups with a tested restore. A health-check endpoint is added with the web application.|
|Observability|Logs with a correlation ID for each user action, error logging that excludes passwords, and health and metrics through Spring Boot Actuator in the web phase.|
|Deployment|A runnable JAR built by Maven, with development, test and production settings supplied through environment variables. Flyway applies database migrations at startup or deployment. Docker Compose provides the same MySQL locally; Docker images are added with the web application.|
|CI/CD|Each pull request builds the code and runs unit and integration tests (against MySQL through Testcontainers) and the code-quality checks before it can be merged.|
|Maintainability|Layered architecture, SOLID principles, the clean code standards above and automated tests. API documentation is added with the web application.|

## **DEVELOPMENT PLAN: FROM CONSOLE OVER REST TO WEB APPLICATION** 

The project is delivered in phases. Phase 1 delivers the Spring Boot REST API on MySQL 8 together with a Java console client that calls the API over HTTP/JSON. Phase 2 adds the React web application on top of the exact same REST API. The complexity levels follow. The clean code standards apply in every phase. 

|**Phase**|**Scope**|**Outcome**|
|---|---|---|
|Phase 1: Spring Boot REST API + Console Client (first release)|Project setup (Maven project, Docker Compose with MySQL, Flyway, quality checks). Spring Boot 3 REST API with JWT security, Bean Validation, and OpenAPI/Swagger UI. Login with hidden password entry, and password change. Adding users by Administrators and Knowledge Owners. Projects and roles, categories, resources, search, onboarding checklist, ownership and review tracking, reports. Console menus calling `/api/v1` endpoints over HTTP.|A working, secured REST API and console client with persistent MySQL data, demonstrable end to end.|
|Phase 2: Web Application|React single-page application calling the existing `/api/v1` REST API, Nginx reverse proxy with TLS, and Spring Boot Actuator monitoring for all roles: login and forced password change, project selection, role-based dashboards, browse and search, resource details, checklist, reporting and resolving reports, and administration screens for members, categories and the checklist.|Users work in the browser through the existing secured, documented API.|
|Phase 3: Complexity Level 1|Team directory, KT summaries and timestamps, FAQs, glossary, review reminders and owner dashboard, onboarding paths, email invitations and password reset.|Richer content, proactive reminders and safer user onboarding.|
|Phase 4: Complexity Level 2|AI knowledge assistant, AI summaries and gap suggestions.|AI answers built on trusted, owned and reviewed knowledge.|

### **Preparing the Console & REST API for the Web Phase** 

These decisions are made in Phase 1 so that adding the React web application in Phase 2 needs no backend redesign. 

|**Decision in Phase 1**|**Why it helps the web application**|
|---|---|
|Console client calls the REST API|The console menus act as an HTTP client (`HttpClient` + JWT), so every API endpoint, DTO, and status code is already proven before React is built.|
|Services never touch HTTP or the console|No `Scanner`, `System.out`, or HTTP objects inside services. They take parameters and return results or throw exceptions.|
|Permissions checked in the services|Role checks run inside the service methods on every API call, protecting both the console client and the future web app.|
|Current user passed in explicitly|Controllers extract `UserContext` from the validated JWT and pass it to services.|
|Domain exceptions mapped centrally|`@RestControllerAdvice` maps `AccessDenied`, `Validation`, `NotFound`, and `Conflict` to HTTP 403, 400, 404, and 409.|
|Paged queries from the start|Repositories, services, and REST endpoints accept `page` and `size` parameters.|
|Repository interfaces|Services depend on interfaces, so the JDBC implementations can be replaced without touching business rules.|
|MySQL and migrations from day one|The database is already production-grade, so moving to the web needs no data migration.|
|Configuration through environment variables|The same build runs on a laptop, in CI, and in production.|

### **Planned Web Screens (Phase 2)** 

|**Screen**|**Used by**|**Main API calls**|
|---|---|---|
|Login and change password|Everyone|POST /auth/login, PUT /users/me/password|
|Project selection|Everyone|GET /projects, GET /users/me|
|Dashboard|Depends on the role|Resources, reports and checklist endpoints|
|Browse and search resources|Everyone|GET /resources, GET /categories|
|Resource details|Everyone|GET /resources/:resourceId|
|Onboarding checklist|New Joiner (view and complete), Administrator (manage)|Checklist endpoints|
|Report an issue|Any member|POST /reports|
|Review queue and reports|Knowledge Owner, Administrator|GET /resources/due-for-review, GET and PUT /reports|
|Manage resources|Knowledge Owner, Administrator|POST, PUT and DELETE /resources|
|Manage members|Administrator (Knowledge Owners and New Joiners), Knowledge Owner (New Joiners)|POST, PUT and DELETE /members|
|Manage categories|Knowledge Owner (add), Administrator (all)|Category endpoints|