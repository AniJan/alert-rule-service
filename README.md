# alert-rule-service

Alert rules. ADMIN or CUSTOMER users of the owning organization manage them; TECHNICIANs read rules of assigned devices. Publishes `rule.events.v1`.

* Port: `8082` · OpenAPI: `http://localhost:8082/swagger-ui.html`
* Depends on released libraries `com.devicemon:event-contracts` and `com.devicemon:common` (GitHub Packages; for local work run `mvn install` in those repos, or `infra/scripts/build-all.sh`).
* Run the platform locally: see the `infra` repository.

```bash
mvn verify                      # unit + Testcontainers tests (Docker required)
mvn spring-boot:run             # needs Postgres, Kafka, Keycloak from infra/docker-compose.yml
```
