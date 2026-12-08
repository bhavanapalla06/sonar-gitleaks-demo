# Gitleaks + unit tests + SonarQube demo (Spring Boot)

A small Spring Boot REST API (`/api/users`) with Gitleaks secret scanning, JUnit 5 and Mockito unit tests, JaCoCo coverage and SonarQube Cloud.
It shows the **happy path** on `main` and three **failure cases** on feature branches.

**Pipeline:** `gitleaks` job → (only if no secrets) `build-test-scan` job: unit tests (finish even if one fails) → summary → reports → SonarQube → unit test gate → 80% coverage gate

| Stack | Version |
|---|---|
| Java | 17 |
| Spring Boot | 4.2.0 |
| JaCoCo | 0.8.16 |
| SonarScanner for Maven | 5.9.0.7382 |
| Gitleaks | 8.30.1 |

## Project layout
```
.github/workflows/ci-sonar.yml      CI: Gitleaks → tests → summary → reports → Sonar → 80% coverage gate
.gitleaks.toml                      Gitleaks rules: defaults + Java/Spring rules (hardcoded passwords, keystores)
pom.xml                             JaCoCo (report + 80% rule) and Sonar coverage settings
src/main/java/.../controller        UserController (REST)
src/main/java/.../service           UserService (business logic)
src/test/java/...                   21 unit tests (UserServiceTest, UserControllerTest)
part2-failure-scenarios/            files for the two failure demos (NOT part of the main build)
```

## One-time setup
**SonarQube Cloud (sonarqube.us):**
1. Create the project (+ → Analyze new project) and choose **With GitHub Actions**.
2. Administration → Analysis Method: **Automatic Analysis OFF**.
3. Check the project uses a quality gate with *Coverage on New Code ≥ 80%* (the default "Sonar way" has it).
4. My Account → Security → generate a token.

**GitHub repo → Settings → Secrets and variables → Actions:**
- Secret `SONAR_TOKEN` = the token
- Variable `SONAR_PROJECT_KEY` = the Sonar project key
- Variable `SONAR_ORGANIZATION` = the Sonar organisation key (e.g. `nysdfs`, or your personal org)
- Variable `SONAR_REGION` = `us` **only** if the project is on `sonarqube.us`; leave it unset for `sonarcloud.io` (EU)

**GitHub repo → Settings → Branches (or Rulesets) → protect `main`:**
- Require a pull request before merging
- Require status checks **gitleaks** and **build-test-scan** to pass

---

## Part 1: happy path (push to `main`)
```bash
git init && git add . && git commit -m "Initial user-management demo with unit tests and Sonar"
git branch -M main
git remote add origin https://github.com/<org>/<repo>.git
git push -u origin main
```
Remove the `part2-failure-scenarios/` folder before this push if you want a clean `main`. It is not compiled either way.

**Expected:**
| Step | Result |
|---|---|
| Gitleaks | ✅ `no leaks found` |
| Run unit tests | ✅ 21 tests, 0 failures |
| Summary | Line coverage **100%** |
| SonarQube scan | ✅ `QUALITY GATE STATUS: PASSED` |
| Coverage gate (80%) | ✅ `All coverage checks have been met.` |

---

## Part 2A: failure, unit test fails
```bash
git checkout -b feature/failing-test
cp part2-failure-scenarios/A-failing-test/UserService.java \
   src/main/java/com/example/usermgmt/service/UserService.java
git commit -am "feat: store user name as entered"      # introduces a bug: name no longer trimmed
git push -u origin feature/failing-test
```
Open a PR to `main`.

The only change is on line 33: `name.trim()` becomes `name`.

**Expected:**
| Step | Result |
|---|---|
| Run unit tests | ⚠️ completes, **1 failure** recorded: `UserServiceTest.normalisesNameAndEmail`, expected `"Jane Roe"` but was `"  Jane Roe  "` |
| Summary | Tests 21, Failed 1, coverage 100% |
| Reports | ✅ uploaded (surefire XML shows the failure) |
| SonarQube scan | ✅ runs, shows coverage and the failed test |
| Unit test gate | ❌ `1 test(s) failed` |
| Coverage gate | ✅ 100% |
| PR | 🚫 **merge blocked** |

---

## Part 2B: failure, coverage below 80%
```bash
git checkout main && git checkout -b feature/password-policy
cp part2-failure-scenarios/B-low-coverage/PasswordPolicyService.java \
   src/main/java/com/example/usermgmt/service/
git add . && git commit -m "feat: add password policy service (no tests)"
git push -u origin feature/password-policy
```
Open a PR to `main`.

**Expected:**
| Step | Result |
|---|---|
| Run unit tests | ✅ 21 tests, 0 failures (the new class has no tests) |
| Summary | Line coverage **61.5%** (40 of 65 lines) |
| SonarQube scan | ❌ `QUALITY GATE STATUS: FAILED`: coverage on new code 0.0% (< 80%) |
| Unit test gate | ✅ |
| Coverage gate (80%) | ❌ `Rule violated for bundle ...: lines covered ratio is 0.61, but expected minimum is 0.80` |
| PR | 🚫 **merge blocked** |

**To fix:** add `PasswordPolicyServiceTest` covering the new class, push, and both gates turn green.

---

## Part 2D: failure, test fails AND coverage drops (both visible in SonarQube)
Combines 2A and 2B in one branch.
```bash
git checkout main && git checkout -b feature/test-fail-low-coverage
cp part2-failure-scenarios/A-failing-test/UserService.java \
   src/main/java/com/example/usermgmt/service/UserService.java
cp part2-failure-scenarios/B-low-coverage/PasswordPolicyService.java \
   src/main/java/com/example/usermgmt/service/
git add . && git commit -m "feat: password policy + store name as entered"
git push -u origin feature/test-fail-low-coverage
```
Open a PR to `main`.

**Expected:**
| Step | Result |
|---|---|
| Run unit tests | ⚠️ completes, **1 failure** (`normalisesNameAndEmail`) |
| Summary | Tests 21, Failed 1, line coverage **61.5%** |
| SonarQube scan | ❌ runs and uploads coverage (61.5%) and test results; `QUALITY GATE STATUS: FAILED` (coverage on new code 0%) |
| Unit test gate | ❌ `1 test(s) failed` |
| Coverage gate (80%) | ❌ `lines covered ratio is 0.61, but expected minimum is 0.80` |
| PR | 🚫 **merge blocked** |

**In SonarQube** (open the PR or branch in the project): the overview shows coverage on new code; **Measures → Coverage** shows overall coverage, uncovered lines (`PasswordPolicyService` in red) and the unit test counts including the failure.

---

## Part 2C: failure, hardcoded secret
```bash
git checkout main && git checkout -b feature/db-config
cp part2-failure-scenarios/C-hardcoded-secret/application.properties.txt \
   src/main/resources/application.properties
git commit -am "feat: add database configuration"     # contains a hardcoded DB password (fake)
git push -u origin feature/db-config
```
Open a PR to `main`. (The sample ends in `.txt` so it does not trip Gitleaks while it sits in the scenarios folder.)

**Expected:**
| Step | Result |
|---|---|
| Gitleaks | ❌ `leaks found: 1`, RuleID `spring-literal-password`, file `src/main/resources/application.properties`, value shown as `REDACTED` |
| Gitleaks report | ✅ uploaded (`gitleaks-report-<run-id>`) |
| Unit tests, SonarQube, coverage gate | ⏭️ **not run** (the whole `build-test-scan` job is skipped) |
| PR | 🚫 **merge blocked** |

**Why removing the password is not enough:** the password is still in the branch's commit history, so Gitleaks keeps failing.
To fix it properly:
1. **Rotate** the password. For a real secret, treat it as exposed.
2. Use a placeholder instead: `spring.datasource.password=${DB_PASSWORD}`, with the value injected at runtime (for example from Secret Manager).
3. For the old commit, either delete the branch and recreate it without the secret, or add the finding's `Fingerprint` (from the report) to `.gitleaksignore` after rotation, with a reason.

---

## Run locally
```bash
gitleaks git . --config .gitleaks.toml --redact -v   # secret scan
mvn clean verify                 # tests + coverage report → target/site/jacoco/index.html
mvn jacoco:check                 # fails if line coverage < 80%
export SONAR_TOKEN=<token>
mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \
  -Dsonar.region=us -Dsonar.organization=nysdfs -Dsonar.projectKey=<project-key>
```
