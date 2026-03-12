# Mail System

This project implements a simple web-based mail application with a Spring Boot backend and an Angular frontend.

## Build and Run

### Backend
- Open the **server project in IntelliJ**
- Start the Spring Boot application using the **Run/Play button**
- The backend will start on **http://localhost:8080**

### Frontend
- Navigate to the **client folder**
- Run: npm start
- The frontend will start on **http://localhost:4200**

## Implemented Features

### User Management
- User registration
- User login with **JWT authentication**
- Profile view showing the user email

### Mail Features
- Inbox view
- Sent mails view
- Draft mails view
- Create new emails using a **Compose dialog**
- Edit existing draft emails
- Send emails
- Delete draft emails
- Reply to emails

### Mail Composition
Emails support the following recipient types:
- TO
- CC
- BCC
- Reply-To

### Attachments
- Upload attachments to emails
- Remove attachments from emails

### Pagination
- Inbox, Sent, and Draft views support pagination
- Each page displays **20 emails**
- This prevents rendering large amounts of emails at once





## Test User Accounts
1. Email: pierre@test.de  
Password: test123

2. Email: simon@test.de  
   Password: test123

3. Email: oyono@test.de  
   Password: test123

4. Email: essam@test.de  
   Password: test123