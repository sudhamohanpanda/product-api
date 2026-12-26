We'll build a Product REST API and learn one Claude Code skill in each lesson.

Roadmap
Setup and first session
CLAUDE.md: teaching Claude your project rules
Plan mode: design before code
Building the CRUD endpoints
Testing and debugging
Permissions, context and Git workflow
Custom commands and skills
Hooks, subagents and MCP
Lesson 1: Setup and first session

Claude Code is an agent in your terminal that reads your project, edits files and runs commands. It uses the same kind of loop you saw in the Agent SDK.

1. Install (macOS). You need Java 17 or later, Git, and a paid Claude plan or a Console account.

bash
curl -fsSL https://claude.ai/install.sh | bash
claude --version

2. Create the project. On start.spring.io, choose Maven, Java, and these dependencies: Spring Web, Spring Data JPA, H2 Database, Validation. Name it product-api, then download and unzip it.

3. Start Claude Code inside the project:

bash
cd product-api
git init && git add . && git commit -m "Initial project"
claude

Sign in when asked (/login if needed). The commit gives you a point to go back to.

4. Switch to manual mode. Press Shift+Tab until you see "manual mode on". New sessions may start in auto mode, and in manual mode, Claude asks before changing a file or running most commands. That lets you see each step while learning. support.claude.com

5. Explore before changing anything. Try these one at a time:

Explain this project's structure. Don't change any files.
Which dependencies are in pom.xml, and what will each do in a REST CRUD API?
Run the tests and tell me the result.

On the third one, Claude should ask permission before running the command. Read it, then approve.

CLAUDE.md is a file in your project that Claude Code reads at the start of every session. Think of it as the onboarding note for a new teammate, so you don't repeat your rules in each prompt.

1. Generate a first draft. Inside claude, run:

/init

Claude looks through your project and writes a CLAUDE.md. Read it before accepting.
