#!/usr/bin/env bash
set -euo pipefail

: "${KEYCLOAK_HTTP_PORT:=8081}"
: "${KEYCLOAK_BOOTSTRAP_ADMIN_USERNAME:=admin}"
: "${KEYCLOAK_BOOTSTRAP_ADMIN_PASSWORD:=admin}"
: "${APP_KEYCLOAK_REALM:=iam-realm}"
: "${APP_KEYCLOAK_USER_CLIENT_ID:=iam-user-client}"
: "${APP_KEYCLOAK_REDIRECT_URI:=http://localhost:3000/callback}"
: "${APP_KEYCLOAK_ADMIN_CLIENT_ID:=iam-admin-client}"
: "${APP_KEYCLOAK_ADMIN_CLIENT_SECRET:=change-me-local-dev}"

KCADM="/opt/keycloak/bin/kcadm.sh"
CONTAINER="iam-service-2-keycloak"
BASE_URL="http://localhost:8080"

docker exec "$CONTAINER" "$KCADM" config credentials \
  --server "$BASE_URL" \
  --realm master \
  --user "$KEYCLOAK_BOOTSTRAP_ADMIN_USERNAME" \
  --password "$KEYCLOAK_BOOTSTRAP_ADMIN_PASSWORD"

if ! docker exec "$CONTAINER" "$KCADM" get realms/"$APP_KEYCLOAK_REALM" >/dev/null 2>&1; then
  docker exec "$CONTAINER" "$KCADM" create realms -s realm="$APP_KEYCLOAK_REALM" -s enabled=true
fi

if ! docker exec "$CONTAINER" "$KCADM" get clients -r "$APP_KEYCLOAK_REALM" -q clientId="$APP_KEYCLOAK_USER_CLIENT_ID" | grep -q '"clientId"'; then
  docker exec "$CONTAINER" "$KCADM" create clients -r "$APP_KEYCLOAK_REALM" \
    -s clientId="$APP_KEYCLOAK_USER_CLIENT_ID" \
    -s enabled=true \
    -s publicClient=true \
    -s standardFlowEnabled=true \
    -s directAccessGrantsEnabled=false \
    -s 'redirectUris=["'"$APP_KEYCLOAK_REDIRECT_URI"'","http://localhost:3000/*","http://localhost:8080/*"]' \
    -s 'webOrigins=["http://localhost:3000","http://localhost:8080"]'
fi

if ! docker exec "$CONTAINER" "$KCADM" get clients -r "$APP_KEYCLOAK_REALM" -q clientId="$APP_KEYCLOAK_ADMIN_CLIENT_ID" | grep -q '"clientId"'; then
  docker exec "$CONTAINER" "$KCADM" create clients -r "$APP_KEYCLOAK_REALM" \
    -s clientId="$APP_KEYCLOAK_ADMIN_CLIENT_ID" \
    -s enabled=true \
    -s publicClient=false \
    -s serviceAccountsEnabled=true \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=false \
    -s secret="$APP_KEYCLOAK_ADMIN_CLIENT_SECRET"
fi

ADMIN_CLIENT_UUID=$(docker exec "$CONTAINER" "$KCADM" get clients -r "$APP_KEYCLOAK_REALM" -q clientId="$APP_KEYCLOAK_ADMIN_CLIENT_ID" --fields id --format csv | tail -n 1 | tr -d '"')
SERVICE_ACCOUNT_USER_ID=$(docker exec "$CONTAINER" "$KCADM" get clients/"$ADMIN_CLIENT_UUID"/service-account-user -r "$APP_KEYCLOAK_REALM" --fields id --format csv | tail -n 1 | tr -d '"')
REALM_MANAGEMENT_UUID=$(docker exec "$CONTAINER" "$KCADM" get clients -r "$APP_KEYCLOAK_REALM" -q clientId=realm-management --fields id --format csv | tail -n 1 | tr -d '"')

for ROLE in manage-users query-users view-users; do
  docker exec "$CONTAINER" "$KCADM" add-roles -r "$APP_KEYCLOAK_REALM" \
    --uusername service-account-"$APP_KEYCLOAK_ADMIN_CLIENT_ID" \
    --cclientid realm-management \
    --rolename "$ROLE" >/dev/null || true
done

echo "Keycloak realm and clients are ready. Admin client secret: $APP_KEYCLOAK_ADMIN_CLIENT_SECRET"
