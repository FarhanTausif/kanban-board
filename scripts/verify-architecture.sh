#!/usr/bin/env bash
#
# Mechanical guard for the dependency rule. Complements the ArchUnit test.
# Exits 1 on violations, 2 if the source layout cannot be found.
#
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MAIN_SRC="$ROOT/src/main/java"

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

DOMAIN="$BASE/domain"
APPLICATION="$BASE/application"
WEB="$BASE/adapter/in/web"
REST="$BASE/adapter/in/rest"
PERSISTENCE="$BASE/adapter/out/persistence"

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

# 1. Domain must be plain Java.
report "domain imports framework/outer code" \
    "^[[:space:]]*import[[:space:]]+(org\.springframework|org\.thymeleaf|jakarta\.|com\.fasterxml|org\.hibernate|org\.flywaydb|org\.slf4j|${BASE_PKG}\.(application|adapter|infrastructure))" \
    "$DOMAIN"

report "domain uses framework annotations" \
    "@(Entity|Table|Id|Column|Transactional|Service|Component|Repository|Autowired|Configuration)\b" \
    "$DOMAIN"

report "domain reads the wall clock (pass Instant/Clock instead)" \
    "\b(Instant|LocalDateTime|OffsetDateTime|ZonedDateTime)\.now\(\)" \
    "$DOMAIN"

# 2. Application must not see frameworks, adapters, or infrastructure.
report "application imports framework/outer code" \
    "^[[:space:]]*import[[:space:]]+(org\.springframework|org\.thymeleaf|jakarta\.|com\.fasterxml|org\.hibernate|org\.flywaydb|org\.slf4j|${BASE_PKG}\.(adapter|infrastructure))" \
    "$APPLICATION"

report "application uses framework annotations" \
    "@(Entity|Table|Id|Column|Transactional|Service|Component|Repository|Autowired|Configuration)\b" \
    "$APPLICATION"

# 3. Inbound adapters must not reach into persistence or outbound ports.
for dir in "$WEB" "$REST"; do
    [[ -d "$dir" ]] || continue
    label="${dir#"$BASE"/}"
    report "$label imports persistence internals" \
        "^[[:space:]]*import[[:space:]]+(.*${BASE_PKG}\.adapter\.out\.persistence|jakarta\.persistence|org\.springframework\.data)" \
        "$dir"

    report "$label imports outbound ports (controllers use inbound ports only)" \
        "^[[:space:]]*import[[:space:]]+.*\.application\.port\.out\." \
        "$dir"
done

# 4. The two inbound adapters must not depend on each other.
report "web adapter imports the REST adapter" \
    "^[[:space:]]*import[[:space:]]+.*${BASE_PKG}\.adapter\.in\.rest" \
    "$WEB"

report "REST adapter imports the web adapter" \
    "^[[:space:]]*import[[:space:]]+.*${BASE_PKG}\.adapter\.in\.web" \
    "$REST"

# 5. Persistence must not depend on an inbound adapter.
report "persistence adapter imports the web adapter" \
    "^[[:space:]]*import[[:space:]]+.*${BASE_PKG}\.adapter\.in\.web" \
    "$PERSISTENCE"

report "persistence adapter imports the REST adapter" \
    "^[[:space:]]*import[[:space:]]+.*${BASE_PKG}\.adapter\.in\.rest" \
    "$PERSISTENCE"

# 5. No entity annotation outside the persistence adapter.
for dir in "$DOMAIN" "$APPLICATION"; do
    [[ -d "$dir" ]] || continue
    hits="$(grep -RInE '@(Entity|Table|Id|Column)\b' "$dir" --include='*.java' || true)"
    if [[ -n "$hits" ]]; then
        echo "FAIL: JPA annotations outside adapter/out/persistence"
        printf '%s\n' "$hits" | sed 's/^/  /'
        echo
        fail=1
    fi
done

if [[ $fail -ne 0 ]]; then
    echo "Architecture check failed."
    echo "Rules: AGENTS.md · docs/architecture/README.md · .opencode/skills/clean-architecture/SKILL.md"
    exit 1
fi

echo "Architecture check passed."
