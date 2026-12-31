#!/usr/bin/env bash
#
# Mechanical guard for the layered dependency rule. Complements manual review.
# Exits 1 on violations, 2 if the source layout cannot be found.
#
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MAIN_SRC="$ROOT/src/main/java"
RESOURCES="$ROOT/src/main/resources"
TEMPLATES="$RESOURCES/templates"

if [[ ! -d "$MAIN_SRC" ]]; then
    echo "FAIL: $MAIN_SRC does not exist" >&2
    exit 2
fi

BASE="$(find "$MAIN_SRC" -type d -name kanban -print -quit)"
if [[ -z "$BASE" ]]; then
    echo "FAIL: could not find a 'kanban' package under $MAIN_SRC" >&2
    exit 2
fi

BASE_PKG="${BASE#"$MAIN_SRC"/}"
BASE_PKG="${BASE_PKG//\//.}"

MODEL="$BASE/model"
REPOSITORY="$BASE/repository"
SERVICE="$BASE/service"
CONTROLLER="$BASE/controller"
CONFIG="$BASE/config"
DTO="$BASE/dto"
EXCEPTION="$BASE/exception"

fail=0

report() {
    local label="$1" pattern="$2" dir="$3"
    [[ -d "$dir" ]] || return 0
    local hits
    hits="$(grep -RInE "$pattern" "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: $label"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
}

echo "Checking ${BASE#"$ROOT"/} (base package ${BASE_PKG})"
echo

# 1. Model must be plain JPA + JDK only.
report "model imports framework/web/layer code" \
    "^[[:space:]]*import[[:space:]]+(org\\.springframework|org\\.thymeleaf|jakarta\\.servlet|com\\.fasterxml|org\\.flywaydb|org\\.slf4j|${BASE_PKG}\\.(controller|service|repository|dto|exception|config))" \
    "$MODEL"

# 2. Wall-clock reads belong to model entities; services and controllers must not read the clock themselves.
report "service reads the wall clock (entities own timestamps, ADR-0017)" \
    "\\b(Instant|LocalDateTime|OffsetDateTime|ZonedDateTime)\\.now\\(\\)" \
    "$SERVICE"

report "controller reads the wall clock (entities own timestamps, ADR-0017)" \
    "\\b(Instant|LocalDateTime|OffsetDateTime|ZonedDateTime)\\.now\\(\\)" \
    "$CONTROLLER"

# 3. Repository must not see web, service, DTO, controller, or config.
report "repository imports web/service/dto/controller/config" \
    "^[[:space:]]*import[[:space:]]+(org\\.springframework\\.web|org\\.thymeleaf|com\\.fasterxml|${BASE_PKG}\\.(controller|service|dto|exception|config))" \
    "$REPOSITORY"

# 4. Service must not see Spring MVC, Thymeleaf, Jackson, JPA, controller, or config.
report "service imports framework/web code" \
    "^[[:space:]]*import[[:space:]]+(org\\.springframework\\.web|org\\.thymeleaf|com\\.fasterxml|${BASE_PKG}\\.(controller|config))" \
    "$SERVICE"

report "service imports Jakarta Persistence (persistence mapping belongs to model/repository)" \
    "^[[:space:]]*import[[:space:]]+jakarta\\.persistence" \
    "$SERVICE"

# 5. DTOs stay framework-free and never reach another layer.
report "dto imports Spring/Jackson/JPA/another layer" \
    "^[[:space:]]*import[[:space:]]+(org\\.springframework|org\\.thymeleaf|com\\.fasterxml|jakarta\\.persistence|${BASE_PKG}\\.(service|repository|controller|exception|config))" \
    "$DTO"

# 6. Exceptions depend on the JDK only.
report "exception imports framework or another layer" \
    "^[[:space:]]*import[[:space:]]+(org\\.springframework|org\\.thymeleaf|com\\.fasterxml|jakarta\\.|${BASE_PKG}\\.(model|repository|service|dto|controller|config))" \
    "$EXCEPTION"

# 7. Controllers must go through services and must not see entities.
report "controller imports repository directly" \
    "^[[:space:]]*import[[:space:]]+${BASE_PKG}\\.repository" \
    "$CONTROLLER"

report "controller imports JPA entities/persistence" \
    "^[[:space:]]*import[[:space:]]+(jakarta\\.persistence|${BASE_PKG}\\.model\\.(Project|Task|User|ProjectMember)\\b)" \
    "$CONTROLLER"

report "controller imports Spring Data" \
    "^[[:space:]]*import[[:space:]]+org\\.springframework\\.data" \
    "$CONTROLLER"

# 8. No @Autowired anywhere in production code (constructor injection only).
for dir in "$MODEL" "$REPOSITORY" "$SERVICE" "$CONTROLLER" "$CONFIG" "$DTO" "$EXCEPTION"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE '@Autowired\\b' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: @Autowired used in src/main (constructor injection only)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

# 9. @Transactional belongs to services and repository bulk operations, never controllers/config.
for dir in "$MODEL" "$CONTROLLER" "$CONFIG" "$DTO" "$EXCEPTION"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE '@Transactional\\b' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: @Transactional outside service/repository"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

# 10. JPA mapping annotations live in model only.
for dir in "$REPOSITORY" "$SERVICE" "$CONTROLLER" "$CONFIG" "$DTO" "$EXCEPTION"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE '@(Entity|Table|Id|Column|Enumerated|ManyToOne|OneToMany|JoinColumn)\\b' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: JPA mapping annotation outside model"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

# 11. MVC annotations live in controller only.
for dir in "$MODEL" "$REPOSITORY" "$SERVICE" "$CONFIG" "$DTO" "$EXCEPTION"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE '@(Controller|RestController|ControllerAdvice|RestControllerAdvice)\\b' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: Spring MVC annotation outside controller"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

# 12. Templates must not use unescaped user content.
if [[ -d "$TEMPLATES" ]]; then
    hits="$(grep -RIn 'th:utext' "$TEMPLATES" --include='*.html' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: th:utext found (use th:text for user content)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
fi

# 13. Templates must not load assets from a CDN (Bootstrap is vendored).
if [[ -d "$TEMPLATES" ]]; then
    hits="$(grep -RInE 'https?://(cdn\.jsdelivr\.net|unpkg\.com|cdnjs\.cloudflare\.com|stackpath\.bootstrapcdn\.com)' \
        "$TEMPLATES" --include='*.html' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: CDN reference found (vendor static assets under src/main/resources/static)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
fi

# 14. Hibernate must validate the Flyway schema, never generate it.
if [[ -d "$RESOURCES" ]]; then
    hits="$(grep -RInE 'ddl-auto:[[:space:]]*(update|create|create-drop)' "$RESOURCES" \
        --include='*.yml' --include='*.yaml' --include='*.properties' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: unsafe ddl-auto value (use validate; Flyway owns the schema)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
fi

# 15. Credentials never leave model/repository/service auth code.
for dir in "$CONTROLLER" "$DTO"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE 'passwordHash|password_hash' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: password hash referenced in controller/dto (credentials stay in model/repository)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

if [[ -d "$TEMPLATES" ]]; then
    hits="$(grep -RInE 'passwordHash|password_hash' "$TEMPLATES" --include='*.html' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: password hash referenced in templates (credentials never reach page models)"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
fi

# 16. SecurityContextHolder is read only in config.SecurityCurrentUserProvider (ADR-0024, ADR-0026).
hits="$(grep -RInE 'SecurityContextHolder' "$BASE" --include='*.java' \
    | grep -v "/config/SecurityCurrentUserProvider.java:" || true)"
if [[ -n "$hits" ]]; then
    echo "FAIL: SecurityContextHolder used outside config.SecurityCurrentUserProvider"
    printf '%s\n' "$hits" | sed 's/^/  /'
    echo
    fail=1
fi

if [[ $fail -ne 0 ]]; then
    echo "Architecture check failed."
    echo "Rules: AGENTS.md · docs/architecture/README.md · .opencode/skills/layered-architecture/SKILL.md"
    exit 1
fi

echo "Architecture check passed."
