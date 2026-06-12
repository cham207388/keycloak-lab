SHELL := /bin/bash

KC_URL      := http://localhost:8080
API_URL     := http://localhost:8081
REALM       := poc-realm
CLIENT_ID   := poc-api
USER_PASSWORD := Password@123
# Read the client secret from .env (POC convenience)
CLIENT_SECRET := $(shell sed -n 's/^POC_API_CLIENT_SECRET=//p' .env 2>/dev/null || echo poc-api-secret)

.PHONY: up down reset logs token-ebrahim token-baicham run test verify web-install web-dev web-test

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

## Print an access token for ebrahim (app-user)
token-ebrahim:
	@curl -s -X POST $(KC_URL)/realms/$(REALM)/protocol/openid-connect/token \
	  -d grant_type=password -d client_id=$(CLIENT_ID) -d client_secret=$(CLIENT_SECRET) \
	  -d username=ebrahim -d password=$(USER_PASSWORD) | jq -r .access_token

## Print an access token for baicham (app-user + app-admin)
token-baicham:
	@curl -s -X POST $(KC_URL)/realms/$(REALM)/protocol/openid-connect/token \
	  -d grant_type=password -d client_id=$(CLIENT_ID) -d client_secret=$(CLIENT_SECRET) \
	  -d username=baicham -d password=$(USER_PASSWORD) | jq -r .access_token

## Run the Spring Boot API on :8081
run:
	cd app && ./gradlew bootRun

## Run backend tests (no Keycloak needed)
test:
	cd app && ./gradlew test

## Install web dependencies
web-install:
	cd web && npm install

## Run the React SPA dev server on :5173
web-dev:
	cd web && npm run dev

## Run frontend tests
web-test:
	cd web && npm test

## Full curl authorization matrix against a running stack
verify:
	@EBRAHIM=$$($(MAKE) -s token-ebrahim); BAICHAM=$$($(MAKE) -s token-baicham); \
	echo "== public, no token (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" $(API_URL)/api/public/info; \
	echo "== /api/user/me, no token (expect 401)"; \
	curl -s -o /dev/null -w "%{http_code}\n" $(API_URL)/api/user/me; \
	echo "== /api/user/me, ebrahim (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$EBRAHIM" $(API_URL)/api/user/me; \
	echo "== /api/admin/dashboard, ebrahim (expect 403)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$EBRAHIM" $(API_URL)/api/admin/dashboard; \
	echo "== /api/admin/dashboard, baicham (expect 200)"; \
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $$BAICHAM" $(API_URL)/api/admin/dashboard
