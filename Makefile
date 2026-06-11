SHELL := /bin/bash

KC_URL      := http://localhost:8080
API_URL     := http://localhost:8081
REALM       := poc-realm
CLIENT_ID   := poc-api
# Read the client secret from .env (POC convenience)
CLIENT_SECRET := $(shell sed -n 's/^POC_API_CLIENT_SECRET=//p' .env 2>/dev/null || echo poc-api-secret)

.PHONY: up down reset logs token-alice token-bob run test verify

## Bring up Keycloak + Postgres
up:
	docker compose up -d

## Stop the stack (keeps data)
down:
	docker compose down

## Destroy the stack including the database volume (realm re-imports on next up)
reset:
	docker compose down -v

logs:
	docker compose logs -f keycloak

## Print an access token for alice (app-user)
token-alice:
	@curl -s -X POST $(KC_URL)/realms/$(REALM)/protocol/openid-connect/token \
	  -d grant_type=password -d client_id=$(CLIENT_ID) -d client_secret=$(CLIENT_SECRET) \
	  -d username=alice -d password=alice | jq -r .access_token

## Print an access token for bob (app-user + app-admin)
token-bob:
	@curl -s -X POST $(KC_URL)/realms/$(REALM)/protocol/openid-connect/token \
	  -d grant_type=password -d client_id=$(CLIENT_ID) -d client_secret=$(CLIENT_SECRET) \
	  -d username=bob -d password=bob | jq -r .access_token

## Run the Spring Boot API on :8081
run:
	cd app && ./gradlew bootRun

## Run backend tests (no Keycloak needed)
test:
	cd app && ./gradlew test

## Full curl authorization matrix against a running stack
verify:
	@ALICE=$$($(MAKE) -s token-alice); BOB=$$($(MAKE) -s token-bob); \
	echo "== public, no token (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" $(API_URL)/api/public/info; \
	echo "== /api/user/me, no token (expect 401)"; \
	curl -s -o /dev/null -w "%{http_code}\n" $(API_URL)/api/user/me; \
	echo "== /api/user/me, alice (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$ALICE" $(API_URL)/api/user/me; \
	echo "== /api/admin/dashboard, alice (expect 403)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$ALICE" $(API_URL)/api/admin/dashboard; \
	echo "== /api/admin/dashboard, bob (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$BOB" $(API_URL)/api/admin/dashboard
