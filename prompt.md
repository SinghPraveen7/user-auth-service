# Prompts Reference

## Prompt 1

```text
You are helping me with a take-home backend assignment: an authentication service. 
Rules:
- Keycloak manages users, passwords and tokens. No custom JWT creation.
- Keep the design simple. No UI, no application database, no microservices.
- Do only the task I give. Don't add features.
- If a requirement is unclear, ask, or state your assumption.
- If you're unsure whether an API or config works in these versions, say so.
- Never say code was tested unless you actually ran it.

Note: Paste all the prompts in prompt.md file for reference.

Read the Backend Engineering Assignment requirements present inside '/user-auth-service/problem_statement' path. Propose a clean, modular Java + Spring Boot + Keycloak architecture covering: (1) user registration, (2) login/token issuance, (3) refresh & logout, (4) /me authenticated user info, and (5) RBAC with USER and ADMIN roles. Include a Docker Compose setup for Keycloak, validation/error handling strategy, unit/integration test plan, and all required deliverables. Output an implementation plan and task checklist first—do not write application files yet.
```

## Prompt 2

```text
The plan is mostly approved. Update it with these changes:

1. Use Java 21, Spring Boot 4.1.3 with Boot 4 compatible dependencies, and a pinned, patched Keycloak version.
2. Keycloak manages users and tokens. Use Spring's resource server to validate signature, issuer, expiry and audience. Add the audience mapper and map realm roles to Spring authorities.
3. Make USER a realm default role. Never accept a role at registration. Give the service account only the permissions it needs. Seed one demo ADMIN.
4. Require username, email, first name, last name and password. Create enabled users with non-temporary passwords. Email verification is out of scope.
5. Use Direct Access Grants because this is API-only, and document that it isn't recommended for production.
6. Logout takes a refresh token and needs no access token. Document that an issued access token may work until it expires.
7. Validate input and handle errors with one consistent format. Don't report server configuration errors as bad user credentials. Never log passwords, tokens or secrets.
8. Keep the code simple: no unnecessary interfaces or abstractions.
9. Add focused unit and Spring security tests, including role mapping, audience validation, 401 and 403. Give me curl commands to check the full flow manually against real Keycloak.
10. Create AI_USAGE.md with my exact prompts, your changes, my decisions and verification results. Don't invent prompts, reviews or results.
11. Deliver Docker Compose, realm import, README with run steps, Keycloak setup, architecture, decisions, assumptions and limitations, sample requests, and AI_USAGE.md.

First show only the changes to the plan. After I approve, implement one milestone at a time. After each, run the checks, report actual results and stop for my review. If something can't run, say so.
```

## Prompt 3

```text
Now, start with Milestone 1. 
```

## Prompt 4

```text
I don't able to see AI_USAGE.md file.
Create AI_USAGE.md with my exact prompts, your changes, my decisions and verification results. Don't invent prompts, reviews or results.
```

## Prompt 5

```text
I verified milestone 1, proceed with milestone 2 now.
```

## Prompt 6

```text
Milestone 2 is not complete: only syntax checks passed. Don't start Milestone 3.
I have setup Docker,  run the live Milestone 2 checks.
```

## Prompt 7

```text
I reviewed your Milestone 2 report and approve it. Start Milestone 3.
```

## Prompt 8

```text
I reviewed changes and checked unit tests. Now, proceed with milestone 4.
```

## Prompt 9

```text
Reviewed code. Proceed with Milestone 5.
```

## Prompt 10

```text
I reviewed code and unit tests. Proceed with Milestone 6. Don't forget to include following as well.

1. Properly document everything about project to understand easily.
2. Instructions to run the application locally.
3. Keycloak configuration required to run the solution.
4. API documentation or a collection of sample API requests.
5. A brief explanation of the architecture and key design decisions.
6. Every CURL to run and test from local machine.
```

## Prompt 11

```text
I verified CURLs from postman. Now, check the requirement document (Backend Engineering Assignment pdf) and reverify if everything is covered properly.
```

## Prompt 12

```text
So, one change in password policy. I want password to have 1 uppearcase, 1 Numeric and 1 special charater atleast. Do changes in '/register' API for password validation.
```

## Prompt 13

```text
I want 1 more API to support user to change his/her password in our system. Create change password API, do authencation before update password,  and logout user once password is successfully changed.
```
