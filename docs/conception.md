# Conception

Bibliothèque en microservices, avec de vrais livres importés depuis Open Library.

- **catalogue-service** (Spring Boot) : livres et couvertures Open Library, REST + serveur gRPC (disponibilité, réserver, libérer)
- **emprunts-service** (Spring Boot) : emprunter et rendre, retour à 14 jours ; appelle le catalogue en REST (détails du livre) et en gRPC (réserver, libérer) ; publie `EmpruntEnregistre` / `EmpruntRendu` via une outbox
- **statistiques-service** (Spring Boot, event-driven) : consomme les événements RabbitMQ (exchange topic, retry, DLQ), idempotence `processed_events`, vue locale CQRS, API de statistiques
- **Contrats d'événements** : JSON Schema versionnés dans `contracts/events/`
- **front** (React, shadcn) : catalogue, mes emprunts, statistiques
- **Base de données** : H2 en local, PostgreSQL dans K8s (une base par service)
- **Build** : Gradle, Java 21, module `.proto` partagé (structure des dépôts charroux)
- **Docker** : builds multi-stage, images non-root sur Docker Hub (`yassinelahmar/biblio-*`)
- **Kubernetes** : Kustomize (base + overlay minikube), Deployments, Services, ConfigMaps, Secrets, StatefulSet Postgres, probes, limites
- **Istio** : gateway, mTLS strict, AuthorizationPolicy (qui appelle qui), Kiali, circuit breaker, injection de panne
- **Sécurité** : RBAC, NetworkPolicies, Sealed Secrets, Gitleaks, Trivy, kubescape, access token Docker Hub
- **CI/CD** : un workflow GitHub Actions par microservice (modèle `charroux/rental`) : tests, Checkstyle, buildx multi-arch, Docker Hub + GHCR, Cosign, SBOM, attestations ; ArgoCD (GitOps)
- **Front** : catalogue paginé (20 livres), typo Geist + Inter
- **Hors périmètre** : cloud, login, gestion des membres
